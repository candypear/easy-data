package com.easydata.dto;

import java.io.Serializable;

/**
 * 审计日志 Excel 导出筛选条件入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class AuditExportDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日志分类：operation / login / sql / download */
    private String tab = "operation";
    private String module;
    private String action;
    private String keyword;
    private String result;
    private String startTime;
    private String endTime;

    public String getTab() {
        return tab;
    }

    public void setTab(String tab) {
        this.tab = tab;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }
}
