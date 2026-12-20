package com.easydata.dto;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 工单提交 / 重提交入参（携带发起人自选节点审批人映射）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DataRequestSubmitDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Map<String, List<Long>> selectedAssignees;

    public Map<String, List<Long>> getSelectedAssignees() {
        return selectedAssignees;
    }

    public void setSelectedAssignees(Map<String, List<Long>> selectedAssignees) {
        this.selectedAssignees = selectedAssignees;
    }
}
