package com.easydata.metadata;

import com.easydata.entity.DsDatasource;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * MySQL 专属元数据采集器（基于 INFORMATION_SCHEMA 高速采集表注释与列注释）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
@Order(20)
public class MysqlMetadataFetcher implements MetadataFetcher {

    private static final Set<String> SYSTEM_SCHEMAS = Set.of(
            "information_schema", "mysql", "performance_schema", "sys");

    @Override
    public boolean supports(String dbType) {
        return "MYSQL".equalsIgnoreCase(dbType);
    }

    @Override
    public List<String> fetchSchemas(Connection conn, DsDatasource ds) throws SQLException {
        List<String> schemas = new ArrayList<>();
        if (StringUtils.hasText(ds.getDatabaseOrNs())) {
            schemas.add(ds.getDatabaseOrNs().trim());
            return schemas;
        }
        String sql = "SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA ORDER BY SCHEMA_NAME";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String name = rs.getString(1);
                if (StringUtils.hasText(name) && !SYSTEM_SCHEMAS.contains(name.toLowerCase())) {
                    schemas.add(name);
                }
            }
        }
        return schemas;
    }

    @Override
    public List<TableInfo> fetchTables(Connection conn, DsDatasource ds, String schema, String keyword, int limit) throws SQLException {
        String targetSchema = StringUtils.hasText(schema) ? schema.trim() : ds.getDatabaseOrNs();
        StringBuilder sql = new StringBuilder(
                "SELECT TABLE_SCHEMA, TABLE_NAME, TABLE_TYPE, TABLE_COMMENT "
                        + "FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = ? ");
        List<Object> params = new ArrayList<>();
        params.add(targetSchema);
        if (StringUtils.hasText(keyword)) {
            String like = "%" + keyword.trim() + "%";
            sql.append("AND (TABLE_NAME LIKE ? OR TABLE_COMMENT LIKE ?) ");
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY TABLE_NAME ");
        if (limit > 0) {
            sql.append("LIMIT ").append(limit);
        }

        List<TableInfo> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String sName = rs.getString(1);
                    String tName = rs.getString(2);
                    String rawType = rs.getString(3);
                    String tType = rawType != null && rawType.toUpperCase().contains("VIEW") ? "VIEW" : "TABLE";
                    String comment = rs.getString(4);
                    list.add(new TableInfo(sName, tName, tType, comment));
                }
            }
        }
        return list;
    }

    @Override
    public List<ColumnInfo> fetchColumns(Connection conn, DsDatasource ds, String schema, String tableName) throws SQLException {
        String targetSchema = StringUtils.hasText(schema) ? schema.trim() : ds.getDatabaseOrNs();
        String sql = "SELECT COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, NUMERIC_PRECISION, "
                + "IS_NULLABLE, COLUMN_KEY, ORDINAL_POSITION, COLUMN_COMMENT "
                + "FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? "
                + "ORDER BY ORDINAL_POSITION";
        List<ColumnInfo> columns = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, targetSchema);
            ps.setString(2, tableName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String colName = rs.getString(1);
                    String dataType = rs.getString(2);
                    long charLen = rs.getLong(3);
                    Integer colSize = rs.wasNull() ? null : (int) Math.min(charLen, Integer.MAX_VALUE);
                    if (colSize == null) {
                        int numPrec = rs.getInt(4);
                        if (!rs.wasNull()) {
                            colSize = numPrec;
                        }
                    }
                    boolean nullable = !"NO".equalsIgnoreCase(rs.getString(5));
                    boolean isPk = "PRI".equalsIgnoreCase(rs.getString(6));
                    int ord = rs.getInt(7);
                    String comment = rs.getString(8);
                    columns.add(new ColumnInfo(colName, dataType, colSize, nullable, isPk, null, ord, comment));
                }
            }
        }
        return columns;
    }
}
