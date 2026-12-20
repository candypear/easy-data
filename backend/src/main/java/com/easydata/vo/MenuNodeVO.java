package com.easydata.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 菜单树节点视图对象（严格对齐前端 MenuNode 接口）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class MenuNodeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 菜单ID */
    private Long id;

    /** 父菜单ID（顶级为 null） */
    private Long parentId;

    /** 节点类型：catalog / menu / link */
    private String type;

    /** 菜单标题 */
    private String title;

    /** 国际化键 */
    private String i18nKey;

    /** 图标名（lucide-vue-next） */
    private String icon;

    /** 路由路径 */
    private String path;

    /** 前端组件路径 */
    private String component;

    /** 排序号 */
    private Integer sort;

    /** 是否在侧边栏显示 */
    private Boolean visible;

    /** 是否缓存页面 */
    private Boolean keepAlive;

    /** 状态：0-停用 1-启用 */
    private Integer status;

    /** 嵌套按钮权限列表 */
    private List<MenuPermissionVO> permissions;

    /** 子菜单列表 */
    private List<MenuNodeVO> children;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public List<MenuPermissionVO> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<MenuPermissionVO> permissions) {
        this.permissions = permissions;
    }

    public List<MenuNodeVO> getChildren() {
        return children;
    }

    public void setChildren(List<MenuNodeVO> children) {
        this.children = children;
    }
}
