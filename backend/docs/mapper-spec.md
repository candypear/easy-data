# Mapper 编写规范

本文件是后台数据访问层（Mapper 接口）的强制约束，基于 MyBatis-Plus 框架，与 `entity-spec.md`、`mybatis-plus_mapper-xml-spec.md` 配套使用。生成或修改任何 Mapper 接口时，必须严格遵循以下规则，并以第 2 节的代码模板为唯一参照样式；对应的 `Mapper.xml` 编写规则与标准模板以 `mybatis-plus_mapper-xml-spec.md` 为准。

## 1. 核心规则

1. **必须继承 `BaseMapper<T>`**：每个 Mapper 接口对应一个实体，泛型 `T` 为该实体类；接口上标注 `@Mapper`。
2. **基础 CRUD 禁止重复实现**：单表增删改查（`insert`、`deleteById`、`updateById`、`selectById`、`selectList`、`selectPage` 等）由 `BaseMapper` 直接提供，禁止在接口中重新声明或在 XML 中重写。
3. **单表简单条件查询不写 SQL**：单表的条件查询、条件更新优先在 Service 层使用 `LambdaQueryWrapper` / `LambdaUpdateWrapper` 完成，不为此新增 Mapper 方法。
4. **复杂 SQL 必须用 XML 实现**：多表关联、聚合统计、复杂动态 SQL、复杂批量操作等超出 Wrapper 能力范围的场景，必须在 XML 中编写 SQL（具体边界、排版与模板见 `mybatis-plus_mapper-xml-spec.md`）；禁止使用 `@Select`、`@Insert`、`@Update`、`@Delete` 注解写 SQL。
5. **XML 位置与命名**：XML 统一放在 `resources/mapper/` 目录下，文件名与 Mapper 接口同名（如 `UserMapper.java` 对应 `UserMapper.xml`），一个接口只对应一个 XML。
6. **namespace 与 id**：XML 的 `namespace` 必须是 Mapper 接口的全限定名；每条语句的 `id` 必须与接口方法名一一对应。
7. **参数绑定**：多参数方法必须为每个参数标注 `@Param("参数名")`；SQL 中一律使用 `#{}` 预编译占位符，严禁使用 `${}` 拼接外部入参（详见 `mybatis-plus_mapper-xml-spec.md`）。
8. **逻辑删除与乐观锁**：手写 XML SQL 不经过 MyBatis-Plus 的逻辑删除与乐观锁插件，查询必须显式带上 `deleted = 0` 条件；手写更新语句如需乐观锁，必须自行携带 `version` 条件并自增版本号（详见 `mybatis-plus_mapper-xml-spec.md`）。
9. **结果映射**：遵循 `mybatis-plus_mapper-xml-spec.md` 规范——连表、嵌套对象或字段无法自动驼峰映射时定义 `resultMap`；单表或通过 `AS` 别名可自动映射的简单聚合/统计查询可使用 `resultType`。
10. **分页**：分页查询使用 MyBatis-Plus 的 `Page<T>`（`IPage<T>` 实现类）作为方法第一个参数，返回 `IPage<T>`，XML 中禁止手写 `LIMIT` 分页。
11. **方法命名**：查询用 `selectXxx`，统计用 `countXxx`，新增用 `insertXxx` / `batchInsertXxx`，修改用 `updateXxx` / `batchUpdateXxx`，删除用 `deleteXxx`，名称需体现业务含义。
12. **注释**：接口必须有类级 Javadoc（用途、`@author`、`@date`）；每个自定义方法必须有 Javadoc 说明用途及实现方式（XML）；XML 中每条语句上方用注释说明业务用途。

## 2. Mapper 接口模板

接口只声明 `BaseMapper` 无法覆盖的复杂查询方法，基础 CRUD 一律不写。按以下模板的结构组织代码：类注释 → `@Mapper` → 继承 `BaseMapper<T>` → 自定义方法（含 Javadoc 与 `@Param`）：

```java
package com.example.demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.entity.User;
import com.example.demo.vo.UserVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户 Mapper
 *
 * @author xxx
 * @date 2026-11-08
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 按用户名模糊查询用户及其角色（多表关联，XML 实现）
     *
     * @param username 用户名，可为空
     * @return 用户及角色信息列表
     */
    List<UserVO> selectUserWithRole(@Param("username") String username);

    /**
     * 分页查询用户及其角色（多表关联 + 分页，XML 实现）
     *
     * @param page     分页参数
     * @param username 用户名，可为空
     * @return 用户及角色信息分页结果
     */
    IPage<UserVO> selectUserWithRolePage(Page<UserVO> page, @Param("username") String username);
}
```

## 3. XML 规范与模板

`Mapper.xml` 的使用边界、排版格式、结果映射及标准代码模板统一以 `mybatis-plus_mapper-xml-spec.md` 为准，本文件不再重复定义。

## 4. 配置要求

`application.yml` 中必须配置 XML 扫描路径，与第 1 节第 5 条的存放位置保持一致：

```yaml
mybatis-plus:
  mapper-locations: classpath*:mapper/**/*.xml
```