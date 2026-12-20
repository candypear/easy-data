package com.easydata.dto;

import java.io.Serializable;

/**
 * 退出登录入参（可选携带刷新令牌）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class LogoutDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 刷新令牌（可选，不传时按当前 Access Token 绑定的会话ID吊销） */
    private String refreshToken;

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
