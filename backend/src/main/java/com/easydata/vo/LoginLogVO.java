package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 登录日志视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class LoginLogVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日志ID */
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 尝试登录账号 */
    private String username;

    /** 登录时间 */
    private LocalDateTime time;

    /** 客户端IP */
    private String ip;

    /** 位置说明 */
    private String location;

    /** 浏览器/设备UA */
    private String browser;

    /** 结果文案（成功/失败） */
    private String status;

    /** 结果状态码（0-失败 1-成功） */
    private Integer statusCode;

    /** 提示信息 */
    private String message;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public LocalDateTime getTime() {
        return time;
    }

    public void setTime(LocalDateTime time) {
        this.time = time;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getBrowser() {
        return browser;
    }

    public void setBrowser(String browser) {
        this.browser = browser;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
