package com.easydata.dto;

import jakarta.validation.groups.Default;

/**
 * Bean Validation 分组标识（区分新增必填与编辑部分更新）
 *
 * @author wzq
 * @date 2026-12-20
 */
public final class ValidationGroups {

    private ValidationGroups() {
    }

    /** 新增校验分组 */
    public interface Create extends Default {
    }

    /** 编辑校验分组 */
    public interface Update extends Default {
    }
}
