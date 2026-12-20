package com.easydata.pipeline;

import com.easydata.common.ResultCode;
import com.easydata.exception.BusinessException;
import com.easydata.vo.PipelinePreviewVO;
import jakarta.annotation.PostConstruct;
import org.duckdb.DuckDBAppender;
import org.duckdb.DuckDBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 嵌入式 DuckDB 单任务隔离执行引擎（预览与全量同源执行）：
 * - 单任务独立临时库 job_{key}.duckdb + memory_limit + threads + temp_directory 溢出保护；
 * - 全局 Semaphore 并发限流 + finally 强制删除临时库与溢出目录 + 启动时孤儿文件清扫；
 * - 支持 Java 侧加盐 HMAC-SHA256 阶段后处理（平台盐永不进入 DuckDB SQL 或日志）。
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class DuckDbPipelineExecutor {

    private static final Logger log = LoggerFactory.getLogger(DuckDbPipelineExecutor.class);

    private final Path tempBaseDir;
    private final String memoryLimit;
    private final int threads;
    private final Semaphore exportSemaphore;
    private final PipelineCompiler pipelineCompiler;
    private final MaskPresetCatalog maskPresetCatalog;
    private final ExportFileWriter exportFileWriter;

    public DuckDbPipelineExecutor(
            @Value("${easydata.storage.duckdb-temp-dir:./data/duckdb-temp}") String tempDir,
            @Value("${easydata.pipeline.duckdb-memory-limit:1GB}") String memoryLimit,
            @Value("${easydata.pipeline.duckdb-threads:2}") int threads,
            @Value("${easydata.pipeline.max-concurrent-jobs:2}") int maxConcurrentJobs,
            PipelineCompiler pipelineCompiler,
            MaskPresetCatalog maskPresetCatalog,
            ExportFileWriter exportFileWriter) {
        this.tempBaseDir = Paths.get(tempDir).toAbsolutePath().normalize();
        this.memoryLimit = StringUtils.hasText(memoryLimit) ? memoryLimit.trim() : "1GB";
        this.threads = Math.max(1, threads);
        this.exportSemaphore = new Semaphore(Math.max(1, maxConcurrentJobs), true);
        this.pipelineCompiler = pipelineCompiler;
        this.maskPresetCatalog = maskPresetCatalog;
        this.exportFileWriter = exportFileWriter;
    }

    @PostConstruct
    public void cleanupOrphanedTempFilesOnStartup() {
        try {
            Files.createDirectories(tempBaseDir);
            try (Stream<Path> entries = Files.list(tempBaseDir)) {
                List<Path> stale = entries.toList();
                for (Path p : stale) {
                    String name = p.getFileName().toString();
                    if (name.startsWith("job_") || name.startsWith("spill_")) {
                        deleteQuietly(p);
                    }
                }
            }
            log.info("DuckDB 临时工作目录就绪并完成孤儿文件清理：{}", tempBaseDir);
        } catch (Exception e) {
            log.warn("清理 DuckDB 临时目录失败（忽略继续启动）：{}", e.getMessage());
        }
    }

    /**
     * 预览执行（同源 DuckDB，最多读入 maxRows 行并产出加工后行集与 Schema）
     */
    public PreviewExecutionResult executePreview(ResultSet sourceRs,
                                                 List<PipelineStep> steps,
                                                 int maxRows,
                                                 Long requestId) throws Exception {
        String jobKey = "prev_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return runIsolated(jobKey, conn -> {
            IngestResult ingest = ingestFromResultSet(conn, sourceRs, maxRows, null);
            PipelineCompiler.CompileResult compiled = pipelineCompiler.compile(ingest.columns(), steps);
            if (compiled.hasErrors()) {
                return new PreviewExecutionResult(compiled.finalColumns(), List.of(),
                        ingest.rawRowCount(), 0, ingest.truncated(), compiled.errors(), compiled.orderWarnings());
            }
            executeStages(conn, compiled, requestId, null);

            String finalSelect = buildFinalSelectSql(compiled);
            List<Map<String, Object>> rows = new ArrayList<>();
            try (Statement st = conn.createStatement(); ResultSet outRs = st.executeQuery(finalSelect)) {
                while (outRs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 0; i < compiled.finalColumns().size(); i++) {
                        ColumnSchema col = compiled.finalColumns().get(i);
                        row.put(col.getName(), normalizeOutValue(outRs.getObject(i + 1)));
                    }
                    rows.add(row);
                }
            }
            return new PreviewExecutionResult(compiled.finalColumns(), rows,
                    ingest.rawRowCount(), rows.size(), ingest.truncated(), List.of(), compiled.orderWarnings());
        });
    }

    /**
     * 全量导出执行（受全局 Semaphore 限流，最高 500,000 行，流式写出 .xlsx / .csv + 前 100 行快照 + SHA-256）
     */
    public FullExportExecutionResult executeFullExport(long exportRecordId,
                                                       ResultSet sourceRs,
                                                       List<PipelineStep> steps,
                                                       int maxExportRows,
                                                       Long requestId,
                                                       String fileFormat,
                                                       Path outputPath,
                                                       BiConsumer<Integer, String> progressCallback) throws Exception {
        if (progressCallback != null) {
            progressCallback.accept(5, "排队等待 DuckDB 执行槽位...");
        }
        exportSemaphore.acquire();
        try {
            String jobKey = "exp_" + exportRecordId + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
            return runIsolated(jobKey, conn -> {
                if (progressCallback != null) {
                    progressCallback.accept(15, "正在流式拉取源库数据并写入隔离 DuckDB...");
                }
                IngestResult ingest = ingestFromResultSet(conn, sourceRs, maxExportRows, count -> {
                    if (progressCallback != null && count % 20000 == 0) {
                        progressCallback.accept(Math.min(50, 15 + (int) (count * 35L / Math.max(1, maxExportRows))),
                                "已拉取源数据 " + count + " 行...");
                    }
                });

                if (progressCallback != null) {
                    progressCallback.accept(55, "正在执行 DuckDB 二次加工算子...");
                }
                PipelineCompiler.CompileResult compiled = pipelineCompiler.compile(ingest.columns(), steps);
                if (compiled.hasErrors()) {
                    String errMsg = compiled.errors().stream()
                            .map(e -> e.getMessage()).collect(Collectors.joining("；"));
                    throw new BusinessException(ResultCode.PARAM_ERROR, "加工规则校验失败：" + errMsg);
                }
                executeStages(conn, compiled, requestId, progressCallback);

                if (progressCallback != null) {
                    progressCallback.accept(80, "正在流式生成 " + fileFormat.toUpperCase() + " 导出文件与前 100 行快照...");
                }
                String finalSelect = buildFinalSelectSql(compiled);
                ExportFileWriter.WriteResult writeResult;
                try (Statement st = conn.createStatement(); ResultSet outRs = st.executeQuery(finalSelect)) {
                    writeResult = exportFileWriter.writeFromResultSet(outRs, compiled.finalColumns(), fileFormat, outputPath, null);
                }
                if (progressCallback != null) {
                    progressCallback.accept(98, "导出文件与校验摘要生成完毕");
                }
                return new FullExportExecutionResult(
                        compiled.finalColumns(),
                        ingest.rawRowCount(),
                        writeResult.finalRowCount(),
                        writeResult.fileSize(),
                        writeResult.sha256(),
                        writeResult.snapshotRows()
                );
            });
        } finally {
            exportSemaphore.release();
        }
    }

    /**
     * 纯内存行集执行入口（供单元测试无外部数据库直测 DuckDB 全套 7 大算子 + 临时文件隔离清理）
     */
    public PreviewExecutionResult executeInMemory(List<ColumnSchema> initialColumns,
                                                  List<Map<String, Object>> inputRows,
                                                  List<PipelineStep> steps,
                                                  Long requestId) throws Exception {
        String jobKey = "mem_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        return runIsolated(jobKey, conn -> {
            createStage0Table(conn, initialColumns);
            DuckDBConnection duckConn = conn.unwrap(DuckDBConnection.class);
            long rn = 0;
            try (DuckDBAppender appender = duckConn.createAppender("main", "__ed_stage_0")) {
                for (Map<String, Object> row : inputRows) {
                    rn++;
                    appender.beginRow();
                    appender.append(rn);
                    for (ColumnSchema col : initialColumns) {
                        appendValue(appender, col.getDataType(), row.get(col.getName()));
                    }
                    appender.endRow();
                }
            }

            PipelineCompiler.CompileResult compiled = pipelineCompiler.compile(initialColumns, steps);
            if (compiled.hasErrors()) {
                return new PreviewExecutionResult(compiled.finalColumns(), List.of(),
                        inputRows.size(), 0, false, compiled.errors(), compiled.orderWarnings());
            }
            executeStages(conn, compiled, requestId, null);

            String finalSelect = buildFinalSelectSql(compiled);
            List<Map<String, Object>> outRows = new ArrayList<>();
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(finalSelect)) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 0; i < compiled.finalColumns().size(); i++) {
                        ColumnSchema col = compiled.finalColumns().get(i);
                        row.put(col.getName(), normalizeOutValue(rs.getObject(i + 1)));
                    }
                    outRows.add(row);
                }
            }
            return new PreviewExecutionResult(compiled.finalColumns(), outRows,
                    inputRows.size(), outRows.size(), false, List.of(), compiled.orderWarnings());
        });
    }

    private <T> T runIsolated(String jobKey, SqlFunction<Connection, T> action) throws Exception {
        Files.createDirectories(tempBaseDir);
        Path dbFile = tempBaseDir.resolve("job_" + jobKey + ".duckdb");
        Path walFile = tempBaseDir.resolve("job_" + jobKey + ".duckdb.wal");
        Path tmpFile = tempBaseDir.resolve("job_" + jobKey + ".duckdb.tmp");
        Path spillDir = tempBaseDir.resolve("spill_" + jobKey);
        Files.createDirectories(spillDir);

        String jdbcUrl = "jdbc:duckdb:" + dbFile.toAbsolutePath();
        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            configureDuckDbSession(conn, spillDir);
            return action.apply(conn);
        } finally {
            deleteQuietly(dbFile);
            deleteQuietly(walFile);
            deleteQuietly(tmpFile);
            deleteQuietly(spillDir);
        }
    }

    private void configureDuckDbSession(Connection conn, Path spillDir) throws Exception {
        String safeLimit = memoryLimit.replace("'", "");
        String safeSpill = spillDir.toAbsolutePath().toString().replace("\\", "/").replace("'", "''");
        try (Statement st = conn.createStatement()) {
            st.execute("SET memory_limit = '" + safeLimit + "'");
            st.execute("SET threads = " + threads);
            st.execute("SET temp_directory = '" + safeSpill + "'");
        }
    }

    private IngestResult ingestFromResultSet(Connection duckConnRaw,
                                             ResultSet sourceRs,
                                             int maxRows,
                                             java.util.function.IntConsumer rowCounterCallback) throws Exception {
        ResultSetMetaData meta = sourceRs.getMetaData();
        int colCount = meta.getColumnCount();
        List<ColumnSchema> columns = new ArrayList<>(colCount);
        Set<String> usedNames = new LinkedHashSet<>();

        for (int i = 1; i <= colCount; i++) {
            String label = meta.getColumnLabel(i);
            if (!StringUtils.hasText(label)) {
                label = meta.getColumnName(i);
            }
            if (!StringUtils.hasText(label)) {
                label = "col_" + i;
            }
            String uniqueName = label;
            int dup = 2;
            while (!usedNames.add(uniqueName)) {
                uniqueName = label + "_" + (dup++);
            }
            String duckType = mapJdbcToDuckType(meta.getColumnType(i), meta.getColumnTypeName(i), uniqueName);
            columns.add(new ColumnSchema(uniqueName, uniqueName, duckType, false, null));
        }

        createStage0Table(duckConnRaw, columns);

        DuckDBConnection duckConn = duckConnRaw.unwrap(DuckDBConnection.class);
        int rawCount = 0;
        boolean truncated = false;
        try (DuckDBAppender appender = duckConn.createAppender("main", "__ed_stage_0")) {
            while (sourceRs.next()) {
                if (rawCount >= maxRows) {
                    truncated = true;
                    break;
                }
                rawCount++;
                appender.beginRow();
                appender.append((long) rawCount);
                for (int i = 0; i < colCount; i++) {
                    Object rawVal = extractSafeSourceValue(sourceRs, i + 1);
                    appendValue(appender, columns.get(i).getDataType(), rawVal);
                }
                appender.endRow();
                if (rowCounterCallback != null) {
                    rowCounterCallback.accept(rawCount);
                }
            }
        }
        return new IngestResult(columns, rawCount, truncated);
    }

    private void createStage0Table(Connection conn, List<ColumnSchema> columns) throws Exception {
        StringBuilder ddl = new StringBuilder("CREATE TABLE __ed_stage_0 (");
        ddl.append(PipelineCompiler.quote(PipelineCompiler.ROW_NUM_COL)).append(" BIGINT");
        for (ColumnSchema col : columns) {
            ddl.append(", ").append(PipelineCompiler.quote(col.getName())).append(' ').append(duckDdlType(col.getDataType()));
        }
        ddl.append(')');
        try (Statement st = conn.createStatement()) {
            st.execute(ddl.toString());
        }
    }

    private void executeStages(Connection conn,
                               PipelineCompiler.CompileResult compiled,
                               Long requestId,
                               BiConsumer<Integer, String> progressCallback) throws Exception {
        List<PipelineCompiler.CompiledStage> stages = compiled.stages();
        for (int i = 0; i < stages.size(); i++) {
            PipelineCompiler.CompiledStage stage = stages.get(i);
            try (PreparedStatement ps = conn.prepareStatement(stage.sql())) {
                for (int p = 0; p < stage.params().size(); p++) {
                    ps.setObject(p + 1, stage.params().get(p));
                }
                ps.execute();
            }
            // 若该 MASK 步骤包含加盐 HMAC-SHA256，在 JVM 侧计算摘要并安全回写至隔离 DuckDB 阶段表（密钥永不进 SQL）
            if (stage.hmacColSaltScopes() != null && !stage.hmacColSaltScopes().isEmpty()) {
                applyJavaHmacPostStage(conn, stage.targetTable(), stage.hmacColSaltScopes(), requestId);
            }
            if (progressCallback != null) {
                int pct = 55 + (int) ((i + 1) * 23.0 / Math.max(1, stages.size()));
                progressCallback.accept(pct, "已完成算子 " + stage.stepType() + " (" + (i + 1) + "/" + stages.size() + ")");
            }
        }
    }

    private void applyJavaHmacPostStage(Connection conn,
                                        String tableName,
                                        Map<String, String> hmacColSaltScopes,
                                        Long requestId) throws Exception {
        DuckDBConnection duckConn = conn.unwrap(DuckDBConnection.class);
        for (Map.Entry<String, String> entry : hmacColSaltScopes.entrySet()) {
            String colName = entry.getKey();
            String saltScope = entry.getValue();
            String qCol = PipelineCompiler.quote(colName);
            String mapTable = "__ed_hmac_map_" + Math.abs(colName.hashCode());

            List<String> distinctRaw = new ArrayList<>();
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT DISTINCT " + qCol + " FROM " + tableName + " WHERE " + qCol + " IS NOT NULL")) {
                while (rs.next()) {
                    distinctRaw.add(rs.getString(1));
                }
            }
            if (distinctRaw.isEmpty()) {
                continue;
            }
            try (Statement st = conn.createStatement()) {
                st.execute("CREATE TABLE " + mapTable + " (raw_k VARCHAR, hashed_v VARCHAR)");
            }
            try (DuckDBAppender app = duckConn.createAppender("main", mapTable)) {
                for (String raw : distinctRaw) {
                    app.beginRow();
                    app.append(raw);
                    app.append(maskPresetCatalog.computeSaltedHmac(raw, saltScope, requestId));
                    app.endRow();
                }
            }
            try (Statement st = conn.createStatement()) {
                st.execute("UPDATE " + tableName + " SET " + qCol + " = m.hashed_v FROM " + mapTable
                        + " m WHERE " + tableName + "." + qCol + " = m.raw_k");
                st.execute("DROP TABLE " + mapTable);
            }
        }
    }

    private String buildFinalSelectSql(PipelineCompiler.CompileResult compiled) {
        String cols = compiled.finalColumns().stream()
                .map(c -> PipelineCompiler.quote(c.getName()))
                .collect(Collectors.joining(", "));
        return "SELECT " + cols + " FROM " + compiled.finalTableName();
    }

    private String mapJdbcToDuckType(int jdbcType, String typeName, String colName) {
        // 长编号/身份证/住院号/电话等语义列强制保持 VARCHAR，防科学计数法与前导零丢失
        String lower = colName == null ? "" : colName.toLowerCase();
        if (lower.contains("id_card") || lower.contains("sfzh") || lower.contains("phone")
                || lower.contains("mobile") || lower.contains("card") || lower.contains("zyh")
                || lower.contains("blh") || lower.contains("code") || lower.contains("_no")) {
            return "VARCHAR";
        }
        return switch (jdbcType) {
            case Types.BIGINT, Types.INTEGER, Types.SMALLINT, Types.TINYINT -> "BIGINT";
            case Types.DECIMAL, Types.NUMERIC -> "DECIMAL";
            case Types.DOUBLE, Types.FLOAT, Types.REAL -> "DOUBLE";
            case Types.BOOLEAN, Types.BIT -> "BOOLEAN";
            default -> "VARCHAR";
        };
    }

    private String duckDdlType(String logicalType) {
        return switch (logicalType == null ? "VARCHAR" : logicalType.toUpperCase()) {
            case "BIGINT" -> "BIGINT";
            case "DECIMAL" -> "DECIMAL(38, 10)";
            case "DOUBLE" -> "DOUBLE";
            case "BOOLEAN" -> "BOOLEAN";
            default -> "VARCHAR";
        };
    }

    private void appendValue(DuckDBAppender appender, String logicalType, Object val) throws Exception {
        if (val == null) {
            appender.appendNull();
            return;
        }
        String t = logicalType == null ? "VARCHAR" : logicalType.toUpperCase();
        switch (t) {
            case "BIGINT" -> {
                if (val instanceof Number n) {
                    appender.append(n.longValue());
                } else {
                    try {
                        appender.append(Long.parseLong(String.valueOf(val).trim()));
                    } catch (NumberFormatException e) {
                        appender.appendNull();
                    }
                }
            }
            case "DECIMAL" -> {
                if (val instanceof BigDecimal bd) {
                    appender.append(bd.setScale(10, RoundingMode.HALF_UP));
                } else if (val instanceof Number n) {
                    appender.append(new BigDecimal(n.toString()).setScale(10, RoundingMode.HALF_UP));
                } else {
                    try {
                        appender.append(new BigDecimal(String.valueOf(val).trim()).setScale(10, RoundingMode.HALF_UP));
                    } catch (NumberFormatException e) {
                        appender.appendNull();
                    }
                }
            }
            case "DOUBLE" -> {
                if (val instanceof Number n) {
                    appender.append(n.doubleValue());
                } else {
                    try {
                        appender.append(Double.parseDouble(String.valueOf(val).trim()));
                    } catch (NumberFormatException e) {
                        appender.appendNull();
                    }
                }
            }
            case "BOOLEAN" -> {
                if (val instanceof Boolean b) {
                    appender.append(b);
                } else {
                    appender.append(Boolean.parseBoolean(String.valueOf(val)));
                }
            }
            default -> appender.append(String.valueOf(val));
        }
    }

    private Object extractSafeSourceValue(ResultSet rs, int colIndex) throws Exception {
        Object val = rs.getObject(colIndex);
        if (val == null) {
            return null;
        }
        if (val instanceof Clob clob) {
            long len = Math.min(clob.length(), 4000);
            return clob.getSubString(1, (int) len);
        }
        if (val instanceof byte[] bytes) {
            return "[BINARY " + bytes.length + " bytes]";
        }
        return val;
    }

    private Object normalizeOutValue(Object val) {
        if (val instanceof BigDecimal bd) {
            return bd.stripTrailingZeros().toPlainString();
        }
        return val;
    }

    private void deleteQuietly(Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try {
            if (Files.isDirectory(path)) {
                try (Stream<Path> walk = Files.walk(path)) {
                    walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
                }
            } else {
                Files.deleteIfExists(path);
            }
        } catch (Exception ignored) {
        }
    }

    @FunctionalInterface
    private interface SqlFunction<I, O> {
        O apply(I input) throws Exception;
    }

    private record IngestResult(List<ColumnSchema> columns, int rawRowCount, boolean truncated) {
    }

    public record PreviewExecutionResult(List<ColumnSchema> columns,
                                         List<Map<String, Object>> rows,
                                         int rawRowCount,
                                         int finalRowCount,
                                         boolean truncated,
                                         List<PipelinePreviewVO.StepError> errors,
                                         List<String> orderWarnings) {
    }

    public record FullExportExecutionResult(List<ColumnSchema> columns,
                                            int rawRowCount,
                                            int finalRowCount,
                                            long fileSize,
                                            String sha256,
                                            List<Map<String, Object>> snapshotRows) {
    }
}
