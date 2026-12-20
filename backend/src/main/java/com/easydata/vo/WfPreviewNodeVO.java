package com.easydata.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 提单路径预览节点视图（含发起人自选节点标识与合法候选人列表）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfPreviewNodeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String nodeId;
    private String nodeType;
    private String nodeName;
    private String assigneeType;
    private String dispatchMode;
    private String multiMode;
    private boolean initiatorSelect;
    private String selectMode;
    private Boolean selectRequired;
    private String releaseTiming;
    private String emptyPolicy;
    private List<UserBriefVO> resolvedUsers;
    private List<UserBriefVO> candidates;
    private List<String> candidateRoleNames;
    private String summary;

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeType() {
        return nodeType;
    }

    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public String getAssigneeType() {
        return assigneeType;
    }

    public void setAssigneeType(String assigneeType) {
        this.assigneeType = assigneeType;
    }

    public String getDispatchMode() {
        return dispatchMode;
    }

    public void setDispatchMode(String dispatchMode) {
        this.dispatchMode = dispatchMode;
    }

    public String getMultiMode() {
        return multiMode;
    }

    public void setMultiMode(String multiMode) {
        this.multiMode = multiMode;
    }

    public boolean isInitiatorSelect() {
        return initiatorSelect;
    }

    public void setInitiatorSelect(boolean initiatorSelect) {
        this.initiatorSelect = initiatorSelect;
    }

    public String getSelectMode() {
        return selectMode;
    }

    public void setSelectMode(String selectMode) {
        this.selectMode = selectMode;
    }

    public Boolean getSelectRequired() {
        return selectRequired;
    }

    public void setSelectRequired(Boolean selectRequired) {
        this.selectRequired = selectRequired;
    }

    public String getReleaseTiming() {
        return releaseTiming;
    }

    public void setReleaseTiming(String releaseTiming) {
        this.releaseTiming = releaseTiming;
    }

    public String getEmptyPolicy() {
        return emptyPolicy;
    }

    public void setEmptyPolicy(String emptyPolicy) {
        this.emptyPolicy = emptyPolicy;
    }

    public List<UserBriefVO> getResolvedUsers() {
        return resolvedUsers;
    }

    public void setResolvedUsers(List<UserBriefVO> resolvedUsers) {
        this.resolvedUsers = resolvedUsers;
    }

    public List<UserBriefVO> getCandidates() {
        return candidates;
    }

    public void setCandidates(List<UserBriefVO> candidates) {
        this.candidates = candidates;
    }

    public List<String> getCandidateRoleNames() {
        return candidateRoleNames;
    }

    public void setCandidateRoleNames(List<String> candidateRoleNames) {
        this.candidateRoleNames = candidateRoleNames;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    /**
     * 轻量用户信息（用于节点预览与自选下拉）
     */
    public static class UserBriefVO implements Serializable {

        private static final long serialVersionUID = 1L;

        private Long id;
        private String username;
        private String realName;
        private String deptName;

        public UserBriefVO() {
        }

        public UserBriefVO(Long id, String username, String realName, String deptName) {
            this.id = id;
            this.username = username;
            this.realName = realName;
            this.deptName = deptName;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getRealName() {
            return realName;
        }

        public void setRealName(String realName) {
            this.realName = realName;
        }

        public String getDeptName() {
            return deptName;
        }

        public void setDeptName(String deptName) {
            this.deptName = deptName;
        }
    }
}
