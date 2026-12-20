package com.easydata.metadata;

import com.easydata.entity.DsDatasource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * InterSystems Caché 2016.2 专项元数据采集器（INFORMATION_SCHEMA + %Dictionary.* 注释与引用类回退）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
@Order(10)
public class CacheMetadataFetcher implements MetadataFetcher {

    private static final Logger log = LoggerFactory.getLogger(CacheMetadataFetcher.class);

    @Override
    public boolean supports(String dbType) {
        return "CACHE".equalsIgnoreCase(dbType);
    }

    @Override
    public List<String> fetchSchemas(Connection conn, DsDatasource ds) throws SQLException {
        Set<String> schemas = new LinkedHashSet<>();
        String sql = "SELECT DISTINCT TABLE_SCHEMA FROM INFORMATION_SCHEMA.TABLES "
                + "WHERE TABLE_SCHEMA IS NOT NULL ORDER BY TABLE_SCHEMA";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String schema = rs.getString(1);
                if (StringUtils.hasText(schema) && !schema.startsWith("%") && !schema.startsWith("INFORMATION_SCHEMA")) {
                    schemas.add(schema.trim());
                }
            }
        }
        return new ArrayList<>(schemas);
    }

    @Override
    public List<TableInfo> fetchTables(Connection conn, DsDatasource ds, String schema, String keyword, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ");
        if (limit > 0) {
            sql.append("TOP ").append(limit).append(' ');
        }
        sql.append("TABLE_SCHEMA, TABLE_NAME, TABLE_TYPE, DESCRIPTION ")
                .append("FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE IN ('BASE TABLE', 'VIEW', 'TABLE') ");

        List<Object> params = new ArrayList<>();
        if (StringUtils.hasText(schema)) {
            sql.append("AND TABLE_SCHEMA = ? ");
            params.add(schema.trim());
        } else {
            sql.append("AND SUBSTRING(TABLE_SCHEMA, 1, 1) <> '%' AND TABLE_SCHEMA <> 'INFORMATION_SCHEMA' ");
        }
        if (StringUtils.hasText(keyword)) {
            String like = "%" + keyword.trim().toUpperCase() + "%";
            sql.append("AND (UPPER(TABLE_NAME) LIKE ? OR UPPER(COALESCE(DESCRIPTION, '')) LIKE ?) ");
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY TABLE_SCHEMA, TABLE_NAME");

        List<TableInfo> list = new ArrayList<>();
        Map<String, String> classDescFallback = loadClassDescriptionsQuietly(conn, schema);

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String sName = safeTrim(rs.getString(1));
                    String tName = safeTrim(rs.getString(2));
                    String rawType = safeTrim(rs.getString(3));
                    String tType = rawType.toUpperCase().contains("VIEW") ? "VIEW" : "TABLE";
                    String desc = safeTrim(rs.getString(4));
                    if (desc.isEmpty()) {
                        desc = classDescFallback.getOrDefault((sName + "." + tName).toUpperCase(),
                                classDescFallback.getOrDefault(tName.toUpperCase(), ""));
                    }
                    list.add(new TableInfo(sName, tName, tType, truncate(desc, 500)));
                }
            }
        }
        return list;
    }

    @Override
    public List<ColumnInfo> fetchColumns(Connection conn, DsDatasource ds, String schema, String tableName) throws SQLException {
        String effectiveSchema = StringUtils.hasText(schema) ? schema.trim() : "SQLUser";
        String cleanTable = tableName.trim();

        // 从 %Dictionary.CompiledProperty 回退补充字段中文 Description 与外键引用类（用于 -> 箭头补全）
        Map<String, PropertyExtra> propExtras = loadPropertyExtrasQuietly(conn, effectiveSchema, cleanTable);

        String sql = "SELECT COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, IS_NULLABLE, "
                + "ORDINAL_POSITION, DESCRIPTION, PRIMARY_KEY "
                + "FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? "
                + "ORDER BY ORDINAL_POSITION";
        List<ColumnInfo> columns = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, effectiveSchema);
            ps.setString(2, cleanTable);
            try (ResultSet rs = ps.executeQuery()) {
                int pos = 1;
                while (rs.next()) {
                    String colName = safeTrim(rs.getString(1));
                    String dataType = safeTrim(rs.getString(2));
                    int rawLen = rs.getInt(3);
                    Integer colSize = rs.wasNull() ? null : rawLen;
                    String nullableStr = safeTrim(rs.getString(4));
                    boolean nullable = !"NO".equalsIgnoreCase(nullableStr);
                    int ord = rs.getInt(5);
                    if (rs.wasNull() || ord <= 0) {
                        ord = pos;
                    }
                    String desc = safeTrim(rs.getString(6));
                    String pkFlag = safeTrim(rs.getString(7));
                    boolean isPk = "YES".equalsIgnoreCase(pkFlag) || "1".equals(pkFlag)
                            || "ID".equalsIgnoreCase(colName) || colName.toUpperCase().endsWith("_ROWID");

                    PropertyExtra extra = propExtras.get(colName.toUpperCase());
                    if (desc.isEmpty() && extra != null && StringUtils.hasText(extra.description)) {
                        desc = extra.description;
                    }
                    String refTable = extra == null ? null : extra.refTargetTable;

                    columns.add(new ColumnInfo(
                            colName,
                            dataType.isEmpty() ? "VARCHAR" : dataType,
                            colSize,
                            nullable,
                            isPk,
                            refTable,
                            ord,
                            truncate(desc, 500)
                    ));
                    pos++;
                }
            }
        }
        return columns;
    }

    /**
     * 通过 %Dictionary.ClassDefinition 回退补充表注释（权限不足时静默降级）
     */
    private Map<String, String> loadClassDescriptionsQuietly(Connection conn, String schema) {
        Map<String, String> map = new HashMap<>();
        String sql = "SELECT Name, SqlTableName, Description FROM %Dictionary.ClassDefinition "
                + "WHERE Description IS NOT NULL AND Description <> ''";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setQueryTimeout(5);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String className = safeTrim(rs.getString(1));
                    String sqlTable = safeTrim(rs.getString(2));
                    String desc = cleanDoc(rs.getString(3));
                    if (desc.isEmpty()) {
                        continue;
                    }
                    if (!sqlTable.isEmpty()) {
                        map.put(sqlTable.toUpperCase(), desc);
                    }
                    if (!className.isEmpty()) {
                        int lastDot = className.lastIndexOf('.');
                        if (lastDot > 0) {
                            String pkg = className.substring(0, lastDot).replace('.', '_');
                            String cls = sqlTable.isEmpty() ? className.substring(lastDot + 1) : sqlTable;
                            map.put((pkg + "." + cls).toUpperCase(), desc);
                            if ("User".equalsIgnoreCase(pkg)) {
                                map.put(("SQLUSER." + cls).toUpperCase(), desc);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Caché %Dictionary.ClassDefinition 注释回退已降级：{}", e.getMessage());
        }
        return map;
    }

    /**
     * 通过 %Dictionary.CompiledClass + %Dictionary.CompiledProperty 补充字段中文描述及引用表
     */
    private Map<String, PropertyExtra> loadPropertyExtrasQuietly(Connection conn, String schema, String tableName) {
        Map<String, PropertyExtra> map = new HashMap<>();
        String sql = "SELECT p.Name, p.SqlFieldName, p.Type, p.Description "
                + "FROM %Dictionary.CompiledProperty p "
                + "INNER JOIN %Dictionary.CompiledClass c ON p.parent = c.Name "
                + "WHERE c.SqlTableName = ? OR c.Name = ?";
        String guessClassName = ("SQLUser".equalsIgnoreCase(schema) ? "User" : schema.replace('_', '.')) + "." + tableName;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setQueryTimeout(5);
            ps.setString(1, tableName);
            ps.setString(2, guessClassName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String propName = safeTrim(rs.getString(1));
                    String sqlField = safeTrim(rs.getString(2));
                    String propType = safeTrim(rs.getString(3));
                    String desc = cleanDoc(rs.getString(4));
                    String refTarget = (propType.contains(".") && !propType.startsWith("%")) ? propType : null;
                    PropertyExtra extra = new PropertyExtra(desc, refTarget);
                    if (!sqlField.isEmpty()) {
                        map.put(sqlField.toUpperCase(), extra);
                    }
                    if (!propName.isEmpty()) {
                        map.putIfAbsent(propName.toUpperCase(), extra);
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Caché %Dictionary.CompiledProperty 注释回退已降级：{}", e.getMessage());
        }
        return map;
    }

    private String cleanDoc(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("\\s+", " ").trim();
    }

    private String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    private String truncate(String s, int maxLen) {
        if (s == null || s.length() <= maxLen) {
            return s == null ? "" : s;
        }
        return s.substring(0, maxLen);
    }

    private static class PropertyExtra {
        private final String description;
        private final String refTargetTable;

        private PropertyExtra(String description, String refTargetTable) {
            this.description = description;
            this.refTargetTable = refTargetTable;
        }
    }
}
