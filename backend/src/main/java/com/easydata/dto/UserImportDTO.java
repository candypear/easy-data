package com.easydata.dto;

import jakarta.validation.constraints.NotEmpty;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 用户批量导入入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class UserImportDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 解析后的导入行列表 */
    @NotEmpty(message = "导入数据不能为空")
    private List<Map<String, String>> rows;

    /** 重复账号策略：skip-跳过 overwrite-覆盖 */
    private String duplicateStrategy = "skip";

    public List<Map<String, String>> getRows() {
        return rows;
    }

    public void setRows(List<Map<String, String>> rows) {
        this.rows = rows;
    }

    public String getDuplicateStrategy() {
        return duplicateStrategy;
    }

    public void setDuplicateStrategy(String duplicateStrategy) {
        this.duplicateStrategy = duplicateStrategy;
    }
}
