# Service 编写规范

本文件是后台业务层（Service）的强制约束，基于 MyBatis-Plus 框架，与 `entity-spec.md`、`mapper-spec.md`、`result-spec.md` 配套使用。生成或修改任何 Service 接口及实现类时，必须严格遵循以下规则，并以第 2、3 节的代码模板为唯一参照样式。

## 1. 核心规则

1. **接口与实现分离**：接口放在 `service` 包，命名 `XxxService`；实现类放在 `service.impl` 包，命名 `XxxServiceImpl`，标注 `@Service`。
2. **必须使用 MyBatis-Plus 服务体系**：接口继承 `IService<T>`（`T` 为对应实体）；实现类继承 `ServiceImpl<XxxMapper, T>` 并实现对应接口。
3. **基础 CRUD 禁止重复实现**：单表增删改查（`save`、`saveBatch`、`removeById`、`updateById`、`getById`、`list`、`page` 等）由 `IService` 直接提供，禁止在接口中重新声明或在实现类中重写。
4. **单表条件查询用 Wrapper**：单表的条件查询、条件更新在实现类中使用 `LambdaQueryWrapper` / `LambdaUpdateWrapper`（或 `lambdaQuery()` / `lambdaUpdate()` 链式写法）完成，禁止为此新增 Mapper 方法，禁止拼接 SQL 字符串。
5. **复杂查询委托 Mapper**：多表关联、聚合统计等复杂查询调用 Mapper 的自定义方法（XML 实现），Service 中禁止出现任何 SQL。
6. **事务控制**：写操作方法（尤其是涉及多步写操作或多表写入时）应标注 `@Transactional(rollbackFor = Exception.class)`；纯查询方法不加事务；禁止使用默认的 `@Transactional`（不回滚受检异常）。
7. **依赖注入**：本实体 Mapper 通过 `ServiceImpl` 提供的 `baseMapper` 访问；依赖其他 Service 或 Mapper 时使用构造器注入，禁止字段级 `@Autowired`。
8. **禁止 Lombok**：与 entity-spec 一致，不使用任何 Lombok 注解。
9. **异常处理**：业务校验失败抛出项目统一业务异常（`BusinessException`，见 `result-spec.md`），禁止吞异常、禁止 `e.printStackTrace()`、禁止用返回 `null` 表示业务错误。
10. **分层边界**：Service 只调用 Mapper 和其他 Service，禁止调用 Controller；实体不直接暴露给 Controller 作为出参，供 Controller 调用的方法必须返回 VO 或基本类型，接收入参使用 DTO 或基本类型（仅限 Service 内部互调的方法允许返回实体，如 `getByUsername`）。
11. **方法命名**：单条查询用 `getXxx`，列表查询用 `listXxx`，分页查询用 `pageXxx`，新增用 `saveXxx`，修改用 `updateXxx`，删除用 `removeXxx`，名称需体现业务含义。
12. **注释**：接口与实现类必须有类级 Javadoc（用途、`@author`、`@date`）；每个自定义方法必须在接口中写 Javadoc 说明用途、参数与返回值，实现类对应方法标注 `@Override`。

## 2. Service 接口模板

接口只声明 `IService` 无法覆盖的业务方法，基础 CRUD 一律不写。按以下模板的结构组织代码：类注释 → 继承 `IService<T>` → 自定义方法（含完整 Javadoc）：

```java
package com.example.demo.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.User;
import com.example.demo.vo.UserVO;

import java.util.List;

/**
 * 用户服务接口
 *
 * @author xxx
 * @date 2026-11-08
 */
public interface UserService extends IService<User> {

    /**
     * 按用户名模糊查询用户及其角色（多表关联）
     *
     * @param username 用户名，可为空
     * @return 用户及角色信息列表
     */
    List<UserVO> listUserWithRole(String username);

    /**
     * 分页查询用户及其角色（多表关联 + 分页）
     *
     * @param page     分页参数
     * @param username 用户名，可为空
     * @return 用户及角色信息分页结果
     */
    IPage<UserVO> pageUserWithRole(Page<UserVO> page, String username);

    /**
     * 按用户名精确查询用户（单表条件查询）
     *
     * @param username 用户名
     * @return 用户实体，不存在时返回 null
     */
    User getByUsername(String username);

    /**
     * 修改用户邮箱
     *
     * @param id    用户主键
     * @param email 新邮箱
     */
    void updateEmail(Long id, String email);
}
```

## 3. Service 实现类模板

按以下模板的结构组织代码：类注释 → `@Service` → 继承 `ServiceImpl<XxxMapper, T>` 并实现接口 → 方法实现。复杂查询直接委托 `baseMapper`，单表条件查询使用 Wrapper，写操作按需加事务。仅替换类名、方法名与业务逻辑，其余写法保持一致：

```java
package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.entity.User;
import com.example.demo.exception.BusinessException;
import com.example.demo.mapper.UserMapper;
import com.example.demo.service.UserService;
import com.example.demo.vo.UserVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户服务实现类
 *
 * @author xxx
 * @date 2026-11-08
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public List<UserVO> listUserWithRole(String username) {
        return baseMapper.selectUserWithRole(username);
    }

    @Override
    public IPage<UserVO> pageUserWithRole(Page<UserVO> page, String username) {
        return baseMapper.selectUserWithRolePage(page, username);
    }

    @Override
    public User getByUsername(String username) {
        return getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateEmail(Long id, String email) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setEmail(email);
        updateById(user);
    }
}
```

### 实现类补充说明

- `baseMapper` 由 `ServiceImpl` 自动注入，类型即泛型指定的 Mapper，无需再声明注入。
- 依赖其他 Service 时使用构造器注入，示例：

```java
private final RoleService roleService;

public UserServiceImpl(RoleService roleService) {
    this.roleService = roleService;
}
```

- 业务校验（判空、唯一性、状态检查等）放在写操作执行之前，校验失败立即抛出业务异常。
- 批量写入优先使用 `saveBatch` / `updateBatchById`；超出 IService 能力的大批量 SQL 走 Mapper XML。
- `BusinessException` 为项目统一业务异常类，具体定义及全局异常处理见 `result-spec.md`。