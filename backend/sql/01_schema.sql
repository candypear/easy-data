-- ============================================================================
-- Easy Data 医院数据中心平台 - MySQL 8 主库全量建表脚本（共 33 张表）
-- 字符集：utf8mb4 / utf8mb4_unicode_ci
-- 公共字段：id (AUTO_INCREMENT), create_time, update_time, deleted, version
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `easy_data`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `easy_data`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================================
-- 一、系统管理与 RBAC 模块（12 张）
-- ============================================================================

-- 1. 科室/组织架构表
CREATE TABLE IF NOT EXISTS `sys_dept` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `parent_id`   BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父科室ID，根节点为0',
    `ancestors`   VARCHAR(512)    NOT NULL DEFAULT '0' COMMENT '祖级路径，逗号分隔如0,1,3',
    `code`        VARCHAR(64)     NOT NULL COMMENT '科室编码',
    `name`        VARCHAR(128)    NOT NULL COMMENT '科室名称',
    `dept_type`   VARCHAR(32)     NOT NULL DEFAULT 'CLINICAL' COMMENT '类型：HOSPITAL/CENTER/CLINICAL/TECH/ADMIN',
    `leader_id`   BIGINT UNSIGNED          DEFAULT NULL COMMENT '科室负责人用户ID（对外VO返leaderId+leaderName）',
    `phone`       VARCHAR(32)              DEFAULT NULL COMMENT '联系电话',
    `sort_no`     INT             NOT NULL DEFAULT 0 COMMENT '排序号（对外VO字段名sort）',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
    `remark`      VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_code` (`code`),
    KEY `idx_leader_id` (`leader_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='科室/组织架构表';

-- 2. 用户表
CREATE TABLE IF NOT EXISTS `sys_user` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`      VARCHAR(64)     NOT NULL COMMENT '登录账号/工号',
    `password`      VARCHAR(255)    NOT NULL COMMENT 'BCrypt 加密密码',
    `real_name`     VARCHAR(64)     NOT NULL COMMENT '真实姓名（对外VO/DTO字段名name）',
    `dept_id`       BIGINT UNSIGNED NOT NULL COMMENT '所属科室ID',
    `phone`         VARCHAR(32)              DEFAULT NULL COMMENT '手机号',
    `email`         VARCHAR(128)             DEFAULT NULL COMMENT '邮箱',
    `avatar`        VARCHAR(512)             DEFAULT NULL COMMENT '头像URL',
    `token_version` INT             NOT NULL DEFAULT 1 COMMENT 'JWT令牌版本（改密/禁用/强退递增）',
    `is_builtin`    TINYINT         NOT NULL DEFAULT 0 COMMENT '是否内置超管账号：0-否 1-是',
    `status`        TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
    `last_login_at` DATETIME                 DEFAULT NULL COMMENT '最近登录时间',
    `remark`        VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`       INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_dept_id` (`dept_id`),
    KEY `idx_real_name` (`real_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 3. 角色表
CREATE TABLE IF NOT EXISTS `sys_role` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `code`        VARCHAR(64)     NOT NULL COMMENT '角色编码',
    `name`        VARCHAR(64)     NOT NULL COMMENT '角色名称',
    `data_scope`  VARCHAR(32)     NOT NULL DEFAULT 'self' COMMENT '数据范围（对齐前端）：all/dept_and_sub/dept/self/custom',
    `sort_no`     INT             NOT NULL DEFAULT 0 COMMENT '排序号（对外VO字段名sort）',
    `is_builtin`  TINYINT         NOT NULL DEFAULT 0 COMMENT '是否内置角色：0-否 1-是',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
    `remark`      VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色表';

-- 4. 角色自定义科室数据权限关联表
CREATE TABLE IF NOT EXISTS `sys_role_dept` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `role_id`     BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
    `dept_id`     BIGINT UNSIGNED NOT NULL COMMENT '授权科室ID',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_role_dept` (`role_id`, `dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色自定义科室数据权限表';

-- 5. 菜单与按钮权限表
CREATE TABLE IF NOT EXISTS `sys_menu` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `parent_id`   BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父菜单ID，顶级为0',
    `menu_type`   VARCHAR(16)     NOT NULL COMMENT '类型：DIR-目录 MENU-菜单 LINK-外链 BUTTON-按钮（前端catalog/menu/link）',
    `title`       VARCHAR(64)     NOT NULL COMMENT '菜单/按钮名称',
    `i18n_key`    VARCHAR(128)             DEFAULT NULL COMMENT '国际化词条键',
    `path`        VARCHAR(255)             DEFAULT NULL COMMENT '路由路径',
    `component`   VARCHAR(255)             DEFAULT NULL COMMENT '前端组件路径',
    `icon`        VARCHAR(64)              DEFAULT NULL COMMENT 'lucide-vue-next 图标名',
    `permission`  VARCHAR(128)             DEFAULT NULL COMMENT '权限码，如 datasource:source:add',
    `sort_no`     INT             NOT NULL DEFAULT 0 COMMENT '排序号（对外VO字段名sort）',
    `visible`     TINYINT         NOT NULL DEFAULT 1 COMMENT '是否显示：0-隐藏 1-显示',
    `keep_alive`  TINYINT         NOT NULL DEFAULT 1 COMMENT '是否缓存：0-否 1-是',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_permission` (`permission`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单与按钮权限表';

-- 6. 用户-角色关联表
CREATE TABLE IF NOT EXISTS `sys_user_role` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `role_id`     BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_user_role` (`user_id`, `role_id`),
    KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';

-- 7. 角色-菜单权限关联表
CREATE TABLE IF NOT EXISTS `sys_role_menu` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `role_id`     BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
    `menu_id`     BIGINT UNSIGNED NOT NULL COMMENT '菜单/按钮ID',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_role_menu` (`role_id`, `menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联表';

-- 8. Refresh Token 会话表（替代 Redis 存储刷新令牌与吊销状态）
CREATE TABLE IF NOT EXISTS `sys_user_token` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键（兼作会话ID sid）',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `token_hash`  CHAR(64)        NOT NULL COMMENT 'Refresh Token 的 SHA-256 哈希（不存明文）',
    `expire_time` DATETIME        NOT NULL COMMENT '过期时间',
    `revoked`     TINYINT         NOT NULL DEFAULT 0 COMMENT '是否已吊销：0-有效 1-已吊销',
    `revoked_at`  DATETIME                 DEFAULT NULL COMMENT '吊销时间',
    `client_ip`   VARCHAR(64)              DEFAULT NULL COMMENT '签发IP',
    `user_agent`  VARCHAR(512)             DEFAULT NULL COMMENT '客户端UA',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_token_hash` (`token_hash`),
    KEY `idx_user_revoked` (`user_id`, `revoked`),
    KEY `idx_expire_time` (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户RefreshToken会话表';

-- 9. 字典类型表
CREATE TABLE IF NOT EXISTS `sys_dict_type` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `code`        VARCHAR(64)     NOT NULL COMMENT '字典编码',
    `name`        VARCHAR(128)    NOT NULL COMMENT '字典名称',
    `is_builtin`  TINYINT         NOT NULL DEFAULT 0 COMMENT '是否内置锁定：0-否 1-是（对外VO字段名isBuiltIn）',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
    `remark`      VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dict_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='字典类型表';

-- 10. 字典项表
CREATE TABLE IF NOT EXISTS `sys_dict_item` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `dict_code`   VARCHAR(64)     NOT NULL COMMENT '关联字典编码',
    `label`       VARCHAR(128)    NOT NULL COMMENT '展示标签',
    `value`       VARCHAR(128)    NOT NULL COMMENT '字典值',
    `tone`        VARCHAR(32)     NOT NULL DEFAULT 'default' COMMENT '标签色调：success/warning/error/info/default',
    `sort_no`     INT             NOT NULL DEFAULT 0 COMMENT '排序号（对外VO字段名sort）',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
    `remark`      VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_dict_code_sort` (`dict_code`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='字典项明细表';

-- 11. 站内消息表
CREATE TABLE IF NOT EXISTS `sys_message` (
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`        VARCHAR(200)    NOT NULL COMMENT '消息标题',
    `content`      TEXT            NOT NULL COMMENT '消息正文',
    `category`     VARCHAR(32)     NOT NULL DEFAULT 'notice' COMMENT '分类：notice/todo/announcement',
    `target_type`  VARCHAR(32)     NOT NULL DEFAULT 'user' COMMENT '对象类型：all/dept/role/user',
    `target_ids`   VARCHAR(2000)            DEFAULT NULL COMMENT '目标ID列表JSON',
    `target_label` VARCHAR(255)             DEFAULT NULL COMMENT '目标中文描述',
    `sender_id`    BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '发送人ID（0-系统）',
    `sender_name`  VARCHAR(64)     NOT NULL DEFAULT '系统通知' COMMENT '发送人名称',
    `action_path`  VARCHAR(255)             DEFAULT NULL COMMENT '点击跳转前端路径',
    `status`       VARCHAR(32)     NOT NULL DEFAULT 'sent' COMMENT '状态：sent-已发送 withdrawn-已撤回',
    `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`      TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`      INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_category_status` (`category`, `status`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内消息主表';

-- 12. 用户消息阅读状态表
CREATE TABLE IF NOT EXISTS `sys_message_read` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `message_id`  BIGINT UNSIGNED NOT NULL COMMENT '消息ID',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '接收用户ID',
    `is_read`     TINYINT         NOT NULL DEFAULT 0 COMMENT '是否已读：0-未读 1-已读',
    `read_time`   DATETIME                 DEFAULT NULL COMMENT '阅读时间',
    `is_cleared`  TINYINT         NOT NULL DEFAULT 0 COMMENT '是否从个人列表清空：0-否 1-是',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_msg_user` (`message_id`, `user_id`),
    KEY `idx_user_read` (`user_id`, `is_read`, `is_cleared`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户消息阅读状态表';

-- ============================================================================
-- 二、安全与审计日志模块（2 张）
-- ============================================================================

-- 13. 登录日志表
CREATE TABLE IF NOT EXISTS `sys_login_log` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT UNSIGNED          DEFAULT NULL COMMENT '用户ID（失败时可能为空）',
    `username`    VARCHAR(64)     NOT NULL COMMENT '尝试登录账号',
    `client_ip`   VARCHAR(64)              DEFAULT NULL COMMENT '客户端IP',
    `user_agent`  VARCHAR(512)             DEFAULT NULL COMMENT '浏览器/设备UA',
    `status`      TINYINT         NOT NULL COMMENT '结果：0-失败 1-成功',
    `message`     VARCHAR(255)             DEFAULT NULL COMMENT '提示信息',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_user_time` (`user_id`, `create_time`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='登录审计日志表';

-- 14. 平台全局操作审计日志表
CREATE TABLE IF NOT EXISTS `sys_audit_log` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `operator_id`   BIGINT UNSIGNED          DEFAULT NULL COMMENT '操作人ID',
    `operator_name` VARCHAR(64)              DEFAULT NULL COMMENT '操作人姓名',
    `module`        VARCHAR(64)     NOT NULL COMMENT '模块：AUTH/USER/ROLE/DRIVER/DATASOURCE/WORKFLOW/EXPORT/ARCHIVE',
    `action`        VARCHAR(64)     NOT NULL COMMENT '动作编码',
    `target_type`   VARCHAR(64)              DEFAULT NULL COMMENT '目标对象类型',
    `target_id`     VARCHAR(64)              DEFAULT NULL COMMENT '目标对象ID',
    `detail_json`   TEXT                     DEFAULT NULL COMMENT '脱敏后的变更摘要JSON（严禁记录密码明文）',
    `trace_id`      VARCHAR(64)              DEFAULT NULL COMMENT '请求追踪ID（对应 X-Trace-Id）',
    `client_ip`     VARCHAR(64)              DEFAULT NULL COMMENT '客户端IP',
    `result`        VARCHAR(16)     NOT NULL DEFAULT 'SUCCESS' COMMENT '结果：SUCCESS/FAIL/DENIED',
    `error_msg`     VARCHAR(512)             DEFAULT NULL COMMENT '失败原因',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`       INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_module_time` (`module`, `create_time`),
    KEY `idx_operator_time` (`operator_id`, `create_time`),
    KEY `idx_trace_id` (`trace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台操作审计日志表';

-- ============================================================================
-- 三、数据源与自定义 JDBC 驱动模块（6 张）
-- ============================================================================

-- 15. 自定义 JDBC 驱动仓库表
CREATE TABLE IF NOT EXISTS `ds_jdbc_driver` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`           VARCHAR(128)    NOT NULL COMMENT '驱动名称',
    `db_type`        VARCHAR(32)     NOT NULL COMMENT '方言：CACHE/MYSQL/POSTGRESQL/ORACLE/SQLSERVER',
    `driver_version` VARCHAR(64)     NOT NULL COMMENT '驱动版本号，如 cache-2016.2.3.903.10.20040',
    `driver_class`   VARCHAR(255)    NOT NULL COMMENT 'Driver 全限定类名',
    `url_template`   VARCHAR(512)    NOT NULL COMMENT 'JDBC URL 模板',
    `default_port`   INT             NOT NULL COMMENT '默认端口',
    `jar_paths_json` TEXT            NOT NULL COMMENT '上传的 JAR 存储相对路径数组JSON',
    `sha256`         CHAR(64)        NOT NULL COMMENT '主 JAR SHA-256 指纹',
    `uploader_id`    BIGINT UNSIGNED NOT NULL COMMENT '上传人ID',
    `status`         TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
    `remark`         VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`        TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`        INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_db_type_status` (`db_type`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='自定义JDBC驱动表';

-- 16. 数据源连接配置表
CREATE TABLE IF NOT EXISTS `ds_datasource` (
    `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`              VARCHAR(128)    NOT NULL COMMENT '数据源名称',
    `code`              VARCHAR(64)     NOT NULL COMMENT '唯一编码',
    `env_tag`           VARCHAR(32)     NOT NULL DEFAULT 'REPORT' COMMENT '环境标签：PROD_REPLICA/REPORT/TEST/DW',
    `driver_id`         BIGINT UNSIGNED NOT NULL COMMENT '绑定 JDBC 驱动ID',
    `host`              VARCHAR(255)    NOT NULL COMMENT '主机地址',
    `port`              INT             NOT NULL COMMENT '端口',
    `database_or_ns`    VARCHAR(128)    NOT NULL COMMENT '库名或命名空间（Caché填写Namespace）',
    `jdbc_url`          VARCHAR(1024)   NOT NULL COMMENT '完整 JDBC URL',
    `username`          VARCHAR(128)    NOT NULL COMMENT '数据库账号（强烈建议只读账号）',
    `password_cipher`   VARCHAR(1024)   NOT NULL COMMENT 'AES-256-GCM 加密后的密码密文',
    `ext_params_json`   TEXT                     DEFAULT NULL COMMENT '连接附加参数JSON',
    `max_pool_size`     INT             NOT NULL DEFAULT 5 COMMENT '最大连接数',
    `query_timeout_sec` INT             NOT NULL DEFAULT 60 COMMENT '单次查询超时(秒)',
    `max_preview_rows`  INT             NOT NULL DEFAULT 1000 COMMENT '在线预览最大行数',
    `max_export_rows`   INT             NOT NULL DEFAULT 500000 COMMENT '单次导出最大行数',
    `meta_sync_mode`    VARCHAR(32)     NOT NULL DEFAULT 'LAZY_INDEX' COMMENT '元数据模式：LAZY_INDEX/ON_DEMAND/FULL',
    `meta_filter_json`  TEXT                     DEFAULT NULL COMMENT 'Schema白名单与表前缀过滤JSON',
    `owner_user_id`     BIGINT UNSIGNED          DEFAULT NULL COMMENT '数据源负责人ID（对接审批流）',
    `last_sync_time`    DATETIME                 DEFAULT NULL COMMENT '最近元数据同步时间',
    `status`            TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
    `remark`            VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`           TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`           INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ds_code` (`code`),
    KEY `idx_driver_id` (`driver_id`),
    KEY `idx_owner_user_id` (`owner_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据源连接配置表';

-- 17. 数据源授权表
CREATE TABLE IF NOT EXISTS `ds_datasource_grant` (
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `datasource_id`   BIGINT UNSIGNED NOT NULL COMMENT '数据源ID',
    `target_type`     VARCHAR(16)     NOT NULL COMMENT '授权对象类型：ROLE/DEPT/USER',
    `target_id`       BIGINT UNSIGNED NOT NULL COMMENT '授权对象ID',
    `allow_request`   TINYINT         NOT NULL DEFAULT 1 COMMENT '允许提单选择：0-否 1-是',
    `allow_workbench` TINYINT         NOT NULL DEFAULT 0 COMMENT '允许工作台连接：0-否 1-是',
    `create_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_ds_target` (`datasource_id`, `target_type`, `target_id`),
    KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据源访问授权表';

-- 18. 元数据表索引缓存表
CREATE TABLE IF NOT EXISTS `ds_table_meta` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `datasource_id`  BIGINT UNSIGNED NOT NULL COMMENT '数据源ID',
    `schema_name`    VARCHAR(128)    NOT NULL DEFAULT '' COMMENT 'Schema/命名空间',
    `table_name`     VARCHAR(128)    NOT NULL COMMENT '表或视图名',
    `table_type`     VARCHAR(16)     NOT NULL DEFAULT 'TABLE' COMMENT '类型：TABLE/VIEW',
    `table_comment`  VARCHAR(512)             DEFAULT NULL COMMENT '表注释/描述',
    `cols_synced`    TINYINT         NOT NULL DEFAULT 0 COMMENT '字段是否已缓存：0-否 1-是',
    `cols_sync_time` DATETIME                 DEFAULT NULL COMMENT '字段最近抓取时间',
    `sync_batch_id`  VARCHAR(64)              DEFAULT NULL COMMENT '同步批次号',
    `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`        TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`        INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ds_schema_table` (`datasource_id`, `schema_name`, `table_name`),
    KEY `idx_ds_name` (`datasource_id`, `table_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='元数据表索引缓存表';

-- 19. 常用/星标表（用于工作台首屏快速加载，避免全量加载上万张表）
CREATE TABLE IF NOT EXISTS `ds_table_pin` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `datasource_id` BIGINT UNSIGNED NOT NULL COMMENT '数据源ID',
    `schema_name`   VARCHAR(128)    NOT NULL DEFAULT '' COMMENT 'Schema名',
    `table_name`    VARCHAR(128)    NOT NULL COMMENT '表名',
    `scope`         VARCHAR(16)     NOT NULL DEFAULT 'PERSONAL' COMMENT '范围：GLOBAL-管理员推荐 PERSONAL-个人星标',
    `user_id`       BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '用户ID（GLOBAL 固定为 0）',
    `sort_no`       INT             NOT NULL DEFAULT 0 COMMENT '排序号',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`       INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ds_pin` (`datasource_id`, `schema_name`, `table_name`, `scope`, `user_id`),
    KEY `idx_ds_scope_user` (`datasource_id`, `scope`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='常用/星标数据表';

-- 20. 元数据字段缓存表
CREATE TABLE IF NOT EXISTS `ds_column_meta` (
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `table_meta_id`    BIGINT UNSIGNED NOT NULL COMMENT '所属表索引ID',
    `datasource_id`    BIGINT UNSIGNED NOT NULL COMMENT '数据源ID',
    `column_name`      VARCHAR(128)    NOT NULL COMMENT '字段名',
    `data_type`        VARCHAR(128)    NOT NULL COMMENT '数据库类型名',
    `column_size`      INT                      DEFAULT NULL COMMENT '长度/精度',
    `nullable`         TINYINT         NOT NULL DEFAULT 1 COMMENT '可否为空：0-否 1-是',
    `is_primary_key`   TINYINT         NOT NULL DEFAULT 0 COMMENT '是否主键：0-否 1-是',
    `ref_target_table` VARCHAR(255)             DEFAULT NULL COMMENT '关联引用目标表（预留Caché箭头补全）',
    `ordinal_position` INT             NOT NULL DEFAULT 0 COMMENT '列序号',
    `column_comment`   VARCHAR(512)             DEFAULT NULL COMMENT '字段注释',
    `create_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`          TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`          INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_table_meta_pos` (`table_meta_id`, `ordinal_position`),
    KEY `idx_ds_id` (`datasource_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='元数据字段缓存表';

-- ============================================================================
-- 四、SQL 工作台模块（2 张）
-- ============================================================================

-- 21. SQL 工作台多 Tab 草稿表
CREATE TABLE IF NOT EXISTS `sql_draft` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`       BIGINT UNSIGNED NOT NULL COMMENT '所属用户ID',
    `task_id`       BIGINT UNSIGNED          DEFAULT NULL COMMENT '关联EXPORT任务ID（自由探查为空）',
    `title`         VARCHAR(128)    NOT NULL DEFAULT '未命名查询.sql' COMMENT '标签标题',
    `datasource_id` BIGINT UNSIGNED          DEFAULT NULL COMMENT '当前选中数据源ID',
    `sql_text`      LONGTEXT                 DEFAULT NULL COMMENT 'SQL 草稿正文',
    `sort_no`       INT             NOT NULL DEFAULT 0 COMMENT '标签排序号',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`       INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_user_task` (`user_id`, `task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='SQL工作台多Tab草稿表';

-- 22. SQL 执行与只读拦截审计日志表
CREATE TABLE IF NOT EXISTS `sql_exec_log` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `query_id`      VARCHAR(64)     NOT NULL COMMENT '前端生成的唯一查询ID（用于cancel）',
    `user_id`       BIGINT UNSIGNED NOT NULL COMMENT '执行人ID',
    `exec_mode`     VARCHAR(32)     NOT NULL COMMENT '模式：EXPLORE/TASK_PREVIEW/TASK_EXPORT',
    `request_id`    BIGINT UNSIGNED          DEFAULT NULL COMMENT '关联工单ID（自由探查为空）',
    `task_id`       BIGINT UNSIGNED          DEFAULT NULL COMMENT '关联EXPORT任务ID',
    `datasource_id` BIGINT UNSIGNED NOT NULL COMMENT '数据源ID',
    `sql_text`      LONGTEXT        NOT NULL COMMENT '原始SQL正文',
    `status`        VARCHAR(16)     NOT NULL COMMENT '状态：SUCCESS/FAILED/BLOCKED/CANCELED/TIMEOUT',
    `row_count`     INT             NOT NULL DEFAULT 0 COMMENT '返回/处理行数',
    `duration_ms`   BIGINT          NOT NULL DEFAULT 0 COMMENT '耗时(毫秒)',
    `error_msg`     VARCHAR(1024)            DEFAULT NULL COMMENT '报错或拦截原因',
    `client_ip`     VARCHAR(64)              DEFAULT NULL COMMENT '客户端IP',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '执行时间',
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`       INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_query_id` (`query_id`),
    KEY `idx_user_time` (`user_id`, `create_time`),
    KEY `idx_request_id` (`request_id`),
    KEY `idx_ds_status_time` (`datasource_id`, `status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='SQL执行与拦截审计日志表';

-- ============================================================================
-- 五、自研轻量节点树审批流引擎模块（6 张）
-- ============================================================================

-- 23. 流程定义主表（无自动匹配规则，由发起人自行选择）
CREATE TABLE IF NOT EXISTS `wf_definition` (
    `id`                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `code`                 VARCHAR(64)     NOT NULL COMMENT '流程唯一编码',
    `name`                 VARCHAR(128)    NOT NULL COMMENT '流程名称',
    `group_name`           VARCHAR(64)     NOT NULL DEFAULT '数据中心提数' COMMENT '所属分组',
    `icon`                 VARCHAR(64)     NOT NULL DEFAULT 'Database' COMMENT '图标及色标配置',
    `description`          VARCHAR(255)             DEFAULT NULL COMMENT '审批说明',
    `starter_scope_json`   TEXT            NOT NULL COMMENT '谁可以发起（ALL/DEPT/ROLE/USERS）JSON',
    `admin_user_ids`       VARCHAR(1024)            DEFAULT NULL COMMENT '流程管理员ID列表JSON',
    `published_version_id` BIGINT UNSIGNED          DEFAULT NULL COMMENT '当前已发布版本ID',
    `status`               TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
    `create_time`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`              TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`              INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_wf_code` (`code`),
    KEY `idx_group_status` (`group_name`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批流定义主表';

-- 24. 流程不可变版本快照表（涵盖钉钉4步配置）
CREATE TABLE IF NOT EXISTS `wf_version` (
    `id`                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `definition_id`        BIGINT UNSIGNED NOT NULL COMMENT '所属流程定义ID',
    `version_no`           INT             NOT NULL COMMENT '版本号，从1递增',
    `base_config_json`     TEXT                     DEFAULT NULL COMMENT '1-基础设置快照JSON',
    `form_json`            LONGTEXT                 DEFAULT NULL COMMENT '2-表单设计控件Schema JSON',
    `flow_json`            LONGTEXT        NOT NULL COMMENT '3-流程设计递归节点树JSON',
    `advanced_config_json` TEXT                     DEFAULT NULL COMMENT '4-高级设置快照JSON',
    `status`               TINYINT         NOT NULL DEFAULT 0 COMMENT '状态：0-草稿 1-已发布 2-历史版本',
    `publish_time`         DATETIME                 DEFAULT NULL COMMENT '发布时间',
    `publisher_id`         BIGINT UNSIGNED          DEFAULT NULL COMMENT '发布人ID',
    `create_time`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`              TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`              INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_def_ver` (`definition_id`, `version_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批流版本快照表';

-- 25. 流程实例表
CREATE TABLE IF NOT EXISTS `wf_instance` (
    `id`                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `request_id`              BIGINT UNSIGNED NOT NULL COMMENT '关联提数工单ID',
    `definition_id`           BIGINT UNSIGNED NOT NULL COMMENT '流程定义ID',
    `version_id`              BIGINT UNSIGNED NOT NULL COMMENT '锁定版本快照ID',
    `current_node_id`         VARCHAR(64)              DEFAULT NULL COMMENT '当前停留节点ID',
    `round_no`                INT             NOT NULL DEFAULT 1 COMMENT '当前审批轮次（退回/重提递增）',
    `status`                  VARCHAR(32)     NOT NULL COMMENT '状态：RUNNING/RETURNED/REJECTED/WITHDRAWN/COMPLETED',
    `starter_id`              BIGINT UNSIGNED NOT NULL COMMENT '发起人ID',
    `starter_dept_id`         BIGINT UNSIGNED NOT NULL COMMENT '发起人科室ID',
    `selected_assignees_json` TEXT                     DEFAULT NULL COMMENT '发起人自选节点审批人快照JSON',
    `return_resume_node_id`   VARCHAR(64)              DEFAULT NULL COMMENT 'RETURN_TO_CURRENT模式回跳目标节点ID',
    `form_snapshot_json`      LONGTEXT                 DEFAULT NULL COMMENT '提单时表单快照JSON',
    `finish_time`             DATETIME                 DEFAULT NULL COMMENT '流程办结时间',
    `create_time`             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`                 TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`                 INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_request_id` (`request_id`),
    KEY `idx_starter_status` (`starter_id`, `status`),
    KEY `idx_version_id` (`version_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批流实例表';

-- 26. 审批与导出节点任务表
CREATE TABLE IF NOT EXISTS `wf_task` (
    `id`                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `instance_id`        BIGINT UNSIGNED NOT NULL COMMENT '流程实例ID',
    `round_no`           INT             NOT NULL DEFAULT 1 COMMENT '审批轮次',
    `node_id`            VARCHAR(64)     NOT NULL COMMENT '流程树节点ID',
    `node_name`          VARCHAR(128)    NOT NULL COMMENT '节点名称',
    `node_type`          VARCHAR(16)     NOT NULL COMMENT '类型：APPROVER/EXPORT',
    `assignee_id`        BIGINT UNSIGNED          DEFAULT NULL COMMENT '执行人ID（EXPORT认领池未认领前为空）',
    `candidate_role_ids` VARCHAR(512)             DEFAULT NULL COMMENT '认领池候选角色ID JSON',
    `multi_mode`         VARCHAR(16)     NOT NULL DEFAULT 'OR' COMMENT '多人方式：OR/AND/SEQ',
    `seq_no`             INT             NOT NULL DEFAULT 1 COMMENT '依次审批/加签序号',
    `parent_task_id`     BIGINT UNSIGNED          DEFAULT NULL COMMENT '加签父任务ID',
    `from_user_id`       BIGINT UNSIGNED          DEFAULT NULL COMMENT '转交来源用户ID',
    `status`             VARCHAR(32)     NOT NULL COMMENT '状态：WAITING/PENDING/APPROVED/REJECTED/RETURNED/TRANSFERRED/CANCELED/DONE/SKIPPED',
    `comment`            VARCHAR(1000)            DEFAULT NULL COMMENT '审批或处理意见',
    `handle_time`        DATETIME                 DEFAULT NULL COMMENT '处理时间',
    `due_time`           DATETIME                 DEFAULT NULL COMMENT '超时提醒时间',
    `locked_ds_id`       BIGINT UNSIGNED          DEFAULT NULL COMMENT 'EXPORT节点锁定的数据源ID',
    `locked_sql_text`    LONGTEXT                 DEFAULT NULL COMMENT 'EXPORT节点锁定的原始SQL',
    `locked_exec_log_id` BIGINT UNSIGNED          DEFAULT NULL COMMENT 'EXPORT节点锁定的预览日志ID',
    `create_time`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`            TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`            INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_assignee_status` (`assignee_id`, `node_type`, `status`),
    KEY `idx_instance_round` (`instance_id`, `round_no`),
    KEY `idx_export_pool` (`node_type`, `status`, `assignee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批与导出节点任务表';

-- 27. 抄送记录表
CREATE TABLE IF NOT EXISTS `wf_cc_record` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `instance_id` BIGINT UNSIGNED NOT NULL COMMENT '流程实例ID',
    `round_no`    INT             NOT NULL DEFAULT 1 COMMENT '轮次',
    `node_id`     VARCHAR(64)     NOT NULL COMMENT '节点ID',
    `node_name`   VARCHAR(128)    NOT NULL COMMENT '节点名称',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '抄送人ID',
    `is_read`     TINYINT         NOT NULL DEFAULT 0 COMMENT '是否已读：0-未读 1-已读',
    `read_time`   DATETIME                 DEFAULT NULL COMMENT '阅读时间',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '抄送时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_user_read` (`user_id`, `is_read`),
    KEY `idx_instance_id` (`instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批流抄送记录表';

-- 28. 审批流操作审计轨迹表（禁止物理删除）
CREATE TABLE IF NOT EXISTS `wf_action_log` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `instance_id`    BIGINT UNSIGNED NOT NULL COMMENT '流程实例ID',
    `round_no`       INT             NOT NULL DEFAULT 1 COMMENT '轮次',
    `task_id`        BIGINT UNSIGNED          DEFAULT NULL COMMENT '关联任务ID',
    `node_id`        VARCHAR(64)     NOT NULL COMMENT '当前节点ID',
    `target_node_id` VARCHAR(64)              DEFAULT NULL COMMENT '目标节点ID（退回/跳转用）',
    `operator_id`    BIGINT UNSIGNED NOT NULL COMMENT '操作人ID',
    `action`         VARCHAR(32)     NOT NULL COMMENT '动作：SUBMIT/RESUBMIT/APPROVE/REJECT/RETURN/TRANSFER/ADD_SIGN/CLAIM/RELEASE/COMPLETE_EXPORT/WITHDRAW/SKIP/AUTO_PASS/FINISH',
    `from_status`    VARCHAR(32)              DEFAULT NULL COMMENT '变更前状态',
    `to_status`      VARCHAR(32)              DEFAULT NULL COMMENT '变更后状态',
    `comment`        VARCHAR(1000)            DEFAULT NULL COMMENT '意见/说明',
    `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`        TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`        INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_instance_time` (`instance_id`, `create_time`),
    KEY `idx_operator_id` (`operator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批流操作轨迹表';

-- ============================================================================
-- 六、提数工单、二次加工导出与归档模块（5 张）
-- ============================================================================

-- 29. 数据查询申请工单表
CREATE TABLE IF NOT EXISTS `data_request` (
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `request_no`      VARCHAR(32)     NOT NULL COMMENT '申请编号，如DR202612200001',
    `title`           VARCHAR(200)    NOT NULL COMMENT '工单标题',
    `applicant_id`    BIGINT UNSIGNED NOT NULL COMMENT '申请人ID',
    `dept_id`         BIGINT UNSIGNED NOT NULL COMMENT '申请科室ID',
    `definition_id`   BIGINT UNSIGNED NOT NULL COMMENT '发起人所选审批流定义ID',
    `version_id`      BIGINT UNSIGNED          DEFAULT NULL COMMENT '提交时锁定流程版本ID',
    `purpose_type`    VARCHAR(32)     NOT NULL COMMENT '用途分类（关联字典）',
    `datasource_id`   BIGINT UNSIGNED          DEFAULT NULL COMMENT '目标数据源ID（允许暂不指定）',
    `date_start`      DATE            NOT NULL COMMENT '数据开始日期',
    `date_end`        DATE            NOT NULL COMMENT '数据结束日期',
    `object_desc`     TEXT                     DEFAULT NULL COMMENT '涉及数据对象说明',
    `field_desc`      TEXT            NOT NULL COMMENT '需求字段与口径说明',
    `sensitive_level` VARCHAR(16)     NOT NULL DEFAULT 'MASKED' COMMENT '敏感级别：PLAIN/MASKED/NONE',
    `export_format`   VARCHAR(16)     NOT NULL DEFAULT 'XLSX' COMMENT '期望导出格式：XLSX/CSV',
    `expect_date`     DATE                     DEFAULT NULL COMMENT '期望交付时间',
    `extra_form_json` LONGTEXT                 DEFAULT NULL COMMENT '动态扩展表单字段值JSON',
    `status`          VARCHAR(32)     NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT/APPROVING/REJECTED/RETURNED/WITHDRAWN/WAIT_EXPORT/EXPORTING/EXPORT_FAILED/WAIT_DOWNLOAD/COMPLETED/ARCHIVED/EXPIRED',
    `archived_at`     DATETIME                 DEFAULT NULL COMMENT '归档时间',
    `submit_time`     DATETIME                 DEFAULT NULL COMMENT '提交时间',
    `create_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_request_no` (`request_no`),
    KEY `idx_applicant_status` (`applicant_id`, `status`),
    KEY `idx_dept_status` (`dept_id`, `status`),
    KEY `idx_ds_id` (`datasource_id`),
    KEY `idx_archived_at` (`archived_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据查询申请工单表';

-- 30. 工单证明附件表
CREATE TABLE IF NOT EXISTS `data_request_attach` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `request_id`  BIGINT UNSIGNED NOT NULL COMMENT '关联工单ID',
    `file_name`   VARCHAR(255)    NOT NULL COMMENT '原始文件名',
    `file_path`   VARCHAR(512)    NOT NULL COMMENT '受控目录存储相对路径',
    `file_size`   BIGINT          NOT NULL DEFAULT 0 COMMENT '文件大小(字节)',
    `mime_type`   VARCHAR(128)             DEFAULT NULL COMMENT 'MIME 类型',
    `sha256`      CHAR(64)                 DEFAULT NULL COMMENT '文件SHA-256指纹',
    `uploader_id` BIGINT UNSIGNED NOT NULL COMMENT '上传人ID',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_request_id` (`request_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单证明附件表';

-- 31. 导出交付与归档记录表（无 template_id）
CREATE TABLE IF NOT EXISTS `data_export_record` (
    `id`                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `request_id`              BIGINT UNSIGNED NOT NULL COMMENT '关联工单ID',
    `task_id`                 BIGINT UNSIGNED NOT NULL COMMENT '关联EXPORT节点任务ID',
    `node_id`                 VARCHAR(64)     NOT NULL COMMENT '导出节点ID',
    `datasource_id`           BIGINT UNSIGNED NOT NULL COMMENT '数据源ID',
    `operator_id`             BIGINT UNSIGNED NOT NULL COMMENT '导出执行人ID',
    `sql_text`                LONGTEXT        NOT NULL COMMENT '锁定的原始执行SQL',
    `exec_log_id`             BIGINT UNSIGNED          DEFAULT NULL COMMENT '关联预览执行日志ID',
    `pipeline_steps_json`     LONGTEXT                 DEFAULT NULL COMMENT '二次加工steps[]规则快照JSON',
    `raw_row_count`           INT             NOT NULL DEFAULT 0 COMMENT '原始查询行数',
    `final_row_count`         INT             NOT NULL DEFAULT 0 COMMENT '加工后导出行数',
    `file_format`             VARCHAR(16)     NOT NULL DEFAULT 'XLSX' COMMENT '文件格式：XLSX/CSV',
    `file_path`               VARCHAR(512)             DEFAULT NULL COMMENT '受控目录文件路径（过期清理后置空）',
    `file_size`               BIGINT          NOT NULL DEFAULT 0 COMMENT '文件字节数',
    `file_sha256`             CHAR(64)                 DEFAULT NULL COMMENT '导出文件SHA-256指纹',
    `release_status`          VARCHAR(32)     NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT '释放状态：PENDING_REVIEW/RELEASED/EXPIRED',
    `expire_time`             DATETIME                 DEFAULT NULL COMMENT '文件到期时间',
    `download_count`          INT             NOT NULL DEFAULT 0 COMMENT '已下载次数',
    `max_downloads`           INT             NOT NULL DEFAULT 5 COMMENT '最大允许下载次数',
    `sensitive_warnings_json` TEXT                     DEFAULT NULL COMMENT '敏感列探测告警JSON',
    `exempt_reason`           VARCHAR(1000)            DEFAULT NULL COMMENT '敏感漏脱敏豁免理由',
    `exempt_operator_id`      BIGINT UNSIGNED          DEFAULT NULL COMMENT '豁免确认人ID',
    `exempt_time`             DATETIME                 DEFAULT NULL COMMENT '豁免确认时间',
    `job_status`              VARCHAR(16)     NOT NULL DEFAULT 'QUEUED' COMMENT '异步任务状态：QUEUED/RUNNING/SUCCESS/FAILED',
    `progress_pct`            INT             NOT NULL DEFAULT 0 COMMENT '进度百分比 0-100',
    `stage_msg`               VARCHAR(255)             DEFAULT NULL COMMENT '当前阶段提示',
    `error_msg`               VARCHAR(1024)            DEFAULT NULL COMMENT '失败原因',
    `duration_ms`             BIGINT          NOT NULL DEFAULT 0 COMMENT '总耗时(毫秒)',
    `create_time`             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`                 TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`                 INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_request_id` (`request_id`),
    KEY `idx_task_id` (`task_id`),
    KEY `idx_ds_time` (`datasource_id`, `create_time`),
    KEY `idx_release_expire` (`release_status`, `expire_time`),
    KEY `idx_operator_id` (`operator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='导出交付与归档记录表';

-- 32. 归档前100行脱敏预览快照表
CREATE TABLE IF NOT EXISTS `archive_preview_snapshot` (
    `id`                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `export_record_id`   BIGINT UNSIGNED NOT NULL COMMENT '关联导出记录ID',
    `columns_json`       TEXT            NOT NULL COMMENT '列定义JSON（含originColumn/type/masked）',
    `rows_json`          LONGTEXT        NOT NULL COMMENT '前100行数据JSON数组',
    `row_count`          INT             NOT NULL DEFAULT 0 COMMENT '快照行数（<=100）',
    `is_sensitive_plain` TINYINT         NOT NULL DEFAULT 0 COMMENT '是否含敏感明文（需二次审计查看）',
    `create_time`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`            TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`            INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_export_record_id` (`export_record_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='归档前100行预览快照表';

-- 33. 导出文件下载审计日志表
CREATE TABLE IF NOT EXISTS `data_download_log` (
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `export_record_id` BIGINT UNSIGNED NOT NULL COMMENT '关联导出记录ID',
    `downloader_id`    BIGINT UNSIGNED NOT NULL COMMENT '下载人ID',
    `download_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下载时间',
    `client_ip`        VARCHAR(64)              DEFAULT NULL COMMENT '客户端IP',
    `file_sha256`      CHAR(64)                 DEFAULT NULL COMMENT '当时文件指纹',
    `result`           VARCHAR(16)     NOT NULL COMMENT '结果：SUCCESS/DENIED',
    `deny_reason`      VARCHAR(255)             DEFAULT NULL COMMENT '拒绝原因',
    `create_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`          TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`          INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_export_record` (`export_record_id`, `download_time`),
    KEY `idx_downloader` (`downloader_id`, `download_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='导出文件下载审计日志表';

-- 34. 系统品牌与全局参数配置表
CREATE TABLE IF NOT EXISTS `sys_config` (
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `config_key`   VARCHAR(64)     NOT NULL COMMENT '配置键（唯一）',
    `config_value` VARCHAR(1024)   NOT NULL DEFAULT '' COMMENT '配置值',
    `remark`       VARCHAR(255)             DEFAULT NULL COMMENT '配置说明',
    `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`      TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除',
    `version`      INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统品牌与全局参数配置表';

SET FOREIGN_KEY_CHECKS = 1;
