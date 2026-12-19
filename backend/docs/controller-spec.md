# Controller 编写规范

本文件是后台接口层（Controller）的强制约束，基于 Spring Boot + MyBatis-Plus 技术栈，与 `entity-spec.md`、`mapper-spec.md`、`service-spec.md`、`result-spec.md` 配套使用。生成或修改任何 Controller 时，必须严格遵循以下规则，并以第 2、3 节的代码模板为唯一参照样式。

## 1. 核心规则

1. **位置与注解**：Controller 放在 `controller` 包，命名 `XxxController`；类上标注 `@RestController` 和 `@RequestMapping("/api/资源名")`，标准 CRUD 资源名使用小写英文复数名词（如 `/api/users`；非 CRUD 功能路径例外见 `补充说明`）。
2. **职责单一**：Controller 只做四件事——接收参数、参数校验、调用 Service、封装返回；禁止编写业务逻辑，禁止直接调用 Mapper，禁止在 Controller 中操作 Wrapper 或 SQL。
3. **依赖注入**：通过构造器注入 Service，禁止字段级 `@Autowired`；禁止使用 Lombok。
4. **RESTful 风格**：查询用 `GET`，新增用 `POST`，修改用 `PUT`，删除用 `DELETE`；路径表达资源，动作尽量由 HTTP 方法体现；方法名与业务含义对应（`getXxx`、`listXxx`、`pageXxx`、`saveXxx`、`updateXxx`、`removeXxx`）。
5. **统一返回结构**：除流式导出与 SSE 推送外（见 `补充说明`），所有接口返回项目统一响应体 `Result<T>`，成功使用 `Result.success(data)`；禁止直接返回裸对象、裸字符串或 `Map`。
6. **入参规范**：路径参数用 `@PathVariable`，查询参数用 `@RequestParam`（需写明 `required` 与默认值语义；分页参数 `Page<T>` 除外，见第 10 条），请求体用 `@RequestBody` 接收 DTO 并标注 `@Validated` 触发校验；禁止用 `Map` 或实体类直接接收入参。
7. **出参规范**：对外返回 VO 或基本类型，禁止直接返回实体类（与 service-spec 的分层边界一致）；实体到 VO 的转换在 Service 层完成。
8. **参数校验**：校验注解（`@NotNull`、`@NotBlank`、`@Size`、`@Email` 等）统一声明在 DTO 字段上，禁止在 Controller 方法体内手写 if 判空校验（业务校验除外，业务校验属于 Service 职责）。
9. **异常处理**：异常统一由全局异常处理器（`@RestControllerAdvice`）捕获并转换为 `Result` 失败响应；Controller 中禁止 try-catch 吞异常或自行拼装错误返回。
10. **分页**：分页接口使用 MyBatis-Plus 的 `Page<T>` 接收分页参数（`current`、`size`），透传给 Service，返回 `Result<IPage<VO>>`（`Page<T>` 为第 6 条入参规则的显式例外；序列化出参核心字段为 `records`、`total`、`current`、`size`，其余元数据字段如 `pages`、`orders` 由前端忽略）。
11. **注释**：类必须有类级 Javadoc（用途、`@author`、`@date`）；每个接口方法必须有 Javadoc 说明接口用途、参数与返回值。
12. **禁止事项**：禁止在 Controller 中开启事务（`@Transactional` 属于 Service 层）；禁止注入 HttpServletRequest/Response 处理业务（文件上传、Excel 二进制流导出等框架必需场景除外）。

## 2. Controller 模板

按以下模板的结构组织代码：类注释 → `@RestController` + `@RequestMapping` → 构造器注入 → 接口方法（Javadoc + 映射注解 + 参数注解 + 调用 Service + `Result` 封装）。仅替换类名、路径、方法与业务参数，其余写法保持一致：

```java
package com.example.demo.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.common.Result;
import com.example.demo.dto.UserEmailDTO;
import com.example.demo.service.UserService;
import com.example.demo.vo.UserVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户管理接口
 *
 * @author xxx
 * @date 2026-11-08
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 按用户名模糊查询用户及其角色
     *
     * @param username 用户名，可为空
     * @return 用户及角色信息列表
     */
    @GetMapping("/with-role")
    public Result<List<UserVO>> listUserWithRole(
            @RequestParam(value = "username", required = false) String username) {
        return Result.success(userService.listUserWithRole(username));
    }

    /**
     * 分页查询用户及其角色
     *
     * @param page     分页参数（current、size）
     * @param username 用户名，可为空
     * @return 用户及角色信息分页结果
     */
    @GetMapping("/with-role/page")
    public Result<IPage<UserVO>> pageUserWithRole(
            Page<UserVO> page,
            @RequestParam(value = "username", required = false) String username) {
        return Result.success(userService.pageUserWithRole(page, username));
    }

    /**
     * 修改用户邮箱
     *
     * @param id  用户主键
     * @param dto 新邮箱入参
     * @return 操作结果
     */
    @PutMapping("/{id}/email")
    public Result<Void> updateEmail(@PathVariable Long id,
                                    @RequestBody @Validated UserEmailDTO dto) {
        userService.updateEmail(id, dto.getEmail());
        return Result.success();
    }
}
```

## 3. 入参 DTO 模板

请求体入参必须使用 DTO，放在 `dto` 包，命名 `XxxDTO`。校验注解声明在字段上，getter / setter 手写（与 entity-spec 一致，禁止 Lombok）。按以下模板组织：类注释 → 字段（校验注解 + 注释）→ 手写 getter / setter：

```java
package com.example.demo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.io.Serializable;

/**
 * 修改用户邮箱入参
 *
 * @author xxx
 * @date 2026-11-08
 */
public class UserEmailDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新邮箱 */
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
```

### 补充说明

- `Result<T>`、状态码枚举 `ResultCode`、业务异常 `BusinessException` 及全局异常处理器 `GlobalExceptionHandler` 的具体定义见 `result-spec.md`。
- 校验失败（`MethodArgumentNotValidException` 等）与业务异常（`BusinessException`）统一由全局异常处理器转换为 `Result` 失败响应，Controller 不做任何捕获。
- 模板默认基于 Spring Boot 3.x（`jakarta.validation.constraints`）；若项目实际使用 Spring Boot 2.x，请改为 `javax.validation.constraints`。
- 新增、删除接口参照模板写法：新增用 `@PostMapping` + `@RequestBody @Validated XxxDTO`，删除用 `@DeleteMapping("/{id}")` + `@PathVariable`，均调用 Service 对应方法后返回 `Result`。
- **非 CRUD 路径单复数例外**：标准 CRUD 资源接口必须遵循小写英文复数名词（如 `/api/users`、`/api/roles`）；认证及非 CRUD 功能端点（如 `/api/auth`、`/api/dashboard/stats`、`/api/screen/monitor`）不强制使用复数形式。
- **流式响应例外（Excel 导出流与 `SseEmitter`）**：Excel 二进制流导出（如 `POST /api/users/export`，可借助 `HttpServletResponse` 或 `ResponseEntity<byte[]>` 输出流）与实时 SSE 推送接口（如 `GET /api/messages/sse`，返回 `SseEmitter`）在成功时直接返回对应流媒体响应，不包装为 `Result<T>`；流建立前的鉴权或业务校验失败仍按 `result-spec.md` 返回 **HTTP `200` + `Result` JSON**（SSE 流建立后的错误可推送 `event: error`）。