package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 审批流不可变版本快照实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("wf_version")
public class WfVersion extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属流程定义ID */
    @TableField("definition_id")
    private Long definitionId;

    /** 版本号，从1递增 */
    @TableField("version_no")
    private Integer versionNo;

    /** 1-基础设置快照JSON */
    @TableField("base_config_json")
    private String baseConfigJson;

    /** 2-表单设计控件Schema JSON */
    @TableField("form_json")
    private String formJson;

    /** 3-流程设计递归节点树JSON */
    @TableField("flow_json")
    private String flowJson;

    /** 4-高级设置快照JSON */
    @TableField("advanced_config_json")
    private String advancedConfigJson;

    /** 状态：0-草稿 1-已发布 2-历史版本 */
    @TableField("status")
    private Integer status;

    /** 发布时间 */
    @TableField("publish_time")
    private LocalDateTime publishTime;

    /** 发布人ID */
    @TableField("publisher_id")
    private Long publisherId;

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

    @Override
    public String toString() {
        return "WfVersion{" +
                "id=" + getId() +
                ", definitionId=" + definitionId +
                ", versionNo=" + versionNo +
                ", status=" + status +
                ", publishTime=" + publishTime +
                '}';
    }
}
