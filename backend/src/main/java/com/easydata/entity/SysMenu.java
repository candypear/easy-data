package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 菜单与按钮权限实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sys_menu")
public class SysMenu extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 父菜单ID，顶级为0 */
    @TableField("parent_id")
    private Long parentId;

    /** 类型：DIR-目录 MENU-菜单 LINK-外链 BUTTON-按钮 */
    @TableField("menu_type")
    private String menuType;

    /** 菜单/按钮名称 */
    @TableField("title")
    private String title;

    /** 国际化词条键 */
    @TableField("i18n_key")
    private String i18nKey;

    /** 路由路径 */
    @TableField("path")
    private String path;

    /** 前端组件路径 */
    @TableField("component")
    private String component;

    /** lucide-vue-next 图标名 */
    @TableField("icon")
    private String icon;

    /** 权限码 */
    @TableField("permission")
    private String permission;

    /** 排序号 */
    @TableField("sort_no")
    private Integer sortNo;

    /** 是否显示：0-隐藏 1-显示 */
    @TableField("visible")
    private Integer visible;

    /** 是否缓存：0-否 1-是 */
    @TableField("keep_alive")
    private Integer keepAlive;

    /** 状态：0-停用 1-启用 */
    @TableField("status")
    private Integer status;

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getMenuType() {
        return menuType;
    }

    public void setMenuType(String menuType) {
        this.menuType = menuType;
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

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getPermission() {
        return permission;
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public Integer getVisible() {
        return visible;
    }

    public void setVisible(Integer visible) {
        this.visible = visible;
    }

    public Integer getKeepAlive() {
        return keepAlive;
    }

    public void setKeepAlive(Integer keepAlive) {
        this.keepAlive = keepAlive;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "SysMenu{" +
                "id=" + getId() +
                ", parentId=" + parentId +
                ", menuType='" + menuType + '\'' +
                ", title='" + title + '\'' +
                ", path='" + path + '\'' +
                ", permission='" + permission + '\'' +
                ", sortNo=" + sortNo +
                ", status=" + status +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
