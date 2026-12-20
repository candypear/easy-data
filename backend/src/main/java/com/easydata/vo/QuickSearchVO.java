package com.easydata.vo;

import java.io.Serializable;
import java.util.Map;

/**
 * Ctrl+K 快捷检索结果视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class QuickSearchVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 业务主键 */
    private Long id;

    /** 展示主标题 */
    private String title;

    /** 展示副标题 */
    private String subtitle;

    /** 头像或缩写 */
    private String avatar;

    /** 跳转前端路由路径 */
    private String path;

    /** 跳转路由查询参数 */
    private Map<String, String> query;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Map<String, String> getQuery() {
        return query;
    }

    public void setQuery(Map<String, String> query) {
        this.query = query;
    }
}
