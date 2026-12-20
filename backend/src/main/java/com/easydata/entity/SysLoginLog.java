package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 登录审计日志实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sys_login_log")
public class SysLoginLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 用户ID（失败时可能为空） */
    @TableField("user_id")
    private Long userId;

    /** 尝试登录账号 */
    @TableField("username")
    private String username;

    /** 客户端IP */
    @TableField("client_ip")
    private String clientIp;

    /** 浏览器/设备UA */
    @TableField("user_agent")
    private String userAgent;

    /** 结果：0-失败 1-成功 */
    @TableField("status")
    private Integer status;

    /** 提示信息 */
    @TableField("message")
    private String message;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public String toString() {
        return "SysLoginLog{" +
                "id=" + getId() +
                ", userId=" + userId +
                ", username='" + username + '\'' +
                ", clientIp='" + clientIp + '\'' +
                ", status=" + status +
                ", message='" + message + '\'' +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
