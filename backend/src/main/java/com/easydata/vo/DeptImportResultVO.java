package com.easydata.vo;

/**
 * 科室导入提交结果视图
 *
 * @author wzq
 * @date 2026-12-21
 */
public class DeptImportResultVO {

    /** 实际新增科室数 */
    private Integer createdCount;

    /** 实际原位更新科室数 */
    private Integer updatedCount;

    /** 实际调整上级科室数 */
    private Integer movedCount;

    /** 跳过科室数 */
    private Integer skippedCount;

    /** 处理总行数 */
    private Integer totalProcessed;

    public Integer getCreatedCount() {
        return createdCount;
    }

    public void setCreatedCount(Integer createdCount) {
        this.createdCount = createdCount;
    }

    public Integer getUpdatedCount() {
        return updatedCount;
    }

    public void setUpdatedCount(Integer updatedCount) {
        this.updatedCount = updatedCount;
    }

    public Integer getMovedCount() {
        return movedCount;
    }

    public void setMovedCount(Integer movedCount) {
        this.movedCount = movedCount;
    }

    public Integer getSkippedCount() {
        return skippedCount;
    }

    public void setSkippedCount(Integer skippedCount) {
        this.skippedCount = skippedCount;
    }

    public Integer getTotalProcessed() {
        return totalProcessed;
    }

    public void setTotalProcessed(Integer totalProcessed) {
        this.totalProcessed = totalProcessed;
    }
}
