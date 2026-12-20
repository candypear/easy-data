package com.easydata.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 个人资料更新入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class UpdateProfileDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 真实姓名 */
    @Size(max = 64, message = "姓名长度不能超过 64 个字符")
    private String name;

    /** 手机号 */
    @Size(max = 32, message = "手机号长度不能超过 32 个字符")
    private String phone;

    /** 电子邮箱 */
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱长度不能超过 128 个字符")
    private String email;

    /** 头像URL */
    @Size(max = 512, message = "头像地址长度不能超过 512 个字符")
    private String avatar;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }
}
