package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 用户 Refresh Token 会话实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sys_user_token")
public class SysUserToken extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    @TableField("user_id")
    private Long userId;

    /** Refresh Token 的 SHA-256 哈希（不存明文） */
    @TableField("token_hash")
    private String tokenHash;

    /** 过期时间 */
    @TableField("expire_time")
    private LocalDateTime expireTime;

    /** 是否已吊销：0-有效 1-已吊销 */
    @TableField("revoked")
    private Integer revoked;

    /** 吊销时间 */
    @TableField("revoked_at")
    private LocalDateTime revokedAt;

    /** 签发IP */
    @TableField("client_ip")
    private String clientIp;

    /** 客户端UA */
    @TableField("user_agent")
    private String userAgent;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public LocalDateTime getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(LocalDateTime expireTime) {
        this.expireTime = expireTime;
    }

    public Integer getRevoked() {
        return revoked;
    }

    public void setRevoked(Integer revoked) {
        this.revoked = revoked;
    }

    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(LocalDateTime revokedAt) {
        this.revokedAt = revokedAt;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    @Override
    public String toString() {
        return "SysUserToken{" +
                "id=" + getId() +
                ", userId=" + userId +
                ", expireTime=" + expireTime +
                ", revoked=" + revoked +
                ", revokedAt=" + revokedAt +
                ", clientIp='" + clientIp + '\'' +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
