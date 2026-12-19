package com.easydata.common;

/**
 * 统一响应状态码枚举
 *
 * @author wzq
 * @date 2026-12-20
 */
public enum ResultCode {

    /** 成功 */
    SUCCESS(200, "操作成功"),

    /** 参数校验失败 */
    PARAM_ERROR(400, "参数校验失败"),

    /** 未登录或登录过期 */
    UNAUTHORIZED(401, "未登录或登录已过期"),

    /** 无访问权限 */
    FORBIDDEN(403, "无访问权限"),

    /** 资源不存在 */
    NOT_FOUND(404, "资源不存在"),

    /** 业务处理失败 */
    BUSINESS_ERROR(500, "业务处理失败"),

    /** 系统异常 */
    SYSTEM_ERROR(500, "系统异常，请稍后重试");

    /** 状态码 */
    private final Integer code;

    /** 提示信息 */
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
