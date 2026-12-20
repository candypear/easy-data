package com.easydata.vo;

/**
 * 系统品牌配置视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SystemBrandingVO {

    /** 系统全称 */
    private String appName;

    /** Logo 旁短标题 */
    private String logoText;

    /** 自定义 Logo 访问地址（未上传时为空字符串） */
    private String logoUrl;

    /** 登录页版权信息 */
    private String copyright;

    /** 是否已上传自定义 Logo */
    private Boolean hasCustomLogo;

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
    }

    public String getLogoText() {
        return logoText;
    }

    public void setLogoText(String logoText) {
        this.logoText = logoText;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public String getCopyright() {
        return copyright;
    }

    public void setCopyright(String copyright) {
        this.copyright = copyright;
    }

    public Boolean getHasCustomLogo() {
        return hasCustomLogo;
    }

    public void setHasCustomLogo(Boolean hasCustomLogo) {
        this.hasCustomLogo = hasCustomLogo;
    }
}
