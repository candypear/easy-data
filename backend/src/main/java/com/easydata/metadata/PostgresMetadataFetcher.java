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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * PostgreSQL 专属元数据采集器
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
@Order(30)
public class PostgresMetadataFetcher implements MetadataFetcher {

    @Override
    public boolean supports(String dbType) {
        return "POSTGRESQL".equalsIgnoreCase(dbType);
    }

    @Override
    public List<String> fetchSchemas(Connection conn, DsDatasource ds) throws SQLException {
        String sql = "SELECT schema_name FROM information_schema.schemata "
                + "WHERE schema_name NOT LIKE 'pg_%' AND schema_name <> 'information_schema' "
                + "ORDER BY schema_name";
        List<String> schemas = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                schemas.add(rs.getString(1));
            }
        }
        return schemas;
    }

    @Override
    public List<TableInfo> fetchTables(Connection conn, DsDatasource ds, String schema, String keyword, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT n.nspname, c.relname, CASE WHEN c.relkind = 'v' THEN 'VIEW' ELSE 'TABLE' END, "
                        + "COALESCE(obj_description(c.oid, 'pg_class'), '') "
                        + "FROM pg_catalog.pg_class c "
                        + "JOIN pg_catalog.pg_namespace n ON n.oid = c.relnamespace "
                        + "WHERE c.relkind IN ('r', 'p', 'v', 'm') "
                        + "AND n.nspname NOT LIKE 'pg_%' AND n.nspname <> 'information_schema' ");
        List<Object> params = new ArrayList<>();
        if (StringUtils.hasText(schema)) {
            sql.append("AND n.nspname = ? ");
            params.add(schema.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String like = "%" + keyword.trim() + "%";
            sql.append("AND (c.relname ILIKE ? OR COALESCE(obj_description(c.oid, 'pg_class'), '') ILIKE ?) ");
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY n.nspname, c.relname ");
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
                    list.add(new TableInfo(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)));
                }
            }
        }
        return list;
    }

    @Override
    public List<ColumnInfo> fetchColumns(Connection conn, DsDatasource ds, String schema, String tableName) throws SQLException {
        String effectiveSchema = StringUtils.hasText(schema) ? schema.trim() : "public";
        Set<String> pkCols = new HashSet<>();
        String pkSql = "SELECT a.attname FROM pg_index i "
                + "JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = ANY(i.indkey) "
                + "JOIN pg_class c ON c.oid = i.indrelid "
                + "JOIN pg_namespace n ON n.oid = c.relnamespace "
                + "WHERE i.indisprimary AND n.nspname = ? AND c.relname = ?";
        try (PreparedStatement ps = conn.prepareStatement(pkSql)) {
            ps.setString(1, effectiveSchema);
            ps.setString(2, tableName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pkCols.add(rs.getString(1));
                }
            }
        } catch (Exception ignored) {
        }

        String sql = "SELECT cols.column_name, cols.udt_name, cols.character_maximum_length, "
                + "cols.is_nullable, cols.ordinal_position, "
                + "COALESCE(pg_catalog.col_description(c.oid, cols.ordinal_position::int), '') "
                + "FROM information_schema.columns cols "
                + "LEFT JOIN pg_catalog.pg_namespace n ON n.nspname = cols.table_schema "
                + "LEFT JOIN pg_catalog.pg_class c ON c.relnamespace = n.oid AND c.relname = cols.table_name "
                + "WHERE cols.table_schema = ? AND cols.table_name = ? "
                + "ORDER BY cols.ordinal_position";
        List<ColumnInfo> columns = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, effectiveSchema);
            ps.setString(2, tableName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String colName = rs.getString(1);
                    String dataType = rs.getString(2);
                    int len = rs.getInt(3);
                    Integer colSize = rs.wasNull() ? null : len;
                    boolean nullable = !"NO".equalsIgnoreCase(rs.getString(4));
                    int ord = rs.getInt(5);
                    String comment = rs.getString(6);
                    columns.add(new ColumnInfo(colName, dataType, colSize, nullable, pkCols.contains(colName), null, ord, comment));
                }
            }
        }
        return columns;
    }
}
