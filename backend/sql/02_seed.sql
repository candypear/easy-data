-- ============================================================================
-- Easy Data 医院数据中心平台 - 初始化种子数据脚本（可幂等重复执行）
-- 包含：根科室与典型医院组织树、6 大内置角色、内置超管/演示账号、完整菜单与按钮权限树、内置锁定字典
-- 默认初始密码：
--   admin    / Admin@2026
--   operator / Operator@2026
--   exporter / EasyData@2026
--   applicant / EasyData@2026
--   auditor  / EasyData@2026
-- 生产部署后请立即通过环境变量或个人中心修改超管密码！
-- ============================================================================

USE `easy_data`;
SET NAMES utf8mb4;

-- ============================================================================
-- 1. 科室/组织架构（根科室 + 信息中心 + 临床/医技/行政科室）
-- ============================================================================
INSERT IGNORE INTO `sys_dept` (`id`, `parent_id`, `ancestors`, `code`, `name`, `dept_type`, `leader_id`, `phone`, `sort_no`, `status`, `remark`) VALUES
(1, 0, '0',       'HQ_001',    '中心医院总部', 'HOSPITAL', 1, '021-88001000', 1, 1, '院区顶层根节点'),
(2, 1, '0,1',     'CLINIC_01', '临床医疗中心', 'CENTER',   3, '021-88001010', 1, 1, '临床业务总管中心'),
(3, 2, '0,1,2',   'CARDIO_01', '心血管内科',   'CLINICAL', 4, '021-88001011', 1, 1, '临床重点科室'),
(4, 2, '0,1,2',   'NEURO_01',  '神经外科',     'CLINICAL', NULL, '021-88001012', 2, 1, '临床外科科室'),
(5, 1, '0,1',     'TECH_01',   '医技检验中心', 'CENTER',   NULL, '021-88001020', 2, 1, '医技与检验中心'),
(6, 5, '0,1,5',   'IMG_01',    '医学影像科',   'TECH',     NULL, '021-88001021', 1, 1, '影像诊断科'),
(7, 5, '0,1,5',   'LAB_01',    '临床检验科',   'TECH',     NULL, '021-88001022', 2, 1, '检验科'),
(8, 1, '0,1',     'ADMIN_01',  '行政职能中心', 'CENTER',   NULL, '021-88001030', 3, 1, '行政与职能管理中心'),
(9, 8, '0,1,8',   'INFO_01',   '信息中心',     'ADMIN',    2, '021-88001031', 1, 1, '医院信息科/数据中心'),
(10, 8, '0,1,8',  'AUDIT_01',  '医务与审计科', 'ADMIN',    5, '021-88001032', 2, 1, '数据合规与安全审计科');

-- ============================================================================
-- 2. 内置角色（6 大平台核心角色）
-- ============================================================================
INSERT IGNORE INTO `sys_role` (`id`, `code`, `name`, `data_scope`, `sort_no`, `is_builtin`, `status`, `remark`) VALUES
(1, 'SUPER_ADMIN',   '超级管理员', 'all',          1, 1, 1, '拥有平台全量功能与数据权限，禁止删除或停用'),
(2, 'DEPT_LEADER',   '科室负责人', 'dept_and_sub', 2, 1, 1, '负责本科室及下级科室提数审批与数据监管'),
(3, 'APPROVER',      '职能审批员', 'dept',         3, 1, 1, '医务处/信息科/科研处审批人员'),
(4, 'DATA_EXPORTER', '数据导出员', 'self',         4, 1, 1, '信息中心提数工程师，认领导出任务与使用SQL工作台'),
(5, 'APPLICANT',     '普通申请人', 'self',         5, 1, 1, '院内医生/科研/行政人员，发起提数申请与下载本人交付文件'),
(6, 'AUDITOR',       '安全审计员', 'all',          6, 1, 1, '全院只读审计权限，查看归档记录、SQL拦截与下载审计日志');

-- ============================================================================
-- 3. 内置超管与默认协作账号
-- ============================================================================
INSERT IGNORE INTO `sys_user` (`id`, `username`, `password`, `real_name`, `dept_id`, `phone`, `email`, `avatar`, `token_version`, `is_builtin`, `status`, `remark`) VALUES
(1, 'admin',     '$2a$10$6mMKh6jRkgYTDP6Cr6GT.eg9jYsJdeF5VZ5omO2OiHbJrCO.9nF7K', '陈明远', 1,  '13800138001', 'admin@easydata.hosp',     '', 1, 1, 1, '内置超级管理员'),
(2, 'operator',  '$2a$10$h3cUjjTGlwXkZAIt0jjSUOr8X/ZUkIqHKSduayBFvHxKvWlThe0Li', '陈静',   9,  '13700132290', 'operator@easydata.hosp',  '', 1, 0, 1, '信息中心数据导出员/运维'),
(3, 'leader',    '$2a$10$dBIfQyrcFPL3AaxuXX1/Tua5DDKSGZki8tBVu6fjh9leBsvzI9wPi', '林志强', 2,  '13800138810', 'leader@easydata.hosp',    '', 1, 0, 1, '临床医疗中心负责人'),
(4, 'applicant', '$2a$10$dBIfQyrcFPL3AaxuXX1/Tua5DDKSGZki8tBVu6fjh9leBsvzI9wPi', '张伟',   3,  '13800138021', 'applicant@easydata.hosp', '', 1, 0, 1, '心血管内科提数申请人'),
(5, 'auditor',   '$2a$10$dBIfQyrcFPL3AaxuXX1/Tua5DDKSGZki8tBVu6fjh9leBsvzI9wPi', '周晓清', 10, '13900138820', 'auditor@easydata.hosp',   '', 1, 0, 1, '安全合规审计员');

INSERT IGNORE INTO `sys_user_role` (`id`, `user_id`, `role_id`) VALUES
(1, 1, 1),
(2, 2, 4),
(3, 3, 2),
(4, 3, 3),
(5, 4, 5),
(6, 5, 6);

-- ============================================================================
-- 4. 菜单与按钮权限树（严格对齐 docs/prd.md 第 3.7 节 + 第六节 + frontend/ 路由）
-- ============================================================================
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `menu_type`, `title`, `i18n_key`, `path`, `component`, `icon`, `permission`, `sort_no`, `visible`, `keep_alive`, `status`) VALUES
-- 一级：工作台
(1,   0,  'MENU', '工作台',       'menu.dashboard',   '/dashboard',             'views/dashboard/index.vue',             'LayoutDashboard', NULL, 1, 1, 1, 1),

-- 一级目录：提数审批
(10,  0,  'DIR',  '提数审批',     NULL,               '/request',               'Layout',                                'FileCheck2',      NULL, 2, 1, 1, 1),
(11,  10, 'MENU', '我的申请',     NULL,               '/request/my',            'views/request/my/index.vue',            'FilePlus2',       'request:apply:list', 1, 1, 1, 1),
(12,  10, 'MENU', '审批待办',     NULL,               '/request/todo',          'views/request/todo/index.vue',          'ClipboardCheck',  'workflow:task:approve', 2, 1, 1, 1),

-- 一级目录：数据导出
(20,  0,  'DIR',  '数据导出',     NULL,               '/export',                'Layout',                                'DatabaseZap',     NULL, 3, 1, 1, 1),
(21,  20, 'MENU', '导出任务池',   NULL,               '/export/tasks',          'views/export/tasks/index.vue',          'Inbox',           'export:task:list', 1, 1, 1, 1),
(22,  20, 'MENU', 'SQL 工作台',   NULL,               '/export/workbench',      'views/export/workbench/index.vue',      'Terminal',        'workbench:sql:access', 2, 1, 0, 1),

-- 一级菜单：归档查询记录
(30,  0,  'MENU', '归档查询记录', NULL,               '/archive/records',       'views/archive/records/index.vue',       'Archive',         'archive:record:list', 4, 1, 1, 1),

-- 一级目录：数据治理
(40,  0,  'DIR',  '数据治理',     NULL,               '/governance',            'Layout',                                'ServerCog',       NULL, 5, 1, 1, 1),
(41,  40, 'MENU', '数据源管理',   NULL,               '/datasource/list',       'views/datasource/list/index.vue',       'Database',        'datasource:source:list', 1, 1, 1, 1),
(42,  40, 'MENU', 'JDBC 驱动管理', NULL,              '/datasource/drivers',    'views/datasource/drivers/index.vue',    'HardDriveUpload', 'datasource:driver:list', 2, 1, 1, 1),
(43,  40, 'MENU', '审批流配置',   NULL,               '/workflow/definitions',  'views/workflow/definitions/index.vue',  'GitBranch',       'workflow:def:list', 3, 1, 1, 1),

-- 一级菜单：审计安全
(50,  0,  'MENU', '审计日志',     NULL,               '/audit/logs',            'views/audit/logs/index.vue',            'ShieldAlert',     'audit:log:list', 6, 1, 1, 1),

-- 一级目录：系统管理（复用前端模板黄金模块）
(60,  0,  'DIR',  '系统管理',     'menu.system',      '/system',                'Layout',                                'Settings',        NULL, 7, 1, 1, 1),
(61,  60, 'MENU', '用户管理',     'menu.user',        '/system/user',           'views/system/user/index.vue',           'User',            'system:user:list', 1, 1, 1, 1),
(62,  60, 'MENU', '科室管理',     'menu.dept',        '/system/dept',           'views/system/dept/index.vue',           'Network',         'system:dept:list', 2, 1, 1, 1),
(63,  60, 'MENU', '角色管理',     'menu.role',        '/system/role',           'views/system/role/index.vue',           'ShieldCheck',     'system:role:list', 3, 1, 1, 1),
(64,  60, 'MENU', '菜单管理',     'menu.menu',        '/system/menu',           'views/system/menu/index.vue',           'LayoutGrid',      'system:menu:list', 4, 1, 1, 1),
(65,  60, 'MENU', '字典管理',     'menu.dict',        '/system/dict',           'views/system/dict/index.vue',           'BookOpen',        'system:dict:list', 5, 1, 1, 1),

-- 一级菜单：消息中心
(70,  0,  'MENU', '消息中心',     'menu.message',     '/message',               'views/message/index.vue',               'Bell',            'system:message:list', 8, 1, 1, 1),

-- -------------------- 按钮权限码 --------------------
-- 我的申请按钮 (parent_id = 11)
(1101, 11, 'BUTTON', '查询申请', NULL, NULL, NULL, NULL, 'request:apply:list',     1, 1, 0, 1),
(1102, 11, 'BUTTON', '发起申请', NULL, NULL, NULL, NULL, 'request:apply:add',      2, 1, 0, 1),
(1103, 11, 'BUTTON', '编辑草稿', NULL, NULL, NULL, NULL, 'request:apply:edit',     3, 1, 0, 1),
(1104, 11, 'BUTTON', '提交申请', NULL, NULL, NULL, NULL, 'request:apply:submit',   4, 1, 0, 1),
(1105, 11, 'BUTTON', '撤回申请', NULL, NULL, NULL, NULL, 'request:apply:withdraw', 5, 1, 0, 1),
(1106, 11, 'BUTTON', '删除草稿', NULL, NULL, NULL, NULL, 'request:apply:delete',   6, 1, 0, 1),
(1107, 11, 'BUTTON', '查看详情', NULL, NULL, NULL, NULL, 'request:apply:view',     7, 1, 0, 1),

-- 审批待办按钮 (parent_id = 12)
(1201, 12, 'BUTTON', '审批通过/驳回', NULL, NULL, NULL, NULL, 'workflow:task:approve',  1, 1, 0, 1),
(1202, 12, 'BUTTON', '审批转交',      NULL, NULL, NULL, NULL, 'workflow:task:transfer', 2, 1, 0, 1),
(1203, 12, 'BUTTON', '审批加签',      NULL, NULL, NULL, NULL, 'workflow:task:addsign',  3, 1, 0, 1),
(1204, 12, 'BUTTON', '退回指定节点',  NULL, NULL, NULL, NULL, 'workflow:task:return',   4, 1, 0, 1),

-- 导出任务池按钮 (parent_id = 21)
(2101, 21, 'BUTTON', '查看任务池', NULL, NULL, NULL, NULL, 'export:task:list',     1, 1, 0, 1),
(2102, 21, 'BUTTON', '认领任务',   NULL, NULL, NULL, NULL, 'export:task:claim',    2, 1, 0, 1),
(2103, 21, 'BUTTON', '释放任务',   NULL, NULL, NULL, NULL, 'export:task:release',  3, 1, 0, 1),
(2104, 21, 'BUTTON', '转派任务',   NULL, NULL, NULL, NULL, 'export:task:transfer', 4, 1, 0, 1),
(2105, 21, 'BUTTON', '执行加工导出', NULL, NULL, NULL, NULL, 'export:task:execute', 5, 1, 0, 1),
(2106, 21, 'BUTTON', '交付结果',   NULL, NULL, NULL, NULL, 'export:task:deliver',  6, 1, 0, 1),
(2107, 21, 'BUTTON', '手动归档',   NULL, NULL, NULL, NULL, 'export:task:archive',  7, 1, 0, 1),

-- SQL 工作台按钮 (parent_id = 22)
(2201, 22, 'BUTTON', '进入工作台', NULL, NULL, NULL, NULL, 'workbench:sql:access',  1, 1, 0, 1),
(2202, 22, 'BUTTON', '执行查询',   NULL, NULL, NULL, NULL, 'workbench:sql:execute', 2, 1, 0, 1),
(2203, 22, 'BUTTON', '取消查询',   NULL, NULL, NULL, NULL, 'workbench:sql:cancel',  3, 1, 0, 1),

-- 归档查询记录按钮 (parent_id = 30)
(3001, 30, 'BUTTON', '查询归档',       NULL, NULL, NULL, NULL, 'archive:record:list',           1, 1, 0, 1),
(3002, 30, 'BUTTON', '查看归档详情',   NULL, NULL, NULL, NULL, 'archive:record:view',           2, 1, 0, 1),
(3003, 30, 'BUTTON', '预览脱敏快照',   NULL, NULL, NULL, NULL, 'archive:record:preview',        3, 1, 0, 1),
(3004, 30, 'BUTTON', '下载导出文件',   NULL, NULL, NULL, NULL, 'archive:record:download',       4, 1, 0, 1),
(3005, 30, 'BUTTON', '审计查看敏感明文', NULL, NULL, NULL, NULL, 'archive:record:view_sensitive', 5, 1, 0, 1),

-- 数据源管理按钮 (parent_id = 41)
(4101, 41, 'BUTTON', '查询数据源', NULL, NULL, NULL, NULL, 'datasource:source:list',   1, 1, 0, 1),
(4102, 41, 'BUTTON', '新增数据源', NULL, NULL, NULL, NULL, 'datasource:source:add',    2, 1, 0, 1),
(4103, 41, 'BUTTON', '编辑数据源', NULL, NULL, NULL, NULL, 'datasource:source:edit',   3, 1, 0, 1),
(4104, 41, 'BUTTON', '测试连通',   NULL, NULL, NULL, NULL, 'datasource:source:test',   4, 1, 0, 1),
(4105, 41, 'BUTTON', '同步元数据', NULL, NULL, NULL, NULL, 'datasource:source:sync',   5, 1, 0, 1),
(4106, 41, 'BUTTON', '数据源授权', NULL, NULL, NULL, NULL, 'datasource:source:grant',  6, 1, 0, 1),
(4107, 41, 'BUTTON', '删除数据源', NULL, NULL, NULL, NULL, 'datasource:source:delete', 7, 1, 0, 1),

-- JDBC 驱动管理按钮 (parent_id = 42)
(4201, 42, 'BUTTON', '查询驱动', NULL, NULL, NULL, NULL, 'datasource:driver:list',   1, 1, 0, 1),
(4202, 42, 'BUTTON', '上传驱动', NULL, NULL, NULL, NULL, 'datasource:driver:upload', 2, 1, 0, 1),
(4203, 42, 'BUTTON', '编辑驱动', NULL, NULL, NULL, NULL, 'datasource:driver:edit',   3, 1, 0, 1),
(4204, 42, 'BUTTON', '删除驱动', NULL, NULL, NULL, NULL, 'datasource:driver:delete', 4, 1, 0, 1),

-- 审批流配置按钮 (parent_id = 43)
(4301, 43, 'BUTTON', '查询流程', NULL, NULL, NULL, NULL, 'workflow:def:list',    1, 1, 0, 1),
(4302, 43, 'BUTTON', '新建流程', NULL, NULL, NULL, NULL, 'workflow:def:add',     2, 1, 0, 1),
(4303, 43, 'BUTTON', '设计编辑', NULL, NULL, NULL, NULL, 'workflow:def:edit',    3, 1, 0, 1),
(4304, 43, 'BUTTON', '发布流程', NULL, NULL, NULL, NULL, 'workflow:def:publish', 4, 1, 0, 1),
(4305, 43, 'BUTTON', '删除流程', NULL, NULL, NULL, NULL, 'workflow:def:delete',  5, 1, 0, 1),

-- 审计日志按钮 (parent_id = 50)
(5001, 50, 'BUTTON', '查询审计日志', NULL, NULL, NULL, NULL, 'audit:log:list',   1, 1, 0, 1),
(5002, 50, 'BUTTON', '导出审计日志', NULL, NULL, NULL, NULL, 'audit:log:export', 2, 1, 0, 1),

-- 用户管理按钮 (parent_id = 61)
(6101, 61, 'BUTTON', '查询用户', NULL, NULL, NULL, NULL, 'system:user:list',   1, 1, 0, 1),
(6102, 61, 'BUTTON', '新增用户', NULL, NULL, NULL, NULL, 'system:user:add',    2, 1, 0, 1),
(6103, 61, 'BUTTON', '编辑用户', NULL, NULL, NULL, NULL, 'system:user:edit',   3, 1, 0, 1),
(6104, 61, 'BUTTON', '删除用户', NULL, NULL, NULL, NULL, 'system:user:delete', 4, 1, 0, 1),
(6105, 61, 'BUTTON', '导入用户', NULL, NULL, NULL, NULL, 'system:user:import', 5, 1, 0, 1),
(6106, 61, 'BUTTON', '导出用户', NULL, NULL, NULL, NULL, 'system:user:export', 6, 1, 0, 1),

-- 科室管理按钮 (parent_id = 62)
(6201, 62, 'BUTTON', '查询科室', NULL, NULL, NULL, NULL, 'system:dept:list',   1, 1, 0, 1),
(6202, 62, 'BUTTON', '新增科室', NULL, NULL, NULL, NULL, 'system:dept:add',    2, 1, 0, 1),
(6203, 62, 'BUTTON', '编辑科室', NULL, NULL, NULL, NULL, 'system:dept:edit',   3, 1, 0, 1),
(6204, 62, 'BUTTON', '删除科室', NULL, NULL, NULL, NULL, 'system:dept:delete', 4, 1, 0, 1),
(6205, 62, 'BUTTON', '导入科室', NULL, NULL, NULL, NULL, 'system:dept:import', 5, 1, 0, 1),
(6206, 62, 'BUTTON', '导出科室', NULL, NULL, NULL, NULL, 'system:dept:export', 6, 1, 0, 1),

-- 角色管理按钮 (parent_id = 63)
(6301, 63, 'BUTTON', '查询角色', NULL, NULL, NULL, NULL, 'system:role:list',   1, 1, 0, 1),
(6302, 63, 'BUTTON', '新增角色', NULL, NULL, NULL, NULL, 'system:role:add',    2, 1, 0, 1),
(6303, 63, 'BUTTON', '编辑角色', NULL, NULL, NULL, NULL, 'system:role:edit',   3, 1, 0, 1),
(6304, 63, 'BUTTON', '分配权限', NULL, NULL, NULL, NULL, 'system:role:grant',  4, 1, 0, 1),
(6305, 63, 'BUTTON', '删除角色', NULL, NULL, NULL, NULL, 'system:role:delete', 5, 1, 0, 1),

-- 菜单管理按钮 (parent_id = 64)
(6401, 64, 'BUTTON', '查询菜单', NULL, NULL, NULL, NULL, 'system:menu:list',   1, 1, 0, 1),
(6402, 64, 'BUTTON', '新增菜单', NULL, NULL, NULL, NULL, 'system:menu:add',    2, 1, 0, 1),
(6403, 64, 'BUTTON', '编辑菜单', NULL, NULL, NULL, NULL, 'system:menu:edit',   3, 1, 0, 1),
(6404, 64, 'BUTTON', '删除菜单', NULL, NULL, NULL, NULL, 'system:menu:delete', 4, 1, 0, 1),

-- 字典管理按钮 (parent_id = 65)
(6501, 65, 'BUTTON', '查询字典', NULL, NULL, NULL, NULL, 'system:dict:list',   1, 1, 0, 1),
(6502, 65, 'BUTTON', '新增字典', NULL, NULL, NULL, NULL, 'system:dict:add',    2, 1, 0, 1),
(6503, 65, 'BUTTON', '编辑字典', NULL, NULL, NULL, NULL, 'system:dict:edit',   3, 1, 0, 1),
(6504, 65, 'BUTTON', '删除字典', NULL, NULL, NULL, NULL, 'system:dict:delete', 4, 1, 0, 1),

-- 消息中心按钮 (parent_id = 70)
(7001, 70, 'BUTTON', '查看消息管理', NULL, NULL, NULL, NULL, 'system:message:list',     1, 1, 0, 1),
(7002, 70, 'BUTTON', '发布消息',     NULL, NULL, NULL, NULL, 'system:message:add',      2, 1, 0, 1),
(7003, 70, 'BUTTON', '撤回消息',     NULL, NULL, NULL, NULL, 'system:message:edit',     3, 1, 0, 1),
(7004, 70, 'BUTTON', '删除消息',     NULL, NULL, NULL, NULL, 'system:message:delete',   4, 1, 0, 1),
(7005, 70, 'BUTTON', '发布公告',     NULL, NULL, NULL, NULL, 'system:message:publish',  5, 1, 0, 1),
(7006, 70, 'BUTTON', '撤回公告',     NULL, NULL, NULL, NULL, 'system:message:withdraw', 6, 1, 0, 1),

-- 系统品牌配置按钮 (parent_id = 60)
(6001, 60, 'BUTTON', '修改系统名称与Logo', NULL, NULL, NULL, NULL, 'system:config:edit', 99, 1, 0, 1);

-- ============================================================================
-- 5. 角色菜单关联初始化（按 (role_id, menu_id) 幂等防重）
-- ============================================================================
-- SUPER_ADMIN (role_id = 1) 授予全部菜单与按钮
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT 1, m.`id`
FROM `sys_menu` m
WHERE m.`deleted` = 0
  AND NOT EXISTS (
      SELECT 1 FROM `sys_role_menu` rm WHERE rm.`role_id` = 1 AND rm.`menu_id` = m.`id` AND rm.`deleted` = 0
  );

-- DEPT_LEADER (role_id = 2) & APPROVER (role_id = 3)：工作台 + 提数审批 + 归档查看 + 消息中心
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT t.`role_id`, t.`menu_id`
FROM (
    SELECT 2 AS `role_id`, 1 AS `menu_id` UNION ALL SELECT 2, 10 UNION ALL SELECT 2, 11 UNION ALL SELECT 2, 12 UNION ALL SELECT 2, 30 UNION ALL SELECT 2, 70
    UNION ALL SELECT 2, 1101 UNION ALL SELECT 2, 1102 UNION ALL SELECT 2, 1103 UNION ALL SELECT 2, 1104 UNION ALL SELECT 2, 1105 UNION ALL SELECT 2, 1106 UNION ALL SELECT 2, 1107
    UNION ALL SELECT 2, 1201 UNION ALL SELECT 2, 1202 UNION ALL SELECT 2, 1203 UNION ALL SELECT 2, 1204
    UNION ALL SELECT 2, 3001 UNION ALL SELECT 2, 3002 UNION ALL SELECT 2, 3003 UNION ALL SELECT 2, 3004
    UNION ALL SELECT 3, 1 UNION ALL SELECT 3, 10 UNION ALL SELECT 3, 11 UNION ALL SELECT 3, 12 UNION ALL SELECT 3, 30 UNION ALL SELECT 3, 70
    UNION ALL SELECT 3, 1101 UNION ALL SELECT 3, 1102 UNION ALL SELECT 3, 1103 UNION ALL SELECT 3, 1104 UNION ALL SELECT 3, 1105 UNION ALL SELECT 3, 1106 UNION ALL SELECT 3, 1107
    UNION ALL SELECT 3, 1201 UNION ALL SELECT 3, 1202 UNION ALL SELECT 3, 1203 UNION ALL SELECT 3, 1204
    UNION ALL SELECT 3, 3001 UNION ALL SELECT 3, 3002 UNION ALL SELECT 3, 3003
    UNION ALL SELECT 4, 1 UNION ALL SELECT 4, 10 UNION ALL SELECT 4, 11 UNION ALL SELECT 4, 20 UNION ALL SELECT 4, 21 UNION ALL SELECT 4, 22 UNION ALL SELECT 4, 30 UNION ALL SELECT 4, 70
    UNION ALL SELECT 4, 1101 UNION ALL SELECT 4, 1102 UNION ALL SELECT 4, 1103 UNION ALL SELECT 4, 1104 UNION ALL SELECT 4, 1105 UNION ALL SELECT 4, 1106 UNION ALL SELECT 4, 1107
    UNION ALL SELECT 4, 2101 UNION ALL SELECT 4, 2102 UNION ALL SELECT 4, 2103 UNION ALL SELECT 4, 2104 UNION ALL SELECT 4, 2105 UNION ALL SELECT 4, 2106 UNION ALL SELECT 4, 2107
    UNION ALL SELECT 4, 2201 UNION ALL SELECT 4, 2202 UNION ALL SELECT 4, 2203
    UNION ALL SELECT 4, 3001 UNION ALL SELECT 4, 3002 UNION ALL SELECT 4, 3003 UNION ALL SELECT 4, 3004
    UNION ALL SELECT 5, 1 UNION ALL SELECT 5, 10 UNION ALL SELECT 5, 11 UNION ALL SELECT 5, 30 UNION ALL SELECT 5, 70
    UNION ALL SELECT 5, 1101 UNION ALL SELECT 5, 1102 UNION ALL SELECT 5, 1103 UNION ALL SELECT 5, 1104 UNION ALL SELECT 5, 1105 UNION ALL SELECT 5, 1106 UNION ALL SELECT 5, 1107
    UNION ALL SELECT 5, 3001 UNION ALL SELECT 5, 3002 UNION ALL SELECT 5, 3003 UNION ALL SELECT 5, 3004
    UNION ALL SELECT 6, 1 UNION ALL SELECT 6, 30 UNION ALL SELECT 6, 50 UNION ALL SELECT 6, 70
    UNION ALL SELECT 6, 3001 UNION ALL SELECT 6, 3002 UNION ALL SELECT 6, 3003 UNION ALL SELECT 6, 3004 UNION ALL SELECT 6, 3005
    UNION ALL SELECT 6, 5001 UNION ALL SELECT 6, 5002
) t
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_role_menu` rm WHERE rm.`role_id` = t.`role_id` AND rm.`menu_id` = t.`menu_id` AND rm.`deleted` = 0
);

-- ============================================================================
-- 6. 内置锁定字典类型与字典项
-- ============================================================================
INSERT IGNORE INTO `sys_dict_type` (`id`, `code`, `name`, `is_builtin`, `status`, `remark`) VALUES
(1,  'sys_user_status',     '用户状态',       1, 1, '用于用户账号的可用状态标识'),
(2,  'dept_type',           '科室类型',       1, 1, '医院组织架构节点类型'),
(3,  'sys_notice_type',     '消息类型',       1, 1, '消息中心与铃铛通知分类'),
(4,  'sys_data_scope',      '数据权限范围',   1, 1, '角色行级数据权限 5 档范围'),
(5,  'sys_common_status',   '通用启停状态',   1, 1, '通用启用/停用状态字典'),
(6,  'req_purpose_type',    '提数用途分类',   1, 1, '数据查询申请用途分类'),
(7,  'req_sensitive_level', '敏感数据级别',   1, 1, '数据交付敏感脱敏级别'),
(8,  'req_status',          '提数工单状态',   1, 1, '提数申请全生命周期状态'),
(9,  'ds_env_tag',          '数据源环境标签', 1, 1, '业务库环境隔离标识'),
(10, 'ds_db_type',          '数据库方言类型', 1, 1, '支持的业务库 JDBC 方言'),
(11, 'ds_meta_sync_mode',   '元数据同步模式', 1, 1, '分层懒加载同步策略'),
(12, 'mask_preset',         '医疗脱敏预设',   1, 1, '二次加工 MASK 算子内置预设规则');

INSERT IGNORE INTO `sys_dict_item` (`id`, `dict_code`, `label`, `value`, `tone`, `sort_no`, `status`, `remark`) VALUES
-- sys_user_status
(101, 'sys_user_status', '正常', '1', 'success', 1, 1, '账号可正常登录使用'),
(102, 'sys_user_status', '停用', '0', 'default', 2, 1, '管理员手动禁用账号'),

-- dept_type
(201, 'dept_type', '医院总部', 'HOSPITAL', 'info',    1, 1, '医院顶层机构'),
(202, 'dept_type', '中心部门', 'CENTER',   'info',    2, 1, '一级医疗/行政中心'),
(203, 'dept_type', '临床科室', 'CLINICAL', 'success', 3, 1, '临床医疗科室'),
(204, 'dept_type', '医技科室', 'TECH',     'warning', 4, 1, '医技检验与影像科室'),
(205, 'dept_type', '行政职能', 'ADMIN',    'default', 5, 1, '信息/医务/财务等职能科室'),

-- sys_notice_type
(301, 'sys_notice_type', '系统公告', 'announcement', 'info',    1, 1, '全院系统公告'),
(302, 'sys_notice_type', '待办提醒', 'todo',         'warning', 2, 1, '审批与导出待办提醒'),
(303, 'sys_notice_type', '业务通知', 'notice',       'success', 3, 1, '工单交付与流转通知'),

-- sys_data_scope
(401, 'sys_data_scope', '全部数据',     'all',          'info',    1, 1, '查看全院数据'),
(402, 'sys_data_scope', '本科室及以下', 'dept_and_sub', 'success', 2, 1, '本科室及下级子科室'),
(403, 'sys_data_scope', '仅本科室',     'dept',         'warning', 3, 1, '仅本科室数据'),
(404, 'sys_data_scope', '仅本人',       'self',         'default', 4, 1, '仅本人发起/经办数据'),
(405, 'sys_data_scope', '自定义科室',   'custom',       'info',    5, 1, '指定科室集合'),

-- sys_common_status
(501, 'sys_common_status', '启用', '1', 'success', 1, 1, NULL),
(502, 'sys_common_status', '停用', '0', 'default', 2, 1, NULL),

-- req_purpose_type
(601, 'req_purpose_type', '科研统计', 'RESEARCH',     'info',    1, 1, '临床科研课题与论文统计'),
(602, 'req_purpose_type', '院内运营', 'OPERATION',    'success', 2, 1, '院内绩效与运营分析'),
(603, 'req_purpose_type', '医保上报', 'MEDICAL_INS',  'warning', 3, 1, '医保局/卫健委合规上报'),
(604, 'req_purpose_type', '临床质控', 'QUALITY_CTRL', 'info',    4, 1, '医疗质量安全指标核查'),
(605, 'req_purpose_type', '其他用途', 'OTHER',        'default', 5, 1, '其他合规数据提取'),

-- req_sensitive_level
(701, 'req_sensitive_level', '不含敏感信息', 'NONE',   'success', 1, 1, '纯统计聚合，无患者隐私'),
(702, 'req_sensitive_level', '脱敏后交付',   'MASKED', 'warning', 2, 1, '含敏感字段但须脱敏处理'),
(703, 'req_sensitive_level', '明文敏感交付', 'PLAIN',  'error',   3, 1, '需伦理批件与强审批'),

-- req_status
(801, 'req_status', '草稿',     'DRAFT',         'default', 1,  1, NULL),
(802, 'req_status', '审批中',   'APPROVING',     'info',    2,  1, NULL),
(803, 'req_status', '已退回',   'RETURNED',      'warning', 3,  1, NULL),
(804, 'req_status', '已驳回',   'REJECTED',      'error',   4,  1, NULL),
(805, 'req_status', '已撤回',   'WITHDRAWN',     'default', 5,  1, NULL),
(806, 'req_status', '待导出',   'WAIT_EXPORT',   'warning', 6,  1, NULL),
(807, 'req_status', '导出中',   'EXPORTING',     'info',    7,  1, NULL),
(808, 'req_status', '导出失败', 'EXPORT_FAILED', 'error',   8,  1, NULL),
(809, 'req_status', '待下载',   'WAIT_DOWNLOAD', 'success', 9,  1, NULL),
(810, 'req_status', '已完成',   'COMPLETED',     'success', 10, 1, NULL),
(811, 'req_status', '已归档',   'ARCHIVED',      'info',    11, 1, NULL),
(812, 'req_status', '已过期',   'EXPIRED',       'default', 12, 1, NULL),

-- ds_env_tag
(901, 'ds_env_tag', '生产只读备库', 'PROD_REPLICA', 'error',   1, 1, '高敏只读备库'),
(902, 'ds_env_tag', '报表分析库',   'REPORT',       'info',    2, 1, '院内报表库'),
(903, 'ds_env_tag', '数据仓库',     'DW',           'success', 3, 1, '数仓/数据集市'),
(904, 'ds_env_tag', '测试环境库',   'TEST',         'warning', 4, 1, '测试验证库'),

-- ds_db_type
(1001, 'ds_db_type', 'InterSystems Caché', 'CACHE',      'info',    1, 1, '支持 Caché 2016.2 箭头语法与 %Dictionary 回退'),
(1002, 'ds_db_type', 'MySQL',              'MYSQL',      'success', 2, 1, 'MySQL 5.7 / 8.x'),
(1003, 'ds_db_type', 'PostgreSQL',         'POSTGRESQL', 'info',    3, 1, 'PostgreSQL 12+'),
(1004, 'ds_db_type', 'Oracle',             'ORACLE',     'warning', 4, 1, 'Oracle 11g / 19c'),
(1005, 'ds_db_type', 'SQL Server',         'SQLSERVER',  'default', 5, 1, 'SQL Server 2016+'),

-- ds_meta_sync_mode
(1101, 'ds_meta_sync_mode', '懒加载表索引（推荐）', 'LAZY_INDEX', 'success', 1, 1, '仅同步表名，展开表时懒抓字段'),
(1102, 'ds_meta_sync_mode', '纯按需实时搜索',       'ON_DEMAND',  'warning', 2, 1, '适用于数万张表超大库'),
(1103, 'ds_meta_sync_mode', '全量表与字段同步',     'FULL',       'info',    3, 1, '小库一次性同步表与字段'),

-- mask_preset
(1201, 'mask_preset', '患者姓名',         'PATIENT_NAME',   'warning', 1, 1, '保留首字，其余掩码'),
(1202, 'mask_preset', '身份证号',         'ID_CARD',        'error',   2, 1, '保留前3后4位'),
(1203, 'mask_preset', '手机号',           'MOBILE',         'warning', 3, 1, '保留前3后4位'),
(1204, 'mask_preset', '住院号/病历号',     'ADMISSION_NO',   'info',    4, 1, '保留前2后3位'),
(1205, 'mask_preset', '家庭住址',         'ADDRESS',        'info',    5, 1, '保留省市区，隐藏门牌'),
(1206, 'mask_preset', '银行卡号',         'BANK_CARD',      'error',   6, 1, '保留前4后4位'),
(1207, 'mask_preset', '电子邮箱',         'EMAIL',          'default', 7, 1, '保留首字符与域名'),
(1208, 'mask_preset', '加盐SHA-256哈希',   'HMAC_SHA256',    'success', 8, 1, '科研去标识化单向哈希'),
(1209, 'mask_preset', '自定义掩码',       'CUSTOM_MASK',    'default', 9, 1, '自定义前后保留位数'),
(1210, 'mask_preset', '正则替换',         'REGEX_REPLACE',  'default', 10, 1, '按正则表达式替换'),
(1211, 'mask_preset', '置空或固定值',     'NULL_OR_CONST',  'default', 11, 1, '清空或替换为固定文本');

-- ============================================================================
-- 7. 系统品牌默认配置（幂等初始化）
-- ============================================================================
INSERT IGNORE INTO `sys_config` (`config_key`, `config_value`, `remark`) VALUES
('branding.app_name',     'Easy Data',        '系统全称（浏览器标题、登录页、监控大屏）'),
('branding.logo_text',    'Easy Data',        'Logo 旁短标题（侧边栏、顶栏）'),
('branding.logo_path',    '',                 '自定义 Logo 存储相对路径（留空使用默认图标）'),
('branding.logo_mime',    '',                 '自定义 Logo MIME 类型'),
('branding.logo_version', '',                 '自定义 Logo 更新版本号（防浏览器缓存）'),
('branding.copyright',    '© 2026 Easy Data', '登录页底部版权信息');
