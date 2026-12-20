package com.easydata.pipeline;

import com.easydata.vo.SensitiveWarningVO;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 嵌入式 DuckDB 7 大 P0 算子、加盐 HMAC 后处理、敏感血缘探测、临时库强制清理与安全 XLSX/CSV 导出单测
 *
 * @author wzq
 * @date 2026-12-20
 */
class DuckDbPipelineEngineTest {

    @TempDir
    Path tempDir;

    private DuckDbPipelineExecutor buildExecutor(MaskPresetCatalog catalog, PipelineCompiler compiler, ExportFileWriter writer) {
        return new DuckDbPipelineExecutor(
                tempDir.resolve("duck-tmp").toString(),
                "256MB",
                2,
                2,
                compiler,
                catalog,
                writer
        );
    }

    private PipelineStep step(String id, String type, Map<String, Object> config) {
        PipelineStep s = new PipelineStep();
        s.setStepId(id);
        s.setType(type);
        s.setEnabled(true);
        s.setConfig(config);
        return s;
    }

    private Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return m;
    }

    @Test
    void shouldExecuteAllSevenP0OperatorsWithDecimalPrecisionHmacAndTempCleanup() throws Exception {
        MaskPresetCatalog catalog = new MaskPresetCatalog("UnitTestPlatformSecretSalt2026!");
        PipelineCompiler compiler = new PipelineCompiler(catalog);
        ExportFileWriter writer = new ExportFileWriter();
        DuckDbPipelineExecutor executor = buildExecutor(catalog, compiler, writer);

        List<ColumnSchema> initCols = List.of(
                new ColumnSchema("adm_id", "adm_id", "VARCHAR", false, null),
                new ColumnSchema("dept_name", "dept_name", "VARCHAR", false, null),
                new ColumnSchema("pat_name", "pat_name", "VARCHAR", false, null),
                new ColumnSchema("sfzh", "sfzh", "VARCHAR", false, null),
                new ColumnSchema("fee", "fee", "DECIMAL", false, null)
        );
        // 含重复 adm_id、负费用（被 FILTER 过滤）及 0.1 + 0.2 精度检验
        List<Map<String, Object>> inputRows = List.of(
                row("adm_id", "0001", "dept_name", "心内科", "pat_name", "张三丰", "sfzh", "110101199001011234", "fee", new BigDecimal("0.10")),
                row("adm_id", "0001", "dept_name", "心内科", "pat_name", "张三丰", "sfzh", "110101199001011234", "fee", new BigDecimal("999.99")),
                row("adm_id", "0002", "dept_name", "心内科", "pat_name", "张三丰", "sfzh", "110101199001011234", "fee", new BigDecimal("0.20")),
                row("adm_id", "0003", "dept_name", "骨科",   "pat_name", "李四",   "sfzh", "320102198805064321", "fee", new BigDecimal("100.50")),
                row("adm_id", "0004", "dept_name", "骨科",   "pat_name", "王五",   "sfzh", "440103197512128888", "fee", new BigDecimal("-5.00"))
        );

        List<PipelineStep> steps = List.of(
                step("s1", "FILTER", Map.of("logic", "AND", "rules", List.of(
                        Map.of("column", "fee", "op", "GT", "value", 0)))),
                step("s2", "DEDUP", Map.of("mode", "COLUMNS", "columns", List.of("adm_id"), "keep", "FIRST")),
                step("s3", "GROUP_AGG", Map.of(
                        "groupBy", List.of("dept_name", "pat_name", "sfzh"),
                        "metrics", List.of(
                                Map.of("column", "adm_id", "agg", "COUNT_DISTINCT", "alias", "admit_cnt"),
                                Map.of("column", "fee", "agg", "SUM", "alias", "total_fee", "scale", 2)
                        ))),
                step("s4", "SORT", Map.of("orders", List.of(
                        Map.of("column", "total_fee", "dir", "DESC", "nulls", "LAST")))),
                step("s5", "MASK", Map.of("rules", List.of(
                        Map.of("column", "pat_name", "preset", "PATIENT_NAME"),
                        Map.of("column", "sfzh", "preset", "HASH_SHA256", "saltScope", "REQUEST")))),
                step("s6", "SELECT_REORDER", Map.of("columns", List.of("dept_name", "pat_name", "sfzh", "admit_cnt", "total_fee"))),
                step("s7", "RENAME", Map.of("mappings", List.of(
                        Map.of("from", "dept_name", "to", "科室"),
                        Map.of("from", "pat_name", "to", "患者姓名"),
                        Map.of("from", "sfzh", "to", "身份证哈希"),
                        Map.of("from", "admit_cnt", "to", "人次"),
                        Map.of("from", "total_fee", "to", "总费用")
                )))
        );

        // 验证编译出的 DuckDB SQL 绝不包含平台 HMAC 密钥
        PipelineCompiler.CompileResult compiled = compiler.compile(initCols, steps);
        assertFalse(compiled.hasErrors(), () -> "compile errors: " + compiled.errors());
        for (PipelineCompiler.CompiledStage st : compiled.stages()) {
            assertFalse(st.sql().contains("UnitTestPlatformSecretSalt2026!"), "HMAC salt leaked into SQL!");
        }

        DuckDbPipelineExecutor.PreviewExecutionResult res = executor.executeInMemory(initCols, inputRows, steps, 88L);
        assertTrue(res.errors().isEmpty());
        assertEquals(2, res.finalRowCount());

        // 排序 DESC：骨科 100.5 在前，心内科 0.30（DECIMAL 精确无 0.30000000000000004）在后
        Map<String, Object> first = res.rows().get(0);
        Map<String, Object> second = res.rows().get(1);
        assertEquals("骨科", first.get("科室"));
        assertEquals("李*", first.get("患者姓名"));
        assertEquals("100.5", String.valueOf(first.get("总费用")));

        assertEquals("心内科", second.get("科室"));
        assertEquals("张**", second.get("患者姓名"));
        assertEquals("0.3", String.valueOf(second.get("总费用")));
        assertEquals(2L, ((Number) second.get("人次")).longValue());

        // 加盐 HMAC 不可逆且与 Java 侧计算一致
        String expectedHmac = catalog.computeSaltedHmac("110101199001011234", "REQUEST", 88L);
        assertEquals(expectedHmac, second.get("身份证哈希"));
        assertNotEquals("110101199001011234", second.get("身份证哈希"));

        // 血缘与脱敏标记保留
        ColumnSchema idCol = res.columns().get(2);
        assertEquals("身份证哈希", idCol.getName());
        assertEquals("sfzh", idCol.getOriginColumn());
        assertTrue(idCol.isMasked());

        // 敏感探测：全部已脱敏，0 告警
        SensitiveColumnDetector detector = new SensitiveColumnDetector();
        assertTrue(detector.detect(res.columns(), res.rows()).isEmpty());

        // 隔离临时库与溢出目录必须在 finally 中彻底清理
        Path duckTmp = tempDir.resolve("duck-tmp");
        try (Stream<Path> left = Files.list(duckTmp)) {
            assertEquals(0, left.count(), "DuckDB temp files were not cleaned up!");
        }
    }

    @Test
    void renameShouldNotBypassSensitiveDetectionAndOrderRiskShouldWarn() throws Exception {
        MaskPresetCatalog catalog = new MaskPresetCatalog("salt");
        PipelineCompiler compiler = new PipelineCompiler(catalog);
        SensitiveColumnDetector detector = new SensitiveColumnDetector();

        List<ColumnSchema> initCols = List.of(
                new ColumnSchema("sfzh", "sfzh", "VARCHAR", false, null),
                new ColumnSchema("remark_col", "remark_col", "VARCHAR", false, null)
        );
        List<PipelineStep> renameOnly = List.of(
                step("r1", "RENAME", Map.of("mappings", List.of(Map.of("from", "sfzh", "to", "字段A"))))
        );
        PipelineCompiler.CompileResult compiled = compiler.compile(initCols, renameOnly);
        assertFalse(compiled.hasErrors());
        assertEquals("sfzh", compiled.finalColumns().get(0).getOriginColumn());

        List<Map<String, Object>> sampleRows = List.of(
                row("字段A", "not_matching_regex", "remark_col", "13812345678"),
                row("字段A", "not_matching_regex", "remark_col", "13987654321")
        );
        List<SensitiveWarningVO> warnings = detector.detect(compiled.finalColumns(), sampleRows);
        assertEquals(2, warnings.size());
        assertTrue(warnings.stream().anyMatch(w -> "字段A".equals(w.getColumnName()) && "sfzh".equals(w.getOriginColumn())));
        assertTrue(warnings.stream().anyMatch(w -> "remark_col".equals(w.getColumnName()) && "PHONE".equals(w.getSensitiveType())));

        // 顺序风险：MASK 放在 DEDUP 之前应产生警告
        List<PipelineStep> riskyOrder = List.of(
                step("m1", "MASK", Map.of("rules", List.of(Map.of("column", "sfzh", "preset", "ID_CARD")))),
                step("d1", "DEDUP", Map.of("mode", "COLUMNS", "columns", List.of("sfzh"), "keep", "FIRST"))
        );
        PipelineCompiler.CompileResult riskyCompiled = compiler.compile(initCols, riskyOrder);
        assertFalse(riskyCompiled.orderWarnings().isEmpty());

        // 引用失效列必须报错阻断
        List<PipelineStep> broken = List.of(
                step("c1", "SELECT_REORDER", Map.of("columns", List.of("remark_col"))),
                step("f1", "FILTER", Map.of("logic", "AND", "rules", List.of(Map.of("column", "sfzh", "op", "EQ", "value", "1"))))
        );
        assertTrue(compiler.compile(initCols, broken).hasErrors());
    }

    @Test
    void exportFileWriterShouldPreserveTextInXlsxAndProtectBomAndFormulasInCsv() throws Exception {
        ExportFileWriter writer = new ExportFileWriter();
        List<ColumnSchema> cols = List.of(
                new ColumnSchema("住院号", "zyh", "VARCHAR", false, null),
                new ColumnSchema("公式测试", "note", "VARCHAR", false, null),
                new ColumnSchema("金额", "amt", "DECIMAL", false, null)
        );

        Path xlsxPath = tempDir.resolve("out/test.xlsx");
        Path csvPath = tempDir.resolve("out/test.csv");

        try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
             Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE t (zyh VARCHAR, note VARCHAR, amt DECIMAL(18,2))");
            st.execute("INSERT INTO t VALUES ('000110101199001011234', '=CMD|\"calc\"!A0', -12.50), ('00008899', '+SUM(1,2)', 99.80)");

            try (ResultSet rs = st.executeQuery("SELECT zyh, note, amt FROM t")) {
                ExportFileWriter.WriteResult wr = writer.writeFromResultSet(rs, cols, "XLSX", xlsxPath, null);
                assertEquals(2, wr.finalRowCount());
                assertEquals(64, wr.sha256().length());
                assertEquals(2, wr.snapshotRows().size());
            }

            try (XSSFWorkbook wb = new XSSFWorkbook(Files.newInputStream(xlsxPath))) {
                Sheet sheet = wb.getSheetAt(0);
                Row r1 = sheet.getRow(1);
                Cell c0 = r1.getCell(0);
                assertEquals(CellType.STRING, c0.getCellType());
                assertEquals("000110101199001011234", c0.getStringCellValue());
                assertEquals("@", c0.getCellStyle().getDataFormatString());
            }

            try (ResultSet rs = st.executeQuery("SELECT zyh, note, amt FROM t")) {
                ExportFileWriter.WriteResult wr = writer.writeFromResultSet(rs, cols, "CSV", csvPath, null);
                assertEquals(2, wr.finalRowCount());
                assertEquals(64, wr.sha256().length());
            }

            byte[] csvBytes = Files.readAllBytes(csvPath);
            // 校验 UTF-8 BOM
            assertEquals((byte) 0xEF, csvBytes[0]);
            assertEquals((byte) 0xBB, csvBytes[1]);
            assertEquals((byte) 0xBF, csvBytes[2]);
            String csvText = new String(csvBytes, 3, csvBytes.length - 3, StandardCharsets.UTF_8);
            assertTrue(csvText.contains("'=CMD|"), "Formula '=' must be neutralized!");
            assertTrue(csvText.contains("'+SUM(1,2)"), "Formula '+' must be neutralized!");
            assertTrue(csvText.contains("-12.5"), "Pure negative number should remain numeric!");
        }
    }
}
