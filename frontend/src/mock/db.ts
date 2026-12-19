import type { MenuNode, UserProfile } from '@/core/auth'
import type { DictItemOption } from '@/core/dict'
import type { UserNoticeItem } from '@/core/notification'
import type { ImportTaskProgress } from '@/core/components'

export interface MockUser {
  id: string
  username: string
  name: string
  phone: string
  email: string
  avatar: string
  deptId: string
  deptName: string
  roleIds: string[]
  roleNames: string[]
  status: number
  createTime: string
  remark?: string
}

export interface MockRole {
  id: string
  name: string
  code: string
  sort: number
  status: number
  dataScope: 'all' | 'dept_and_sub' | 'dept' | 'self' | 'custom'
  customDeptIds: string[]
  menuIds: string[]
  permissionCodes: string[]
  memberCount: number
  isSuper?: boolean
  remark?: string
  createTime: string
}

export interface MockDept {
  id: string
  parentId: string | null
  name: string
  code: string
  leaderName: string
  phone: string
  sort: number
  status: number
  deptType: string
  remark?: string
  createTime: string
}

export interface MockDictType {
  id: string
  name: string
  code: string
  isBuiltIn: boolean
  status: number
  remark?: string
}

export interface MockMessageRecord {
  id: string
  title: string
  content: string
  category: 'notice' | 'todo' | 'announcement'
  targetType: 'all' | 'dept' | 'role' | 'user'
  targetLabel: string
  readCount: number
  totalCount: number
  status: 'sent' | 'withdrawn'
  senderName: string
  createTime: string
  unreadUsers: Array<{ id: string; name: string; deptName: string }>
}

export interface MockArticle {
  id: string
  title: string
  summary: string
  editorMode: 'richtext' | 'markdown'
  content: string
  markdown: string
  cover: string
  category: string
  tags: string[]
  isTop: boolean
  allowComment: boolean
  scheduledPublish: boolean
  visibility: string
  status: 'draft' | 'published'
  autoSavedAt: string
}

export const mockMenus: MenuNode[] = [
  {
    id: 'm-dashboard',
    parentId: null,
    type: 'menu',
    title: '工作台',
    icon: 'LayoutDashboard',
    path: '/dashboard',
    component: 'views/dashboard/index.vue',
    sort: 1,
    visible: true,
    keepAlive: true,
    status: 1,
    permissions: [],
  },
  {
    id: 'm-system',
    parentId: null,
    type: 'catalog',
    title: '系统管理',
    icon: 'Settings',
    path: '/system',
    component: 'Layout',
    sort: 2,
    visible: true,
    keepAlive: true,
    status: 1,
    children: [
      {
        id: 'm-user',
        parentId: 'm-system',
        type: 'menu',
        title: '用户管理',
        icon: 'User',
        path: '/system/user',
        component: 'views/system/user/index.vue',
        sort: 1,
        visible: true,
        keepAlive: true,
        status: 1,
        permissions: [
          { id: 'p-u-list', name: '查询用户', code: 'system:user:list', status: 1 },
          { id: 'p-u-add', name: '新增用户', code: 'system:user:add', status: 1 },
          { id: 'p-u-edit', name: '编辑用户', code: 'system:user:edit', status: 1 },
          { id: 'p-u-del', name: '删除用户', code: 'system:user:delete', status: 1 },
          { id: 'p-u-imp', name: '导入用户', code: 'system:user:import', status: 1 },
          { id: 'p-u-exp', name: '导出用户', code: 'system:user:export', status: 1 },
        ],
      },
      {
        id: 'm-dept',
        parentId: 'm-system',
        type: 'menu',
        title: '科室管理',
        icon: 'Network',
        path: '/system/dept',
        component: 'views/system/dept/index.vue',
        sort: 2,
        visible: true,
        keepAlive: true,
        status: 1,
        permissions: [
          { id: 'p-d-list', name: '查询科室', code: 'system:dept:list', status: 1 },
          { id: 'p-d-add', name: '新增科室', code: 'system:dept:add', status: 1 },
          { id: 'p-d-edit', name: '编辑科室', code: 'system:dept:edit', status: 1 },
          { id: 'p-d-del', name: '删除科室', code: 'system:dept:delete', status: 1 },
        ],
      },
      {
        id: 'm-role',
        parentId: 'm-system',
        type: 'menu',
        title: '角色管理',
        icon: 'ShieldCheck',
        path: '/system/role',
        component: 'views/system/role/index.vue',
        sort: 3,
        visible: true,
        keepAlive: true,
        status: 1,
        permissions: [
          { id: 'p-r-list', name: '查询角色', code: 'system:role:list', status: 1 },
          { id: 'p-r-add', name: '新增角色', code: 'system:role:add', status: 1 },
          { id: 'p-r-edit', name: '编辑角色', code: 'system:role:edit', status: 1 },
          { id: 'p-r-grant', name: '分配权限', code: 'system:role:grant', status: 1 },
          { id: 'p-r-del', name: '删除角色', code: 'system:role:delete', status: 1 },
        ],
      },
      {
        id: 'm-menu',
        parentId: 'm-system',
        type: 'menu',
        title: '菜单管理',
        icon: 'LayoutGrid',
        path: '/system/menu',
        component: 'views/system/menu/index.vue',
        sort: 4,
        visible: true,
        keepAlive: true,
        status: 1,
        permissions: [
          { id: 'p-m-list', name: '查询菜单', code: 'system:menu:list', status: 1 },
          { id: 'p-m-add', name: '新增菜单', code: 'system:menu:add', status: 1 },
          { id: 'p-m-edit', name: '编辑菜单', code: 'system:menu:edit', status: 1 },
          { id: 'p-m-del', name: '删除菜单', code: 'system:menu:delete', status: 1 },
        ],
      },
      {
        id: 'm-dict',
        parentId: 'm-system',
        type: 'menu',
        title: '字典管理',
        icon: 'BookOpen',
        path: '/system/dict',
        component: 'views/system/dict/index.vue',
        sort: 5,
        visible: true,
        keepAlive: true,
        status: 1,
        permissions: [
          { id: 'p-dict-list', name: '查询字典', code: 'system:dict:list', status: 1 },
          { id: 'p-dict-add', name: '新增字典', code: 'system:dict:add', status: 1 },
          { id: 'p-dict-edit', name: '编辑字典', code: 'system:dict:edit', status: 1 },
          { id: 'p-dict-del', name: '删除字典', code: 'system:dict:delete', status: 1 },
        ],
      },
    ],
  },
  {
    id: 'm-message',
    parentId: null,
    type: 'menu',
    title: '消息中心',
    icon: 'Bell',
    path: '/message',
    component: 'views/message/index.vue',
    sort: 3,
    visible: true,
    keepAlive: true,
    status: 1,
    permissions: [
      { id: 'p-msg-pub', name: '发布消息', code: 'system:message:publish', status: 1 },
      { id: 'p-msg-wd', name: '撤回消息', code: 'system:message:withdraw', status: 1 },
      { id: 'p-msg-del', name: '删除消息', code: 'system:message:delete', status: 1 },
    ],
  },
  {
    id: 'm-content',
    parentId: null,
    type: 'catalog',
    title: '内容管理',
    icon: 'FileText',
    path: '/content',
    component: 'Layout',
    sort: 4,
    visible: true,
    keepAlive: true,
    status: 1,
    children: [
      {
        id: 'm-article',
        parentId: 'm-content',
        type: 'menu',
        title: '发布文章',
        icon: 'FilePenLine',
        path: '/content/article',
        component: 'views/content/article/index.vue',
        sort: 1,
        visible: true,
        keepAlive: true,
        status: 1,
        permissions: [
          { id: 'p-art-list', name: '查看文章', code: 'content:article:list', status: 1 },
          { id: 'p-art-pub', name: '发布文章', code: 'content:article:publish', status: 1 },
          { id: 'p-art-draft', name: '保存草稿', code: 'content:article:draft', status: 1 },
        ],
      },
    ],
  },
  {
    id: 'm-screen',
    parentId: null,
    type: 'menu',
    title: '数据大屏',
    icon: 'MonitorDot',
    path: '/screen/monitor',
    component: 'views/screen/monitor/index.vue',
    sort: 5,
    visible: true,
    keepAlive: false,
    status: 1,
    permissions: [
      { id: 'p-scr-view', name: '查看大屏', code: 'screen:monitor:view', status: 1 },
    ],
  },
]

export const mockDepts: MockDept[] = [
  { id: 'd-root', parentId: null, name: '中心医院总部', code: 'HQ_001', leaderName: '陈明远', phone: '021-88001000', sort: 1, status: 1, deptType: 'hq', createTime: '2025-01-01 09:00' },
  { id: 'd-clinical', parentId: 'd-root', name: '临床医疗中心', code: 'CLINIC_01', leaderName: '林志强', phone: '021-88001010', sort: 1, status: 1, deptType: 'medical', createTime: '2025-01-02 09:00' },
  { id: 'd-cardio', parentId: 'd-clinical', name: '心血管内科', code: 'CARDIO_01', leaderName: '张伟', phone: '021-88001011', sort: 1, status: 1, deptType: 'medical', createTime: '2025-01-03 09:00' },
  { id: 'd-neuro', parentId: 'd-clinical', name: '神经外科', code: 'NEURO_01', leaderName: '李娜', phone: '021-88001012', sort: 2, status: 1, deptType: 'medical', createTime: '2025-01-03 09:30' },
  { id: 'd-tech', parentId: 'd-root', name: '医技检验中心', code: 'TECH_01', leaderName: '周晓清', phone: '021-88001020', sort: 2, status: 1, deptType: 'tech', createTime: '2025-01-04 09:00' },
  { id: 'd-imaging', parentId: 'd-tech', name: '医学影像科', code: 'IMG_01', leaderName: '赵敏', phone: '021-88001021', sort: 1, status: 1, deptType: 'tech', createTime: '2025-01-05 09:00' },
  { id: 'd-lab', parentId: 'd-tech', name: '临床检验科', code: 'LAB_01', leaderName: '刘洋', phone: '021-88001022', sort: 2, status: 1, deptType: 'tech', createTime: '2025-01-05 10:00' },
  { id: 'd-admin', parentId: 'd-root', name: '行政后勤部', code: 'ADMIN_01', leaderName: '王建国', phone: '021-88001030', sort: 3, status: 1, deptType: 'admin', createTime: '2025-01-06 09:00' },
  { id: 'd-info', parentId: 'd-admin', name: '信息中心', code: 'INFO_01', leaderName: '陈磊', phone: '021-88001031', sort: 1, status: 1, deptType: 'admin', createTime: '2025-01-07 09:00' },
  { id: 'd-finance', parentId: 'd-admin', name: '财务科', code: 'FIN_01', leaderName: '王强', phone: '021-88001032', sort: 2, status: 1, deptType: 'admin', createTime: '2025-01-07 10:00' },
]

export const mockRoles: MockRole[] = [
  {
    id: 'r-super',
    name: '超级管理员',
    code: 'SUPER_ADMIN',
    sort: 1,
    status: 1,
    dataScope: 'all',
    customDeptIds: [],
    menuIds: ['m-dashboard', 'm-system', 'm-user', 'm-dept', 'm-role', 'm-menu', 'm-dict', 'm-message', 'm-content', 'm-article', 'm-screen'],
    permissionCodes: ['*:*:*'],
    memberCount: 2,
    isSuper: true,
    remark: '拥有系统全量功能与数据权限，禁止删除或停用',
    createTime: '2025-01-01 09:00',
  },
  {
    id: 'r-operator',
    name: '运营管理员',
    code: 'ROLE_OPERATOR',
    sort: 2,
    status: 1,
    dataScope: 'dept_and_sub',
    customDeptIds: [],
    menuIds: ['m-dashboard', 'm-user', 'm-dept', 'm-message', 'm-article', 'm-screen'],
    permissionCodes: [
      'system:user:list', 'system:user:add', 'system:user:edit', 'system:user:export',
      'system:dept:list', 'system:dept:add', 'system:dept:edit',
      'content:article:list', 'content:article:publish', 'content:article:draft',
      'screen:monitor:view',
    ],
    memberCount: 4,
    remark: '负责日常用户运营、科室协同与内容发布',
    createTime: '2025-02-10 10:30',
  },
  {
    id: 'r-finance',
    name: '财务审核',
    code: 'ROLE_FINANCE',
    sort: 3,
    status: 1,
    dataScope: 'dept',
    customDeptIds: [],
    menuIds: ['m-dashboard', 'm-user', 'm-message'],
    permissionCodes: ['system:user:list', 'system:user:export'],
    memberCount: 2,
    remark: '查看本部门人员及导出报表审核',
    createTime: '2025-03-15 14:20',
  },
  {
    id: 'r-user',
    name: '普通用户',
    code: 'ROLE_USER',
    sort: 4,
    status: 1,
    dataScope: 'self',
    customDeptIds: [],
    menuIds: ['m-dashboard', 'm-message'],
    permissionCodes: [],
    memberCount: 6,
    remark: '基础工作台与个人消息查看权限',
    createTime: '2025-04-01 09:00',
  },
]

export const mockUsers: MockUser[] = [
  { id: 'u-1', username: 'admin', name: '陈明远', phone: '13800138001', email: 'admin@adminpro.cn', avatar: '', deptId: 'd-root', deptName: '中心医院总部', roleIds: ['r-super'], roleNames: ['超级管理员'], status: 1, createTime: '2026-03-15 10:24', remark: '系统初始化超级管理员' },
  { id: 'u-2', username: 'zhangwei', name: '张伟', phone: '13800138021', email: 'zhangwei@adminpro.cn', avatar: '', deptId: 'd-cardio', deptName: '心血管内科', roleIds: ['r-super'], roleNames: ['超级管理员'], status: 1, createTime: '2026-03-15 10:24' },
  { id: 'u-3', username: 'lina', name: '李娜', phone: '13900134512', email: 'lina@adminpro.cn', avatar: '', deptId: 'd-neuro', deptName: '神经外科', roleIds: ['r-operator'], roleNames: ['运营管理员'], status: 1, createTime: '2026-03-18 14:05' },
  { id: 'u-4', username: 'wangqiang', name: '王强', phone: '13600139183', email: 'wangqiang@adminpro.cn', avatar: '', deptId: 'd-finance', deptName: '财务科', roleIds: ['r-finance'], roleNames: ['财务审核'], status: 0, createTime: '2026-03-20 09:12' },
  { id: 'u-5', username: 'chenjing', name: '陈静', phone: '13700132290', email: 'chenjing@adminpro.cn', avatar: '', deptId: 'd-info', deptName: '信息中心', roleIds: ['r-operator'], roleNames: ['运营管理员'], status: 1, createTime: '2026-03-22 16:40' },
  { id: 'u-6', username: 'liuyang', name: '刘洋', phone: '13500136734', email: 'liuyang@adminpro.cn', avatar: '', deptId: 'd-lab', deptName: '临床检验科', roleIds: ['r-operator'], roleNames: ['运营管理员'], status: 1, createTime: '2026-03-25 11:18' },
  { id: 'u-7', username: 'zhaomin', name: '赵敏', phone: '18600133309', email: 'zhaomin@adminpro.cn', avatar: '', deptId: 'd-imaging', deptName: '医学影像科', roleIds: ['r-user'], roleNames: ['普通用户'], status: 0, createTime: '2026-03-28 17:55' },
  { id: 'u-8', username: 'linzq', name: '林志强', phone: '13800138810', email: 'linzq@adminpro.cn', avatar: '', deptId: 'd-clinical', deptName: '临床医疗中心', roleIds: ['r-operator'], roleNames: ['运营管理员'], status: 1, createTime: '2026-04-02 09:15' },
  { id: 'u-9', username: 'zhouxq', name: '周晓清', phone: '13900138820', email: 'zhouxq@adminpro.cn', avatar: '', deptId: 'd-tech', deptName: '医技检验中心', roleIds: ['r-finance'], roleNames: ['财务审核'], status: 1, createTime: '2026-04-05 11:30' },
  { id: 'u-10', username: 'wangjg', name: '王建国', phone: '13700138830', email: 'wangjg@adminpro.cn', avatar: '', deptId: 'd-admin', deptName: '行政后勤部', roleIds: ['r-user'], roleNames: ['普通用户'], status: 1, createTime: '2026-04-08 15:20' },
]

export const mockDictTypes: MockDictType[] = [
  { id: 'dt-1', name: '用户状态', code: 'sys_user_status', isBuiltIn: true, status: 1, remark: '用于用户账号的可用状态标识' },
  { id: 'dt-2', name: '科室类型', code: 'dept_type', isBuiltIn: true, status: 1, remark: '组织架构节点类型划分' },
  { id: 'dt-3', name: '消息类型', code: 'sys_notice_type', isBuiltIn: true, status: 1, remark: '消息中心与铃铛通知分类' },
  { id: 'dt-4', name: '数据权限范围', code: 'sys_data_scope', isBuiltIn: false, status: 1, remark: '角色数据访问边界定义' },
  { id: 'dt-5', name: '文章分类', code: 'cms_article_cat', isBuiltIn: false, status: 1, remark: '内容管理发布文章分类' },
  { id: 'dt-6', name: '通用开关状态', code: 'sys_common_status', isBuiltIn: false, status: 1, remark: '启停通用状态字典' },
]

export const mockDictItems: DictItemOption[] = [
  { id: 'di-1', dictCode: 'sys_user_status', label: '正常', value: 1, tone: 'success', sort: 1, status: 1, remark: '账号可正常登录使用' },
  { id: 'di-2', dictCode: 'sys_user_status', label: '停用', value: 0, tone: 'default', sort: 2, status: 1, remark: '管理员手动禁用账号' },
  { id: 'di-3', dictCode: 'sys_user_status', label: '锁定', value: 2, tone: 'error', sort: 3, status: 1, remark: '密码连续错误触发锁定' },
  { id: 'di-4', dictCode: 'sys_user_status', label: '待激活', value: 3, tone: 'warning', sort: 4, status: 1, remark: '新注册未完成实名认证' },
  { id: 'di-5', dictCode: 'sys_user_status', label: '审核中', value: 4, tone: 'info', sort: 5, status: 0, remark: '临时冻结等待复核' },

  { id: 'di-10', dictCode: 'dept_type', label: '总部机构', value: 'hq', tone: 'info', sort: 1, status: 1 },
  { id: 'di-11', dictCode: 'dept_type', label: '临床医疗', value: 'medical', tone: 'success', sort: 2, status: 1 },
  { id: 'di-12', dictCode: 'dept_type', label: '医技检验', value: 'tech', tone: 'warning', sort: 3, status: 1 },
  { id: 'di-13', dictCode: 'dept_type', label: '行政职能', value: 'admin', tone: 'default', sort: 4, status: 1 },

  { id: 'di-20', dictCode: 'sys_notice_type', label: '系统公告', value: 'announcement', tone: 'info', sort: 1, status: 1 },
  { id: 'di-21', dictCode: 'sys_notice_type', label: '待办提醒', value: 'todo', tone: 'warning', sort: 2, status: 1 },
  { id: 'di-22', dictCode: 'sys_notice_type', label: '业务通知', value: 'notice', tone: 'success', sort: 3, status: 1 },

  { id: 'di-30', dictCode: 'sys_data_scope', label: '全部数据', value: 'all', tone: 'info', sort: 1, status: 1 },
  { id: 'di-31', dictCode: 'sys_data_scope', label: '本部门及以下', value: 'dept_and_sub', tone: 'success', sort: 2, status: 1 },
  { id: 'di-32', dictCode: 'sys_data_scope', label: '仅本部门', value: 'dept', tone: 'warning', sort: 3, status: 1 },
  { id: 'di-33', dictCode: 'sys_data_scope', label: '仅本人', value: 'self', tone: 'default', sort: 4, status: 1 },
  { id: 'di-34', dictCode: 'sys_data_scope', label: '自定义科室', value: 'custom', tone: 'info', sort: 5, status: 1 },

  { id: 'di-40', dictCode: 'cms_article_cat', label: '技术专栏', value: 'tech', tone: 'info', sort: 1, status: 1 },
  { id: 'di-41', dictCode: 'cms_article_cat', label: '产品动态', value: 'product', tone: 'success', sort: 2, status: 1 },
  { id: 'di-42', dictCode: 'cms_article_cat', label: '规范制度', value: 'policy', tone: 'warning', sort: 3, status: 1 },

  { id: 'di-50', dictCode: 'sys_common_status', label: '启用', value: 1, tone: 'success', sort: 1, status: 1 },
  { id: 'di-51', dictCode: 'sys_common_status', label: '停用', value: 0, tone: 'default', sort: 2, status: 1 },
]

export const mockMessagesAll: MockMessageRecord[] = [
  {
    id: 'msg-1',
    title: '关于2026年终总结暨表彰大会通知',
    content: '请各科室于本周五前完成年度绩效汇总与先进个人推荐名单上报。',
    category: 'announcement',
    targetType: 'all',
    targetLabel: '全体成员',
    readCount: 186,
    totalCount: 186,
    status: 'sent',
    senderName: '陈明远',
    createTime: '2026-11-22 10:00',
    unreadUsers: [],
  },
  {
    id: 'msg-2',
    title: '【待办】请确认11月医院医疗耗材采购申请',
    content: '申请人：李娜 · 金额 ¥18,500，请核对明细并完成审批签批。',
    category: 'todo',
    targetType: 'dept',
    targetLabel: '临床医疗中心',
    readCount: 28,
    totalCount: 35,
    status: 'sent',
    senderName: '李娜',
    createTime: '2026-11-20 09:30',
    unreadUsers: [
      { id: 'u-2', name: '张伟', deptName: '心血管内科' },
      { id: 'u-8', name: '林志强', deptName: '临床医疗中心' },
    ],
  },
  {
    id: 'msg-3',
    title: '系统例行维护升级通知（本周日凌晨）',
    content: '预计维护时间 02:00-04:00，期间核心库只读，请提前保存编辑中数据。',
    category: 'announcement',
    targetType: 'all',
    targetLabel: '全体成员',
    readCount: 142,
    totalCount: 186,
    status: 'sent',
    senderName: '陈静',
    createTime: '2026-11-19 15:45',
    unreadUsers: [
      { id: 'u-4', name: '王强', deptName: '财务科' },
      { id: 'u-7', name: '赵敏', deptName: '医学影像科' },
    ],
  },
  {
    id: 'msg-4',
    title: '角色权限变更通知 - 运营管理组',
    content: '超级管理员已更新「运营管理员」角色对科室画布与文章发布的访问权限。',
    category: 'notice',
    targetType: 'role',
    targetLabel: '运营管理员',
    readCount: 12,
    totalCount: 12,
    status: 'sent',
    senderName: '陈明远',
    createTime: '2026-11-17 11:20',
    unreadUsers: [],
  },
  {
    id: 'msg-5',
    title: '第四季度消防安全检查与演练通知',
    content: '定于下周三下午开展全院消防疏散演练，请各部门做好排班衔接。',
    category: 'announcement',
    targetType: 'all',
    targetLabel: '全体成员',
    readCount: 0,
    totalCount: 186,
    status: 'withdrawn',
    senderName: '王建国',
    createTime: '2026-11-16 09:00',
    unreadUsers: [],
  },
]

export const mockMyNotices: UserNoticeItem[] = [
  { id: 'mn-1', title: '您的角色权限已更新', summary: '超级管理员为您配置了「运营管理员」最新权限...', category: 'notice', senderName: '陈明远', createTime: '5分钟前', read: false, actionPath: '/system/role' },
  { id: 'mn-2', title: '待审批：华东区采购申请', summary: '申请人：李娜 · 金额 ¥18,500', category: 'todo', senderName: '李娜', createTime: '20分钟前', read: false, actionPath: '/message' },
  { id: 'mn-3', title: '本周日系统例行升级通知', summary: '预计维护时间 02:00-04:00，请提前保存数据...', category: 'announcement', senderName: '信息中心', createTime: '2小时前', read: false, actionPath: '/message' },
  { id: 'mn-4', title: '新入职人员账号待审核 (2人)', summary: '临床医疗中心提交了新入职医护账号开通申请', category: 'todo', senderName: '林志强', createTime: '3小时前', read: false, actionPath: '/system/user' },
  { id: 'mn-5', title: '字典缓存已刷新同步', summary: '用户状态与科室类型字典已更新至最新版本', category: 'notice', senderName: '系统服务', createTime: '昨天 19:20', read: false, actionPath: '/system/dict' },
  { id: 'mn-6', title: '月度数据归档已完成', summary: '2026年11月业务报表已归档至数据中心...', category: 'notice', senderName: '系统服务', createTime: '昨天 18:00', read: true, actionPath: '/dashboard' },
]

export const mockArticleDraft: MockArticle = {
  id: 'art-1',
  title: '2026 企业中后台设计规范与落地实践',
  summary: '系统阐述面向现代企业级中后台系统的设计原则、原子化组件规范与多端一致性的工程化落地实践。',
  editorMode: 'richtext',
  content:
    '<h2>一、设计原则与空间秩序</h2><p>企业级中后台系统的设计不仅是界面的美化，更是业务流程的数字化映射。合理的空间秩序和一致的原子化组件能够显著降低用户的认知负荷。</p><pre><code>const theme = createTheme({ spacing: 8, borderRadius: 12 });</code></pre>',
  markdown:
    '## 一、设计原则与空间秩序\n\n企业级中后台系统的设计不仅是界面的美化，更是业务流程的数字化映射。\n\n```ts\nconst theme = createTheme({ spacing: 8, borderRadius: 12 })\n```',
  cover: '',
  category: 'tech',
  tags: ['Vue3', '设计系统', '中后台'],
  isTop: true,
  allowComment: true,
  scheduledPublish: false,
  visibility: 'all',
  status: 'draft',
  autoSavedAt: '14:20',
}

export const mockImportTasks = new Map<
  string,
  {
    step: number
    rows: Record<string, string>[]
    duplicateStrategy: 'skip' | 'overwrite'
    progress: ImportTaskProgress
  }
>()

export const mockLoginLogs = [
  { id: 'll-1', time: '2026-12-13 15:20:11', ip: '192.168.10.24', location: '中国 上海', browser: 'Chrome 131 / Windows 11', status: '成功' },
  { id: 'll-2', time: '2026-12-12 09:04:33', ip: '192.168.10.24', location: '中国 上海', browser: 'Chrome 131 / Windows 11', status: '成功' },
  { id: 'll-3', time: '2026-12-10 18:45:02', ip: '10.12.88.19', location: '内网 VPN', browser: 'Edge 131 / macOS', status: '成功' },
]

export function getDemoUserProfile(username: string): { user: UserProfile; permissions: string[]; menus: MenuNode[] } {
  const isOperator = username === 'operator' || username === 'lina'
  if (isOperator) {
    const role = mockRoles.find((r) => r.code === 'ROLE_OPERATOR')!
    const allowedMenuIds = new Set(role.menuIds)
    const filterMenus = (nodes: MenuNode[]): MenuNode[] =>
      nodes
        .filter((n) => allowedMenuIds.has(n.id) || n.children?.some((c) => allowedMenuIds.has(c.id)))
        .map((n) => ({
          ...n,
          children: n.children ? filterMenus(n.children) : undefined,
        }))

    return {
      user: {
        id: 'u-3',
        username: 'operator',
        name: '李娜',
        avatar: '',
        phone: '13900134512',
        email: 'lina@adminpro.cn',
        deptId: 'd-neuro',
        deptName: '神经外科',
        roleCodes: ['ROLE_OPERATOR'],
        roleNames: ['运营管理员'],
        lastLoginAt: '2026-12-13 15:10',
      },
      permissions: [...role.permissionCodes],
      menus: filterMenus(mockMenus),
    }
  }

  return {
    user: {
      id: 'u-1',
      username: 'admin',
      name: '陈明远',
      avatar: '',
      phone: '13800138001',
      email: 'admin@adminpro.cn',
      deptId: 'd-root',
      deptName: '中心医院总部',
      roleCodes: ['SUPER_ADMIN', 'ROLE_OPERATOR'],
      roleNames: ['超级管理员', '运营管理员'],
      lastLoginAt: '2026-12-13 15:20',
    },
    permissions: ['*:*:*'],
    menus: JSON.parse(JSON.stringify(mockMenus)) as MenuNode[],
  }
}
