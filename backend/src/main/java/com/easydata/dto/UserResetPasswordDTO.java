package com.easydata.dto;

import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 管理员重置用户密码入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class UserResetPasswordDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新密码（留空则重置为默认密码） */
    @Size(min = 8, max = 64, message = "密码长度需在 8 到 64 个字符之间")
    private String password;

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
