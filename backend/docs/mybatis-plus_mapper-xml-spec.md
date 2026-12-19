# MyBatis-Plus `Mapper.xml` 开发规范

本文档定义了在 MyBatis-Plus 项目中编写 `Mapper.xml` 文件的标准规范，与 `mapper-spec.md` 配套使用，作为 `Mapper.xml` 编写规则与模板的唯一权威参照，旨在充分发挥框架内置 CRUD 的优势，保持 XML 文件的精简、可读与易维护。

---

## 1. 核心原则：XML 使用边界

### 1.1 严禁写入 XML 的场景

MyBatis-Plus（`BaseMapper` / `IService` / `LambdaQueryWrapper`）已原生封装的单表操作，**一律禁止**在 XML 中重复编写：

* 单表基础增、删、改、查（如 `insert`、`deleteById`、`updateById`、`selectById`、`selectList`）。
* 简单的单表条件查询、排序与分页（应使用 `LambdaQueryWrapper` 或 `LambdaUpdateWrapper` 在 Service 层实现）。
* 简单的单表 `COUNT` 或存在性判断（应使用 `selectCount` / `exists`）。

### 1.2 允许且推荐写入 XML 的场景

仅当业务逻辑复杂、框架未封装或使用 Wrapper 拼接会导致代码晦涩难懂时，才在 XML 中编写 SQL：

* **多表关联查询**：`INNER JOIN`、`LEFT JOIN` 等连表查询。
* **嵌套与子查询**：包含 `IN (SELECT ...)`、`EXISTS` 或 `FROM (SELECT ...)` 等子查询。
* **复杂聚合与统计**：包含 `GROUP BY`、`HAVING`、`SUM`、`AVG`、`CASE WHEN` 或窗口函数（如 `ROW_NUMBER()`）的报表/统计查询。
* **复杂动态 SQL**：多条件分支组合（`<choose>`、`<foreach>` 复杂集合处理）或数据库特有函数调用。
* **复杂批量更新**：需要通过 `CASE WHEN` 或 `ON DUPLICATE KEY UPDATE` 实现的高性能批量操作。

---

## 2. 标准 `Mapper.xml` 模板

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
        "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.example.demo.mapper.OrderMapper">

    <!-- 1. 自定义结果映射 (属性按列空格对齐；仅在连表、嵌套对象或字段无法自动驼峰映射时定义) -->
    <resultMap id="OrderDetailVOMap" type="com.example.demo.vo.OrderDetailVO">
        <id     column="id"           property="id"          />
        <result column="order_no"     property="orderNo"     />
        <result column="total_amount" property="totalAmount" />
        <result column="user_name"    property="userName"    />

        <!-- 一对多嵌套集合示例 -->
        <collection property="items" ofType="com.example.demo.vo.OrderItemVO">
            <id     column="item_id"      property="id"          />
            <result column="product_name" property="productName" />
            <result column="quantity"     property="quantity"    />
        </collection>
    </resultMap>

    <!-- 2. 可复用 SQL 片段 (避免多处重复编写相同的关联或过滤条件) -->
    <sql id="ActiveOrderCondition">
        o.deleted = 0
        <if test="query.status != null">
            AND o.status = #{query.status}
        </if>
        <if test="query.startTime != null">
            AND o.create_time &gt;= #{query.startTime}
        </if>
    </sql>

    <!-- 3. 场景一：多表连表查询 (支持 MyBatis-Plus 自动分页，无需手写 LIMIT) -->
    <select id="selectOrderDetailPage" resultMap="OrderDetailVOMap">
        SELECT
            o.id,
            o.order_no,
            o.total_amount,
            u.username      AS user_name,
            oi.id           AS item_id,
            oi.product_name,
            oi.quantity
        FROM sys_order o
            INNER JOIN sys_user u        ON o.user_id = u.id AND u.deleted = 0
            LEFT JOIN  sys_order_item oi ON o.id = oi.order_id AND oi.deleted = 0
        <where>
            <include refid="ActiveOrderCondition"/>
            <if test="query.keyword != null and query.keyword != ''">
                AND (
                    o.order_no LIKE CONCAT('%', #{query.keyword}, '%')
                    OR u.username LIKE CONCAT('%', #{query.keyword}, '%')
                )
            </if>
        </where>
        ORDER BY o.create_time DESC
    </select>

    <!-- 4. 场景二：聚合统计查询 (GROUP BY + 聚合函数) -->
    <select id="selectDailySalesStats" resultType="com.example.demo.vo.DailySalesVO">
        SELECT
            DATE_FORMAT(o.create_time, '%Y-%m-%d') AS statDate,
            COUNT(o.id)                            AS orderCount,
            COALESCE(SUM(o.total_amount), 0)       AS totalAmount
        FROM sys_order o
        WHERE o.deleted = 0
          AND o.status = 2
          AND o.create_time BETWEEN #{startTime} AND #{endTime}
        GROUP BY DATE_FORMAT(o.create_time, '%Y-%m-%d')
        HAVING totalAmount &gt; 0
        ORDER BY statDate ASC
    </select>

    <!-- 5. 场景三：嵌套子查询 (EXISTS / 衍生表) -->
    <select id="selectHighValueUsers" resultType="com.example.demo.vo.UserSummaryVO">
        SELECT
            u.id,
            u.username,
            stats.total_spent AS totalSpent
        FROM sys_user u
            INNER JOIN (
                SELECT
                    user_id,
                    SUM(total_amount) AS total_spent
                FROM sys_order
                WHERE deleted = 0
                  AND status = 2
                GROUP BY user_id
                HAVING SUM(total_amount) &gt;= #{minAmount}
            ) stats ON u.id = stats.user_id
        WHERE u.deleted = 0
    </select>

</mapper>
```

---

## 3. 编码与安全约定

### 3.1 格式与排版规范

* **`<resultMap>` 对齐**：`<id>`、`<result>` 的 `column`、`property` 等属性必须使用空格按列纵向对齐，提升映射关系的可读性。
* **SQL 关键词大写**：`SELECT`、`FROM`、`WHERE`、`JOIN`、`ON`、`GROUP BY`、`ORDER BY` 等 SQL 关键字统一使用大写，字段与表名保持小写。
* **字段与别名对齐**：`SELECT` 列表每行一个字段，当包含较多 `AS` 别名时，建议将 `AS` 纵向对齐。

### 3.2 逻辑删除与乐观锁显式处理（关键）

* MyBatis-Plus 的 `@TableLogic` 逻辑删除插件与 `@Version` 乐观锁插件**仅对内置方法生效，不会自动注入到 XML 手写 SQL 中**。
* 所有涉及逻辑删除表的手写查询，必须在 `WHERE` 或 `JOIN ... ON` 条件中**显式添加** `deleted = 0`（以项目实际字段为准）。
* 手写更新语句如需乐观锁保护，必须自行在 `WHERE` 中携带 `version = #{version}` 并在 `SET` 中自增版本号。

### 3.3 结合 MyBatis-Plus 分页插件

* 复杂查询需要分页时，只需在对应的 `Mapper` 接口方法第一个参数传入 `Page<T>`（`IPage<T>` 实现类），返回值使用 `IPage<T>`，XML 中**禁止手写 `LIMIT`**，由框架分页插件自动拦截并生成 `COUNT` 与分页语句。

### 3.4 参数绑定与防注入

* 统一使用 `#{}` 进行预编译参数绑定，**严禁**使用 `${}` 拼接外部入参（防止 SQL 注入）。
* 模糊查询使用 `CONCAT('%', #{keyword}, '%')`，不要使用 `'%${keyword}%'`。
* XML 中的特殊比较符号（`<`、`>`、`<=`、`>=`）必须使用实体转义（`&lt;`、`&gt;`）或包裹在 `<![CDATA[ ... ]]>` 中。

### 3.5 性能与命名规范

* **禁止 `SELECT *`**：必须明确列出需要查询的字段，多表关联时所有字段必须带上表别名（如 `o.id`、`u.username`）。
* **方法命名语义化**：XML 的 `id` 应清晰表达业务意图，例如：
  * 分页连表：`selectXxxDetailPage`
  * 统计聚合：`selectXxxStats` / `countXxxByGroup`
  * 复杂更新：`batchUpdateXxxStatus`