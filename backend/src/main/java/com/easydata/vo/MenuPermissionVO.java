package com.easydata.vo;

import java.io.Serializable;

/**
 * 菜单内嵌按钮权限项视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class MenuPermissionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 按钮权限ID */
    private Long id;

    /** 按钮名称 */
    private String name;

    /** 权限码 */
    private String code;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
