package com.easydata.metadata;

import com.easydata.entity.DsDatasource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 多源数据库元数据采集 SPI 接口（支持分层懒加载与方言专属注释回退）
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface MetadataFetcher {

    /**
     * 判断当前采集器是否支持目标数据库方言
     *
     * @param dbType 方言类型：CACHE/MYSQL/POSTGRESQL/ORACLE/SQLSERVER
     * @return 是否支持
     */
    boolean supports(String dbType);

    /**
     * 采集可见 Schema / 命名空间列表
     *
     * @param conn 目标库 JDBC 连接
     * @param ds   数据源配置
     * @return Schema 名称列表
     * @throws SQLException JDBC 异常
     */
    List<String> fetchSchemas(Connection conn, DsDatasource ds) throws SQLException;

    /**
     * 采集表或视图索引（仅表级元信息，不扫全量列）
     *
     * @param conn    目标库 JDBC 连接
     * @param ds      数据源配置
     * @param schema  可选指定 Schema
     * @param keyword 可选表名/注释搜索关键词
     * @param limit   最大返回条数（<=0 表示不限制）
     * @return 表索引信息列表
     * @throws SQLException JDBC 异常
     */
    List<TableInfo> fetchTables(Connection conn, DsDatasource ds, String schema, String keyword, int limit) throws SQLException;

    /**
     * 懒加载采集单张表的全部列定义、主键标记与中文注释
     *
     * @param conn      目标库 JDBC 连接
     * @param ds        数据源配置
     * @param schema    Schema 名称
     * @param tableName 表名
     * @return 列元信息列表
     * @throws SQLException JDBC 异常
     */
    List<ColumnInfo> fetchColumns(Connection conn, DsDatasource ds, String schema, String tableName) throws SQLException;

    /**
     * 采集到的表级元信息
     */
    class TableInfo {
        private String schemaName;
        private String tableName;
        private String tableType;
        private String tableComment;

        public TableInfo(String schemaName, String tableName, String tableType, String tableComment) {
            this.schemaName = schemaName == null ? "" : schemaName;
            this.tableName = tableName;
            this.tableType = tableType == null ? "TABLE" : tableType;
            this.tableComment = tableComment == null ? "" : tableComment;
        }

        public String getSchemaName() {
            return schemaName;
        }

        public String getTableName() {
            return tableName;
        }

        public String getTableType() {
            return tableType;
        }

        public String getTableComment() {
            return tableComment;
        }
    }

    /**
     * 采集到的列级元信息
     */
    class ColumnInfo {
        private String columnName;
        private String dataType;
        private Integer columnSize;
        private boolean nullable;
        private boolean primaryKey;
        private String refTargetTable;
        private int ordinalPosition;
        private String columnComment;

        public ColumnInfo(String columnName,
                          String dataType,
                          Integer columnSize,
                          boolean nullable,
                          boolean primaryKey,
                          String refTargetTable,
                          int ordinalPosition,
                          String columnComment) {
            this.columnName = columnName;
            this.dataType = dataType == null ? "VARCHAR" : dataType;
            this.columnSize = columnSize;
            this.nullable = nullable;
            this.primaryKey = primaryKey;
            this.refTargetTable = refTargetTable;
            this.ordinalPosition = ordinalPosition;
            this.columnComment = columnComment == null ? "" : columnComment;
        }

        public String getColumnName() {
            return columnName;
        }

        public String getDataType() {
            return dataType;
        }

        public Integer getColumnSize() {
            return columnSize;
        }

        public boolean isNullable() {
            return nullable;
        }

        public boolean isPrimaryKey() {
            return primaryKey;
        }

        public String getRefTargetTable() {
            return refTargetTable;
        }

        public int getOrdinalPosition() {
            return ordinalPosition;
        }

        public String getColumnComment() {
            return columnComment;
        }
    }
}
