package com.easydata.vo;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * SQL 在线预览执行结果视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SqlExecuteResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String queryId;
    private Long execLogId;
    private String status;
    private List<SqlColumnDefVO> columns;
    private List<Map<String, Object>> rows;
    private Integer rowCount;
    private Boolean truncated;
    private Integer maxRows;
    private Long durationMs;
    private String message;

    public String getQueryId() {
        return queryId;
    }

    public void setQueryId(String queryId) {
        this.queryId = queryId;
    }

    public Long getExecLogId() {
        return execLogId;
    }

    public void setExecLogId(Long execLogId) {
        this.execLogId = execLogId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<SqlColumnDefVO> getColumns() {
        return columns;
    }

    public void setColumns(List<SqlColumnDefVO> columns) {
        this.columns = columns;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }

    public void setRows(List<Map<String, Object>> rows) {
        this.rows = rows;
    }

    public Integer getRowCount() {
        return rowCount;
    }

    public void setRowCount(Integer rowCount) {
        this.rowCount = rowCount;
    }

    public Boolean getTruncated() {
        return truncated;
    }

    public void setTruncated(Boolean truncated) {
        this.truncated = truncated;
    }

    public Integer getMaxRows() {
        return maxRows;
    }

    public void setMaxRows(Integer maxRows) {
        this.maxRows = maxRows;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * 查询结果列元信息
     */
    public static class SqlColumnDefVO implements Serializable {

        private static final long serialVersionUID = 1L;

        private String name;
        private String label;
        private String typeName;
        private Integer jdbcType;

        public SqlColumnDefVO() {
        }

        public SqlColumnDefVO(String name, String label, String typeName, Integer jdbcType) {
            this.name = name;
            this.label = label;
            this.typeName = typeName;
            this.jdbcType = jdbcType;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getTypeName() {
            return typeName;
        }

        public void setTypeName(String typeName) {
            this.typeName = typeName;
        }

        public Integer getJdbcType() {
            return jdbcType;
        }

        public void setJdbcType(Integer jdbcType) {
            this.jdbcType = jdbcType;
        }
    }
}
