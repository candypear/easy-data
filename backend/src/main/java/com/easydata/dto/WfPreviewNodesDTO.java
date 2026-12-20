package com.easydata.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.Serializable;
import java.util.Map;

/**
 * 提单路径与发起人自选节点演算预览入参（必须显式指定 definitionId，不做跨流程自动匹配）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfPreviewNodesDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 显式指定的流程定义ID（提单页必传；设计器实时预览可同时传 flowJson） */
    private Long definitionId;

    /** 可选：指定版本ID（为空则默认使用已发布版本） */
    private Long versionId;

    /** 可选：设计器未保存实时预览传入的节点树 JSON */
    private JsonNode flowJson;

    /** 当前申请表单字段草稿值（用途分类、数据源、敏感级别、科室等） */
    private Map<String, Object> formValues;

    public Long getDefinitionId() {
        return definitionId;
    }

    public void setDefinitionId(Long definitionId) {
        this.definitionId = definitionId;
    }

    public Long getVersionId() {
        return versionId;
    }

    public void setVersionId(Long versionId) {
        this.versionId = versionId;
    }

    public JsonNode getFlowJson() {
        return flowJson;
    }

    public void setFlowJson(JsonNode flowJson) {
        this.flowJson = flowJson;
    }

    public Map<String, Object> getFormValues() {
        return formValues;
    }

    public void setFormValues(Map<String, Object> formValues) {
        this.formValues = formValues;
    }
}
