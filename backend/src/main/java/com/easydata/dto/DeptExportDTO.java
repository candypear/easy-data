package com.easydata.dto;

/**
 * 科室导出筛选参数
 *
 * @author wzq
 * @date 2026-12-21
 */
public class DeptExportDTO {

    /** 科室名称关键词 */
    private String name;

    /** 负责人姓名关键词 */
    private String leaderName;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 导出文件名（不含扩展名） */
    private String filename;

    /** 筛选导出时是否自动保留祖先节点以防孤儿行（默认 true） */
    private Boolean includeAncestors = Boolean.TRUE;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLeaderName() {
        return leaderName;
    }

    public void setLeaderName(String leaderName) {
        this.leaderName = leaderName;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public Boolean getIncludeAncestors() {
        return includeAncestors;
    }

    public void setIncludeAncestors(Boolean includeAncestors) {
        this.includeAncestors = includeAncestors;
    }
}
