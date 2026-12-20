package com.easydata.pipeline;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.regex.Pattern;

/**
 * 安全流式导出文件生成器：
 * - .xlsx：SXSSFWorkbook(100) 流式写出，所有 VARCHAR / 长编号强制写文本单元格（"@"），防科学计数法与前导零丢失；
 * - .csv：写入 UTF-8 BOM 防 Excel 乱码，并对 =/+/-/@ 开头单元格做公式注入防护；
 * - 同步计算文件 SHA-256 并采集前 100 行快照用于归档秒开预览。
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class ExportFileWriter {

    private static final int SNAPSHOT_LIMIT = 100;
    private static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final Pattern PURE_SIGNED_NUMBER = Pattern.compile("^[+-]?\\d+(?:\\.\\d+)?$");

    public WriteResult writeFromResultSet(ResultSet rs,
                                          List<ColumnSchema> columns,
                                          String fileFormat,
                                          Path outputPath,
                                          BiFunction<ColumnSchema, Object, Object> cellPostProcessor) throws Exception {
        Files.createDirectories(outputPath.getParent());
        if ("CSV".equalsIgnoreCase(fileFormat)) {
            return writeCsv(rs, columns, outputPath, cellPostProcessor);
        }
        return writeXlsx(rs, columns, outputPath, cellPostProcessor);
    }

    private WriteResult writeXlsx(ResultSet rs,
                                  List<ColumnSchema> columns,
                                  Path outputPath,
                                  BiFunction<ColumnSchema, Object, Object> cellPostProcessor) throws Exception {
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        List<Map<String, Object>> snapshotRows = new ArrayList<>(SNAPSHOT_LIMIT);
        int rowCount = 0;

        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100)) {
            workbook.setCompressTempFiles(true);
            Sheet sheet = workbook.createSheet("导出数据");

            // 强制文本样式（"@"）用于所有 VARCHAR / 长编号 / 身份证 / 住院号 / 手机号
            CellStyle textStyle = workbook.createCellStyle();
            DataFormat fmt = workbook.createDataFormat();
            textStyle.setDataFormat(fmt.getFormat("@"));

            CellStyle headerStyle = workbook.createCellStyle();
            Font boldFont = workbook.createFont();
            boldFont.setBold(true);
            headerStyle.setFont(boldFont);

            // 表头
            Row headerRow = sheet.createRow(0);
            for (int c = 0; c < columns.size(); c++) {
                Cell cell = headerRow.createCell(c);
                cell.setCellValue(columns.get(c).getName());
                cell.setCellStyle(headerStyle);
            }

            // 数据行流式写出
            while (rs.next()) {
                rowCount++;
                Row row = sheet.createRow(rowCount);
                Map<String, Object> snapRow = rowCount <= SNAPSHOT_LIMIT ? new LinkedHashMap<>() : null;

                for (int c = 0; c < columns.size(); c++) {
                    ColumnSchema col = columns.get(c);
                    Object val = rs.getObject(c + 1);
                    if (cellPostProcessor != null) {
                        val = cellPostProcessor.apply(col, val);
                    }
                    if (snapRow != null) {
                        snapRow.put(col.getName(), normalizeSnapshotValue(val));
                    }

                    Cell cell = row.createCell(c);
                    writeExcelCell(cell, col, val, textStyle);
                }
                if (snapRow != null) {
                    snapshotRows.add(snapRow);
                }
            }

            try (OutputStream fos = new BufferedOutputStream(Files.newOutputStream(outputPath));
                 DigestOutputStream dos = new DigestOutputStream(fos, sha256)) {
                workbook.write(dos);
                dos.flush();
            } finally {
                workbook.dispose();
            }
        }

        long fileSize = Files.size(outputPath);
        String hex = HexFormat.of().formatHex(sha256.digest());
        return new WriteResult(rowCount, fileSize, hex, snapshotRows);
    }

    private void writeExcelCell(Cell cell, ColumnSchema col, Object val, CellStyle textStyle) {
        if (val == null) {
            cell.setBlank();
            return;
        }
        boolean forceText = "VARCHAR".equalsIgnoreCase(col.getDataType()) || col.isMasked();
        if (forceText) {
            cell.setCellStyle(textStyle);
            cell.setCellValue(String.valueOf(val));
            return;
        }
        if (val instanceof BigDecimal bd) {
            // 超过 15 位有效数字的长整数强制以文本写入，防 Excel 丢失末尾精度
            String plain = bd.stripTrailingZeros().toPlainString();
            if (plain.replace("-", "").replace(".", "").length() > 15) {
                cell.setCellStyle(textStyle);
                cell.setCellValue(plain);
            } else {
                cell.setCellValue(bd.doubleValue());
            }
            return;
        }
        if (val instanceof Number n) {
            if (val instanceof Long l && Math.abs(l) > 999_999_999_999_999L) {
                cell.setCellStyle(textStyle);
                cell.setCellValue(String.valueOf(l));
            } else {
                cell.setCellValue(n.doubleValue());
            }
            return;
        }
        if (val instanceof Boolean b) {
            cell.setCellValue(b);
            return;
        }
        cell.setCellStyle(textStyle);
        cell.setCellValue(String.valueOf(val));
    }

    private WriteResult writeCsv(ResultSet rs,
                                 List<ColumnSchema> columns,
                                 Path outputPath,
                                 BiFunction<ColumnSchema, Object, Object> cellPostProcessor) throws Exception {
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        List<Map<String, Object>> snapshotRows = new ArrayList<>(SNAPSHOT_LIMIT);
        int rowCount = 0;

        String[] headers = columns.stream().map(ColumnSchema::getName).toArray(String[]::new);

        try (OutputStream fos = new BufferedOutputStream(Files.newOutputStream(outputPath));
             DigestOutputStream dos = new DigestOutputStream(fos, sha256)) {
            // 写入 UTF-8 BOM 防 Excel 打开中文乱码
            dos.write(UTF8_BOM);
            try (OutputStreamWriter writer = new OutputStreamWriter(dos, StandardCharsets.UTF_8);
                 CSVPrinter printer = new CSVPrinter(writer, CSVFormat.RFC4180.builder().setHeader(headers).build())) {

                Object[] recordValues = new Object[columns.size()];
                while (rs.next()) {
                    rowCount++;
                    Map<String, Object> snapRow = rowCount <= SNAPSHOT_LIMIT ? new LinkedHashMap<>() : null;
                    for (int c = 0; c < columns.size(); c++) {
                        ColumnSchema col = columns.get(c);
                        Object val = rs.getObject(c + 1);
                        if (cellPostProcessor != null) {
                            val = cellPostProcessor.apply(col, val);
                        }
                        if (snapRow != null) {
                            snapRow.put(col.getName(), normalizeSnapshotValue(val));
                        }
                        recordValues[c] = sanitizeCsvCell(val);
                    }
                    printer.printRecord(recordValues);
                    if (snapRow != null) {
                        snapshotRows.add(snapRow);
                    }
                }
                printer.flush();
            }
        }

        long fileSize = Files.size(outputPath);
        String hex = HexFormat.of().formatHex(sha256.digest());
        return new WriteResult(rowCount, fileSize, hex, snapshotRows);
    }

    /**
     * CSV 公式注入防护：对以 = / + / - / @ / Tab / CR 开头的非纯数字文本前置单引号 '
     */
    public String sanitizeCsvCell(Object val) {
        if (val == null) {
            return "";
        }
        String text = val instanceof BigDecimal bd ? bd.stripTrailingZeros().toPlainString() : String.valueOf(val);
        if (text.isEmpty()) {
            return "";
        }
        char first = text.charAt(0);
        if (first == '=' || first == '@' || first == '\t' || first == '\r') {
            return "'" + text;
        }
        if ((first == '+' || first == '-') && !PURE_SIGNED_NUMBER.matcher(text).matches()) {
            return "'" + text;
        }
        return text;
    }

    private Object normalizeSnapshotValue(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof BigDecimal bd) {
            return bd.stripTrailingZeros().toPlainString();
        }
        if (val instanceof Number || val instanceof Boolean || val instanceof String) {
            return val;
        }
        String s = String.valueOf(val);
        return s.length() > 500 ? s.substring(0, 500) + "..." : s;
    }

    public record WriteResult(int finalRowCount, long fileSize, String sha256, List<Map<String, Object>> snapshotRows) {
    }
}
