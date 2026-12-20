package com.easydata.vo;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 用户批量导入进度视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class UserImportProgressVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 导入任务ID */
    private String taskId;

    /** 任务状态：running / completed / failed */
    private String status;

    /** 总行数 */
    private Integer total;

    /** 已处理行数 */
    private Integer processed;

    /** 成功行数 */
    private Integer successCount;

    /** 失败行数 */
    private Integer failCount;

    /** 进度百分比 */
    private Integer percent;

    /** 导入日志明细 */
    private List<ImportLogEntry> logs;

    /** 失败行数据 */
    private List<Map<String, String>> failedRows;

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }

    public Integer getProcessed() {
        return processed;
    }

    public void setProcessed(Integer processed) {
        this.processed = processed;
    }

    public Integer getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(Integer successCount) {
        this.successCount = successCount;
    }

    public Integer getFailCount() {
        return failCount;
    }

    public void setFailCount(Integer failCount) {
        this.failCount = failCount;
    }

    public Integer getPercent() {
        return percent;
    }

    public void setPercent(Integer percent) {
        this.percent = percent;
    }

    public List<ImportLogEntry> getLogs() {
        return logs;
    }

    public void setLogs(List<ImportLogEntry> logs) {
        this.logs = logs;
    }

    public List<Map<String, String>> getFailedRows() {
        return failedRows;
    }

    public void setFailedRows(List<Map<String, String>> failedRows) {
        this.failedRows = failedRows;
    }

    /**
     * 导入单条日志
     */
    public static class ImportLogEntry implements Serializable {

        private static final long serialVersionUID = 1L;

        private String id;
        private String level;
        private String message;
        private String time;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getLevel() {
            return level;
        }

        public void setLevel(String level) {
            this.level = level;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public String getTime() {
            return time;
        }

        public void setTime(String time) {
            this.time = time;
        }
    }
}
