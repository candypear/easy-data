package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.List;

/**
 * 新增/编辑菜单与内嵌按钮权限入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class MenuSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 父菜单ID（顶级为 null 或 0） */
    private Long parentId;

    /** 类型：catalog / menu / link / button */
    private String type;

    /** 菜单名称 */
    @NotBlank(groups = ValidationGroups.Create.class, message = "菜单名称不能为空")
    @Size(max = 64, message = "菜单名称长度不能超过 64")
    private String title;

    /** 国际化词条键 */
    private String i18nKey;

    /** 图标名 */
    private String icon;

    /** 路由路径 */
    private String path;

    /** 前端组件路径 */
    private String component;

    /** 权限码（独立按钮类型时使用） */
    private String permission;

    /** 排序号 */
    private Integer sort;

    /** 是否显示 */
    private Boolean visible;

    /** 是否缓存 */
    private Boolean keepAlive;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 嵌套按钮权限列表 */
    private List<ButtonPermItem> permissions;

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getI18nKey() {
        return i18nKey;
    }

    public void setI18nKey(String i18nKey) {
        this.i18nKey = i18nKey;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getComponent() {
        return component;
    }

    public void setComponent(String component) {
        this.component = component;
    }

    public String getPermission() {
        return permission;
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public Boolean getVisible() {
        return visible;
    }

    public void setVisible(Boolean visible) {
        this.visible = visible;
    }

    public Boolean getKeepAlive() {
        return keepAlive;
    }

    public void setKeepAlive(Boolean keepAlive) {
        this.keepAlive = keepAlive;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public List<ButtonPermItem> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<ButtonPermItem> permissions) {
        this.permissions = permissions;
    }

    /**
     * 菜单内嵌按钮权限子项
     */
    public static class ButtonPermItem implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 按钮ID（新建时为空或非数字临时ID） */
        private String id;

        /** 按钮名称 */
        private String name;

        /** 权限码 */
        private String code;

        /** 状态：0-停用 1-启用 */
        private Integer status;

        public String getId() {
            return id;
        }

        public void setId(String id) {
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
}
