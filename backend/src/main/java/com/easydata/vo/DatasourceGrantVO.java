package com.easydata.vo;

import java.io.Serializable;

/**
 * 数据源授权配置视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DatasourceGrantVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long datasourceId;
    private String targetType;
    private Long targetId;
    private String targetName;
    private Boolean allowRequest;
    private Boolean allowWorkbench;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDatasourceId() {
        return datasourceId;
    }

    public void setDatasourceId(Long datasourceId) {
        this.datasourceId = datasourceId;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getTargetName() {
        return targetName;
    }

    public void setTargetName(String targetName) {
        this.targetName = targetName;
    }

    public Boolean getAllowRequest() {
        return allowRequest;
    }

    public void setAllowRequest(Boolean allowRequest) {
        this.allowRequest = allowRequest;
    }

    public Boolean getAllowWorkbench() {
        return allowWorkbench;
    }

    public void setAllowWorkbench(Boolean allowWorkbench) {
        this.allowWorkbench = allowWorkbench;
    }
}
