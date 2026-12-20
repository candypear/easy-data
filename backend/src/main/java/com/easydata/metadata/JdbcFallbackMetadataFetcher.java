package com.easydata.metadata;

import com.easydata.entity.DsDatasource;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 通用 JDBC DatabaseMetaData 兜底采集器（适配 Oracle / SQL Server 及其他标准 JDBC 驱动）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
@Order(100)
public class JdbcFallbackMetadataFetcher implements MetadataFetcher {

    @Override
    public boolean supports(String dbType) {
        return true;
    }

    @Override
    public List<String> fetchSchemas(Connection conn, DsDatasource ds) throws SQLException {
        Set<String> schemas = new LinkedHashSet<>();
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getSchemas()) {
            while (rs.next()) {
                String s = rs.getString("TABLE_SCHEM");
                if (StringUtils.hasText(s)) {
                    schemas.add(s.trim());
                }
            }
        }
        if (schemas.isEmpty() && StringUtils.hasText(ds.getDatabaseOrNs())) {
            schemas.add(ds.getDatabaseOrNs().trim());
        }
        return new ArrayList<>(schemas);
    }

    @Override
    public List<TableInfo> fetchTables(Connection conn, DsDatasource ds, String schema, String keyword, int limit) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        String schemaPattern = StringUtils.hasText(schema) ? schema.trim() : null;
        String tablePattern = StringUtils.hasText(keyword) ? "%" + keyword.trim() + "%" : "%";
        List<TableInfo> list = new ArrayList<>();
        try (ResultSet rs = meta.getTables(conn.getCatalog(), schemaPattern, tablePattern, new String[]{"TABLE", "VIEW"})) {
            while (rs.next()) {
                String sName = rs.getString("TABLE_SCHEM");
                if (!StringUtils.hasText(sName)) {
                    sName = rs.getString("TABLE_CAT");
                }
                String tName = rs.getString("TABLE_NAME");
                String tType = rs.getString("TABLE_TYPE");
                String remarks = rs.getString("REMARKS");
                list.add(new TableInfo(sName, tName,
                        tType != null && tType.toUpperCase().contains("VIEW") ? "VIEW" : "TABLE",
                        remarks));
                if (limit > 0 && list.size() >= limit) {
                    break;
                }
            }
        }
        return list;
    }

    @Override
    public List<ColumnInfo> fetchColumns(Connection conn, DsDatasource ds, String schema, String tableName) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        String schemaPattern = StringUtils.hasText(schema) ? schema.trim() : null;
        Set<String> pkCols = new HashSet<>();
        try (ResultSet pkRs = meta.getPrimaryKeys(conn.getCatalog(), schemaPattern, tableName.trim())) {
            while (pkRs.next()) {
                pkCols.add(pkRs.getString("COLUMN_NAME"));
            }
        } catch (Exception ignored) {
        }

        List<ColumnInfo> columns = new ArrayList<>();
        try (ResultSet rs = meta.getColumns(conn.getCatalog(), schemaPattern, tableName.trim(), "%")) {
            int pos = 1;
            while (rs.next()) {
                String colName = rs.getString("COLUMN_NAME");
                String typeName = rs.getString("TYPE_NAME");
                int colSize = rs.getInt("COLUMN_SIZE");
                Integer sizeObj = rs.wasNull() ? null : colSize;
                boolean nullable = rs.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls;
                int ord = rs.getInt("ORDINAL_POSITION");
                if (rs.wasNull() || ord <= 0) {
                    ord = pos;
                }
                String remarks = rs.getString("REMARKS");
                columns.add(new ColumnInfo(colName, typeName, sizeObj, nullable, pkCols.contains(colName), null, ord, remarks));
                pos++;
            }
        }
        return columns;
    }
}
