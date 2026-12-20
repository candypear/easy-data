package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审批流版本快照视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfVersionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long definitionId;
    private Integer versionNo;
    private String baseConfigJson;
    private String formJson;
    private String flowJson;
    private String advancedConfigJson;
    private Integer status;
    private LocalDateTime publishTime;
    private Long publisherId;
    private String publisherName;
    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDefinitionId() {
        return definitionId;
    }

    public void setDefinitionId(Long definitionId) {
        this.definitionId = definitionId;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
    }

    public String getBaseConfigJson() {
        return baseConfigJson;
    }

    public void setBaseConfigJson(String baseConfigJson) {
        this.baseConfigJson = baseConfigJson;
    }

    public String getFormJson() {
        return formJson;
    }

    public void setFormJson(String formJson) {
        this.formJson = formJson;
    }

    public String getFlowJson() {
        return flowJson;
    }

    public void setFlowJson(String flowJson) {
        this.flowJson = flowJson;
    }

    public String getAdvancedConfigJson() {
        return advancedConfigJson;
    }

    public void setAdvancedConfigJson(String advancedConfigJson) {
        this.advancedConfigJson = advancedConfigJson;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(LocalDateTime publishTime) {
        this.publishTime = publishTime;
    }

    public Long getPublisherId() {
        return publisherId;
    }

    public void setPublisherId(Long publisherId) {
        this.publisherId = publisherId;
    }

    public String getPublisherName() {
        return publisherName;
    }

    public void setPublisherName(String publisherName) {
        this.publisherName = publisherName;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
