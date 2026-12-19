# Result 统一响应体规范

本文件是后台统一响应体（`Result<T>`）及配套异常处理的强制约束，与 `entity-spec.md`、`mapper-spec.md`、`service-spec.md`、`controller-spec.md` 配套使用。生成或修改响应体、业务异常、全局异常处理器时，必须严格遵循以下规则，并以第 2～5 节的代码模板为唯一参照样式。

## 1. 核心规则

1. **位置与命名**：响应体放在 `common` 包，类名固定为 `Result<T>`；状态码枚举放在 `common` 包，类名固定为 `ResultCode`；业务异常放在 `exception` 包，类名固定为 `BusinessException`；全局异常处理器放在 `exception` 包，类名固定为 `GlobalExceptionHandler`。
2. **字段固定**：`Result` 只允许三个字段——`code`（状态码，Integer）、`message`（提示信息，String）、`data`（业务数据，泛型 T），禁止增删字段；禁止使用 Lombok，getter / setter 手写；实现 `Serializable` 并声明 `serialVersionUID = 1L`。
3. **创建方式**：构造器私有化，只允许通过静态工厂方法创建实例：`success()`、`success(data)`、`fail(message)`、`fail(code, message)`、`fail(ResultCode)`；禁止在业务代码中 new Result 后逐字段 set。
4. **状态码约定**：`200` 成功；`400` 参数校验失败；`401` 未登录或登录过期；`403` 无权限；`404` 资源不存在；`500` 业务处理失败或系统异常。状态码必须取自 `ResultCode` 枚举，禁止在业务代码中书写魔法数字。
5. **HTTP 状态**：接口 HTTP 状态码统一返回 200，业务成败由 `Result.code` 表达，前端以 `code == 200` 判断成功；禁止用 HTTP 状态码传递业务错误。
6. **data 约定**：成功时 `data` 为 VO、分页对象或基本类型，无返回数据时为 `null`；失败时 `data` 固定为 `null`，禁止携带异常堆栈或内部对象。
7. **message 约定**：提示语简洁明确、可直接展示给用户；禁止暴露堆栈信息、SQL 语句、服务器路径、类名等内部细节；系统异常对外只返回固定提示语，详情只写入日志。
8. **异常分工**：业务校验失败在 Service 层抛出 `BusinessException`；参数校验失败由框架抛出校验异常；所有异常统一由 `GlobalExceptionHandler` 捕获并转换为 `Result` 失败响应，Controller 与 Service 中禁止 try-catch 后自行拼装错误返回。
9. **日志约定**：全局处理器捕获未知异常（`Exception`）时必须用 `log.error("系统异常", e)` 记录完整堆栈；业务异常与参数校验异常属预期行为，不打印 error 堆栈。
10. **注释**：所有类必须有类级 Javadoc（用途、`@author`、`@date`）；枚举值、异常构造器、处理器方法必须有注释说明用途。

## 2. Result 模板

固定写法，除类注释中的 `@author`、`@date` 外不得改动：

```java
package com.example.demo.common;

import java.io.Serializable;

/**
 * 统一响应体
 *
 * @author xxx
 * @date 2026-11-08
 */
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态码：200-成功，其余为失败，取值见 ResultCode */
    private Integer code;

    /** 提示信息，可直接展示给用户 */
    private String message;

    /** 业务数据，失败时为 null */
    private T data;

    private Result() {
    }

    private Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 成功，无返回数据
     */
    public static <T> Result<T> success() {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), null);
    }

    /**
     * 成功，携带返回数据
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), data);
    }

    /**
     * 失败，默认业务错误码，自定义提示语
     */
    public static <T> Result<T> fail(String message) {
        return new Result<>(ResultCode.BUSINESS_ERROR.getCode(), message, null);
    }

    /**
     * 失败，自定义错误码与提示语
     */
    public static <T> Result<T> fail(Integer code, String message) {
        return new Result<>(code, message, null);
    }

    /**
     * 失败，使用预定义状态码
     */
    public static <T> Result<T> fail(ResultCode resultCode) {
        return new Result<>(resultCode.getCode(), resultCode.getMessage(), null);
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
```

## 3. ResultCode 模板

状态码唯一来源。新增状态码必须在此枚举中定义并注释含义，禁止散落在业务代码中：

```java
package com.example.demo.common;

/**
 * 统一响应状态码枚举
 *
 * @author xxx
 * @date 2026-11-08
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
```

## 4. BusinessException 模板

Service 层业务校验失败的统一异常，携带错误码与提示语，由全局异常处理器转换为 `Result`：

```java
package com.example.demo.exception;

import com.example.demo.common.ResultCode;

/**
 * 统一业务异常
 *
 * @author xxx
 * @date 2026-11-08
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 错误码 */
    private final Integer code;

    /**
     * 默认业务错误码（500），自定义提示语
     */
    public BusinessException(String message) {
        super(message);
        this.code = ResultCode.BUSINESS_ERROR.getCode();
    }

    /**
     * 自定义错误码与提示语
     */
    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 使用预定义状态码
     */
    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public Integer getCode() {
        return code;
    }
}
```

## 5. 全局异常处理器模板

所有异常的唯一出口，按异常类型转换为对应的 `Result` 失败响应。按以下模板组织，新增异常类型时追加对应的 `@ExceptionHandler` 方法：

```java
package com.example.demo.exception;

import com.example.demo.common.Result;
import com.example.demo.common.ResultCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 *
 * @author xxx
 * @date 2026-11-08
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 业务异常：转换为业务错误码与提示语
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }

    /**
     * 参数校验异常：取第一条校验失败提示
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElse(ResultCode.PARAM_ERROR.getMessage());
        return Result.fail(ResultCode.PARAM_ERROR.getCode(), message);
    }

    /**
     * 未知异常：记录完整堆栈，对外返回固定提示语
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.fail(ResultCode.SYSTEM_ERROR);
    }
}
```

### 补充说明

- 返回 JSON 结构固定为 `{"code": 200, "message": "操作成功", "data": ...}`，字段顺序与命名不得变更，前端按此结构解析。
- **`Trace ID` 传递约定**：如需支持异常页 `Trace ID` 展示与排查复制，统一通过 HTTP 响应头 `X-Trace-Id` 传递，**禁止**在 `Result` JSON 中新增第 4 个字段。
- 业务异常与系统异常共用 `500` 码，靠 `message` 区分；如需细分业务错误码，在 `ResultCode` 中新增枚举值并通过 `BusinessException(resultCode)` 或 `BusinessException(code, message)` 抛出。
- 若项目引入 Spring Security / Sa-Token 等认证框架，除在全局异常处理器中追加对应异常处理分别返回 `UNAUTHORIZED` / `FORBIDDEN` 外，**Filter 层的 `AuthenticationEntryPoint` / `AccessDeniedHandler` 也必须显式输出 HTTP `200` + `Result` JSON**（避免框架默认返回 HTTP `401`/`403` 违背第 1.5 条）。
- 表单绑定校验（`BindException`）与请求体校验（`MethodArgumentNotValidException`）提示语处理逻辑一致，按需追加处理器方法。