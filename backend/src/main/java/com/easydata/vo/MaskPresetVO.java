package com.easydata.vo;

import java.io.Serializable;

/**
 * 系统内置医疗脱敏预设视图
 *
 * @author wzq
 * @date 2026-12-20
 */
public class MaskPresetVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String code;
    private String name;
    private String category;
    private String example;
    private String description;

    public MaskPresetVO() {
    }

    public MaskPresetVO(String code, String name, String category, String example, String description) {
        this.code = code;
        this.name = name;
        this.category = category;
        this.example = example;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getExample() {
        return example;
    }

    public void setExample(String example) {
        this.example = example;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
