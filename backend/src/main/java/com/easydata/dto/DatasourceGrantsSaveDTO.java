package com.easydata.dto;

import java.io.Serializable;
import java.util.List;

/**
 * 覆盖保存数据源授权入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DatasourceGrantsSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 授权明细列表 */
    private List<GrantItem> grants;

    public List<GrantItem> getGrants() {
        return grants;
    }

    public void setGrants(List<GrantItem> grants) {
        this.grants = grants;
    }

    /**
     * 单条授权项
     */
    public static class GrantItem implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 对象类型：ROLE/DEPT/USER */
        private String targetType;

        /** 对象ID */
        private Long targetId;

        /** 允许提单选择 */
        private Boolean allowRequest;

        /** 允许 SQL 工作台连接 */
        private Boolean allowWorkbench;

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
}
