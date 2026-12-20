package com.easydata.vo;

import java.io.Serializable;

/**
 * 敏感列自动探测告警视图
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SensitiveWarningVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String columnName;
    private String originColumn;
    private String sensitiveType;
    private String recommendedPreset;
    private String reason;
    private Double sampleHitRate;

    public SensitiveWarningVO() {
    }

    public SensitiveWarningVO(String columnName, String originColumn, String sensitiveType,
                              String recommendedPreset, String reason, Double sampleHitRate) {
        this.columnName = columnName;
        this.originColumn = originColumn;
        this.sensitiveType = sensitiveType;
        this.recommendedPreset = recommendedPreset;
        this.reason = reason;
        this.sampleHitRate = sampleHitRate;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getOriginColumn() {
        return originColumn;
    }

    public void setOriginColumn(String originColumn) {
        this.originColumn = originColumn;
    }

    public String getSensitiveType() {
        return sensitiveType;
    }

    public void setSensitiveType(String sensitiveType) {
        this.sensitiveType = sensitiveType;
    }

    public String getRecommendedPreset() {
        return recommendedPreset;
    }

    public void setRecommendedPreset(String recommendedPreset) {
        this.recommendedPreset = recommendedPreset;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Double getSampleHitRate() {
        return sampleHitRate;
    }

    public void setSampleHitRate(Double sampleHitRate) {
        this.sampleHitRate = sampleHitRate;
    }
}
