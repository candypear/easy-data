package com.easydata.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 认证配置属性
 *
 * @author wzq
 * @date 2026-12-20
 */
@ConfigurationProperties(prefix = "easydata.jwt")
public class JwtProperties {

    /** HMAC-SHA256 签名密钥（至少 32 字节） */
    private String secret;

    /** Access Token 过期秒数 */
    private long accessTokenExpireSeconds = 7200L;

    /** Refresh Token 过期秒数 */
    private long refreshTokenExpireSeconds = 604800L;

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getAccessTokenExpireSeconds() {
        return accessTokenExpireSeconds;
    }

    public void setAccessTokenExpireSeconds(long accessTokenExpireSeconds) {
        this.accessTokenExpireSeconds = accessTokenExpireSeconds;
    }

    public long getRefreshTokenExpireSeconds() {
        return refreshTokenExpireSeconds;
    }

    public void setRefreshTokenExpireSeconds(long refreshTokenExpireSeconds) {
        this.refreshTokenExpireSeconds = refreshTokenExpireSeconds;
    }
}
