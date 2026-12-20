package com.easydata.pipeline;

import java.io.Serializable;

/**
 * 流水线列 Schema 与血缘描述（改名不丢失 originColumn）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class ColumnSchema implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private String originColumn;
    private String dataType;
    private boolean masked;
    private String maskPreset;

    public ColumnSchema() {
    }

    public ColumnSchema(String name, String originColumn, String dataType, boolean masked, String maskPreset) {
        this.name = name;
        this.originColumn = originColumn;
        this.dataType = dataType;
        this.masked = masked;
        this.maskPreset = maskPreset;
    }

    public ColumnSchema copy() {
        return new ColumnSchema(name, originColumn, dataType, masked, maskPreset);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getOriginColumn() {
        return originColumn;
    }

    public void setOriginColumn(String originColumn) {
        this.originColumn = originColumn;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public boolean isMasked() {
        return masked;
    }

    public void setMasked(boolean masked) {
        this.masked = masked;
    }

    public String getMaskPreset() {
        return maskPreset;
    }

    public void setMaskPreset(String maskPreset) {
        this.maskPreset = maskPreset;
    }
}
