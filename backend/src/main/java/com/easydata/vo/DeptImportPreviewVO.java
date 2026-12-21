package com.easydata.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 科室导入预校验汇总视图
 *
 * @author wzq
 * @date 2026-12-21
 */
public class DeptImportPreviewVO {

    /** 导入策略：UPSERT（新增并更新）/ INSERT_ONLY（仅新增跳过已有） */
    private String mode;

    /** 总数据行数 */
    private Integer totalCount;

    /** 新增数量 */
    private Integer createCount;

    /** 原位更新数量 */
    private Integer updateCount;

    /** 调整上级数量 */
    private Integer moveCount;

    /** 跳过数量 */
    private Integer skipCount;

    /** 错误行数 */
    private Integer errorCount;

    /** 是否允许原子提交 */
    private Boolean canCommit;

    /** 逐行预校验明细 */
    private List<DeptImportRowVO> rows = new ArrayList<>();

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public Integer getCreateCount() {
        return createCount;
    }

    public void setCreateCount(Integer createCount) {
        this.createCount = createCount;
    }

    public Integer getUpdateCount() {
        return updateCount;
    }

    public void setUpdateCount(Integer updateCount) {
        this.updateCount = updateCount;
    }

    public Integer getMoveCount() {
        return moveCount;
    }

    public void setMoveCount(Integer moveCount) {
        this.moveCount = moveCount;
    }

    public Integer getSkipCount() {
        return skipCount;
    }

    public void setSkipCount(Integer skipCount) {
        this.skipCount = skipCount;
    }

    public Integer getErrorCount() {
        return errorCount;
    }

    public void setErrorCount(Integer errorCount) {
        this.errorCount = errorCount;
    }

    public Boolean getCanCommit() {
        return canCommit;
    }

    public void setCanCommit(Boolean canCommit) {
        this.canCommit = canCommit;
    }

    public List<DeptImportRowVO> getRows() {
        return rows;
    }

    public void setRows(List<DeptImportRowVO> rows) {
        this.rows = rows;
    }
}
