package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 更新系统品牌配置请求参数
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SystemBrandingUpdateDTO {

    /** 系统全称 */
    @NotBlank(message = "系统名称不能为空")
    @Size(max = 64, message = "系统名称长度不能超过64个字符")
    private String appName;

    /** Logo 旁短标题（留空时自动取系统名称） */
    @Size(max = 32, message = "Logo短标题长度不能超过32个字符")
    private String logoText;

    /** 登录页版权信息 */
    @Size(max = 128, message = "版权信息长度不能超过128个字符")
    private String copyright;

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

    public String getCopyright() {
        return copyright;
    }

    public void setCopyright(String copyright) {
        this.copyright = copyright;
    }
}
