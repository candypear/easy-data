package com.easydata.dto;

import java.io.Serializable;
import java.util.List;

/**
 * 用户导出 Excel 入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class UserExportDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 导出文件名 */
    private String filename;

    /** 筛选关键词 */
    private String keyword;

    /** 筛选科室ID */
    private Long deptId;

    /** 筛选状态 */
    private Integer status;

    /** 导出列清单 */
    private List<ExportColumnItem> columns;

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public List<ExportColumnItem> getColumns() {
        return columns;
    }

    public void setColumns(List<ExportColumnItem> columns) {
        this.columns = columns;
    }

    /**
     * 导出列定义
     */
    public static class ExportColumnItem implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 字段键 */
        private String key;

        /** 表头名称 */
        private String title;

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }
    }
}
