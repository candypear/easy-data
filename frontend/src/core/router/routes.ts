import type { RouteRecordRaw } from 'vue-router'

export const staticRoutes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: {
      title: '登录',
      public: true,
      hideInTabs: true,
    },
  },
  {
    path: '/500',
    name: 'ServerError',
    component: () => import('@/views/error/500.vue'),
    meta: {
      title: '服务异常 500',
      public: true,
      hideInTabs: true,
    },
  },
  {
    path: '/error/403-blank',
    name: 'ForbiddenBlank',
    component: () => import('@/views/error/403.vue'),
    meta: {
      title: '无权访问 403',
      public: true,
      hideInTabs: true,
    },
  },
  {
    path: '/screen/monitor',
    name: 'ScreenMonitor',
    component: () => import('@/views/screen/monitor/index.vue'),
    meta: {
      title: '实时业务监控大屏',
      icon: 'MonitorDot',
      permission: 'screen:monitor:view',
      hideInTabs: true,
    },
  },
  {
    path: '/',
    name: 'Root',
    component: () => import('@/core/layouts/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: '/dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: {
          title: '工作台',
          icon: 'LayoutDashboard',
          affix: true,
          keepAlive: true,
        },
      },
      {
        path: '/system/user',
        name: 'SystemUser',
        component: () => import('@/views/system/user/index.vue'),
        meta: {
          title: '用户管理',
          parentTitle: '系统管理',
          icon: 'User',
          permission: 'system:user:list',
          keepAlive: true,
        },
      },
      {
        path: '/system/dept',
        name: 'SystemDept',
        component: () => import('@/views/system/dept/index.vue'),
        meta: {
          title: '科室管理',
          parentTitle: '系统管理',
          icon: 'Network',
          permission: 'system:dept:list',
          keepAlive: true,
        },
      },
      {
        path: '/system/role',
        name: 'SystemRole',
        component: () => import('@/views/system/role/index.vue'),
        meta: {
          title: '角色管理',
          parentTitle: '系统管理',
          icon: 'ShieldCheck',
          permission: 'system:role:list',
          keepAlive: true,
        },
      },
      {
        path: '/system/menu',
        name: 'SystemMenu',
        component: () => import('@/views/system/menu/index.vue'),
        meta: {
          title: '菜单管理',
          parentTitle: '系统管理',
          icon: 'LayoutGrid',
          permission: 'system:menu:list',
          keepAlive: true,
        },
      },
      {
        path: '/system/dict',
        name: 'SystemDict',
        component: () => import('@/views/system/dict/index.vue'),
        meta: {
          title: '字典管理',
          parentTitle: '系统管理',
          icon: 'BookOpen',
          permission: 'system:dict:list',
          keepAlive: true,
        },
      },
      {
        path: '/message',
        name: 'MessageCenter',
        component: () => import('@/views/message/index.vue'),
        meta: {
          title: '消息中心',
          icon: 'Bell',
          keepAlive: true,
        },
      },
      {
        path: '/content/article',
        name: 'ContentArticle',
        component: () => import('@/views/content/article/index.vue'),
        meta: {
          title: '发布文章',
          parentTitle: '内容管理',
          icon: 'FilePenLine',
          permission: 'content:article:list',
          keepAlive: true,
        },
      },
      {
        path: '/profile',
        name: 'PersonalCenter',
        component: () => import('@/views/profile/index.vue'),
        meta: {
          title: '个人中心',
          icon: 'UserCircle',
          keepAlive: true,
        },
      },
      {
        path: '/403',
        name: 'Forbidden',
        component: () => import('@/views/error/403.vue'),
        meta: {
          title: '无权访问',
          parentTitle: '异常页面',
          icon: 'ShieldAlert',
          keepAlive: false,
        },
      },
      {
        path: '/404',
        name: 'NotFound',
        component: () => import('@/views/error/404.vue'),
        meta: {
          title: '页面不存在',
          parentTitle: '异常页面',
          icon: 'FileQuestion',
          keepAlive: false,
        },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'CatchAll',
    redirect: '/404',
  },
]
