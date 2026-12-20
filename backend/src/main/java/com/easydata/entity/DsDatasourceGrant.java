package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 数据源访问授权实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("ds_datasource_grant")
public class DsDatasourceGrant extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 数据源ID */
    @TableField("datasource_id")
    private Long datasourceId;

    /** 授权对象类型：ROLE/DEPT/USER */
    @TableField("target_type")
    private String targetType;

    /** 授权对象ID */
    @TableField("target_id")
    private Long targetId;

    /** 允许提单选择：0-否 1-是 */
    @TableField("allow_request")
    private Integer allowRequest;

    /** 允许工作台连接：0-否 1-是 */
    @TableField("allow_workbench")
    private Integer allowWorkbench;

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

    public Integer getAllowRequest() {
        return allowRequest;
    }

    public void setAllowRequest(Integer allowRequest) {
        this.allowRequest = allowRequest;
    }

    public Integer getAllowWorkbench() {
        return allowWorkbench;
    }

    public void setAllowWorkbench(Integer allowWorkbench) {
        this.allowWorkbench = allowWorkbench;
    }

    @Override
    public String toString() {
        return "DsDatasourceGrant{" +
                "id=" + getId() +
                ", datasourceId=" + datasourceId +
                ", targetType='" + targetType + '\'' +
                ", targetId=" + targetId +
                ", allowRequest=" + allowRequest +
                ", allowWorkbench=" + allowWorkbench +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
