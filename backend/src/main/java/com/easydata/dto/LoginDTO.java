package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;

import java.io.Serializable;

/**
 * 账号密码登录入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class LoginDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录账号/工号 */
    @NotBlank(message = "账号不能为空")
    private String username;

    /** 登录密码 */
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 是否记住登录（可选） */
    private Boolean remember;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Boolean getRemember() {
        return remember;
    }

    public void setRemember(Boolean remember) {
        this.remember = remember;
    }
}
