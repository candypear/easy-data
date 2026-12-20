package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;

import java.io.Serializable;

/**
 * 刷新双 Token 入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class RefreshTokenDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 刷新令牌 */
    @NotBlank(message = "刷新令牌不能为空")
    private String refreshToken;

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
