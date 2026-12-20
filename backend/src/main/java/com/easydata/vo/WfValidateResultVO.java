package com.easydata.vo;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 流程发布前静态合法性校验结果视图
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfValidateResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private boolean valid;
    private List<ValidationError> errors;

    public static WfValidateResultVO of(List<ValidationError> errors) {
        WfValidateResultVO vo = new WfValidateResultVO();
        List<ValidationError> list = errors != null ? errors : Collections.emptyList();
        vo.setErrors(list);
        vo.setValid(list.isEmpty());
        return vo;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public List<ValidationError> getErrors() {
        return errors;
    }

    public void setErrors(List<ValidationError> errors) {
        this.errors = errors;
    }

    public static class ValidationError implements Serializable {

        private static final long serialVersionUID = 1L;

        private String nodeId;
        private String message;

        public ValidationError() {
        }

        public ValidationError(String nodeId, String message) {
            this.nodeId = nodeId;
            this.message = message;
        }

        public String getNodeId() {
            return nodeId;
        }

        public void setNodeId(String nodeId) {
            this.nodeId = nodeId;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
