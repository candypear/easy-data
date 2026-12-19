# Entity 编写规范

本文件是后台实体（Entity）类的强制约束。生成或修改任何实体类时，必须严格遵循以下规则，并以第 2、3 节的代码模板为唯一参照样式。

## 1. 核心规则

1. **禁止使用 Lombok**：不得引入 `@Data`、`@Getter`、`@Setter` 等任何 Lombok 注解或依赖；所有 getter / setter 必须手写。
2. **必须重写 `toString()`**：使用字符串拼接方式输出字段值，样式参照第 3 节模板；敏感字段（如密码）不得出现在 `toString()` 输出中。
3. **必须继承 `BaseEntity`**：公共字段（主键、创建/更新时间、逻辑删除、乐观锁）统一由父类提供，业务实体中禁止重复定义。
4. **主键策略**：使用数据库自增主键（`IdType.AUTO`），禁止雪花算法及其他分布式 ID 方案。
5. **字段映射**：每个业务字段必须显式标注 `@TableField("数据库列名")`，列名使用下划线命名，属性名使用驼峰命名。
6. **字段注释**：每个属性上方必须有单行 Javadoc 注释（`/** 字段含义 */`），说明字段的业务含义；枚举型取值需在注释中列明（如 `0-未删除 1-已删除`）。
7. **类注释**：每个实体类必须包含类级 Javadoc，注明类用途、`@author` 和 `@date`。
8. **序列化**：实体必须可序列化（继承已实现 `Serializable` 的 `BaseEntity`），并显式声明 `private static final long serialVersionUID = 1L;`。
9. **表名映射**：业务实体必须使用 `@TableName("表名")` 显式指定数据库表名。

## 2. BaseEntity（公共父类模板）

所有业务实体必须继承此父类。该模板为固定写法，除类注释中的 `@author`、`@date` 外不得改动：

```java
package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.Version;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体公共父类
 *
 * @author xxx
 * @date 2026-11-08
 */
public abstract class BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键，数据库自增，禁止雪花算法 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 创建时间，插入时自动填充 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间，插入和更新时自动填充 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除：0-未删除 1-已删除 */
    @TableLogic
    @TableField("deleted")
    private Integer deleted;

    /** 乐观锁版本号 */
    @Version
    @TableField("version")
    private Integer version;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}

```

## 3. 业务实体模板

编写新业务实体时，按以下模板的结构与顺序组织代码：类注释 → `@TableName` → `serialVersionUID` → 业务字段（含注释与 `@TableField`）→ 手写 getter / setter → `toString()`。仅替换类名、表名、业务字段及其注释，其余写法保持一致：

```java
package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 用户实体
 *
 * @author xxx
 * @date 2026-11-08
 */
@TableName("sys_user")
public class User extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 用户名 */
    @TableField("username")
    private String username;

    /** 密码（加密存储） */
    @TableField("password")
    private String password;

    /** 年龄 */
    @TableField("age")
    private Integer age;

    /** 邮箱 */
    @TableField("email")
    private String email;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + getId() +
                ", username='" + username + '\'' +
                ", age=" + age +
                ", email='" + email + '\'' +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
```

### toString() 补充说明

- 格式为 `"类名{" + 字段拼接 + '}'`，字段间以 `, ` 分隔，与模板完全一致。
- 父类字段（`id`、`createTime`、`updateTime`）通过 getter 获取；本类字段直接引用。
- 敏感字段（如 `password`）禁止输出；逻辑删除、版本号等父类技术字段默认不输出。
- 字符串类型字段值用单引号包裹（`'\''`），数值与时间类型直接拼接。