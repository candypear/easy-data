package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 平台全局操作审计日志实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sys_audit_log")
public class SysAuditLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 操作人ID */
    @TableField("operator_id")
    private Long operatorId;

    /** 操作人姓名 */
    @TableField("operator_name")
    private String operatorName;

    /** 模块：AUTH/USER/ROLE/DRIVER/DATASOURCE/WORKFLOW/EXPORT/ARCHIVE */
    @TableField("module")
    private String module;

    /** 动作编码 */
    @TableField("action")
    private String action;

    /** 目标对象类型 */
    @TableField("target_type")
    private String targetType;

    /** 目标对象ID */
    @TableField("target_id")
    private String targetId;

    /** 脱敏后的变更摘要JSON */
    @TableField("detail_json")
    private String detailJson;

    /** 请求追踪ID（对应 X-Trace-Id） */
    @TableField("trace_id")
    private String traceId;

    /** 客户端IP */
    @TableField("client_ip")
    private String clientIp;

    /** 结果：SUCCESS/FAIL/DENIED */
    @TableField("result")
    private String result;

    /** 失败原因 */
    @TableField("error_msg")
    private String errorMsg;

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

    public String getDetailJson() {
        return detailJson;
    }

    public void setDetailJson(String detailJson) {
        this.detailJson = detailJson;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    @Override
    public String toString() {
        return "SysAuditLog{" +
                "id=" + getId() +
                ", operatorId=" + operatorId +
                ", operatorName='" + operatorName + '\'' +
                ", module='" + module + '\'' +
                ", action='" + action + '\'' +
                ", targetType='" + targetType + '\'' +
                ", targetId='" + targetId + '\'' +
                ", traceId='" + traceId + '\'' +
                ", result='" + result + '\'' +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
