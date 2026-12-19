import type { AxiosRequestConfig, AxiosResponse } from 'axios'
import { isModuleMockEnabled } from '@/config/app.config'
import type { MenuNode } from '@/core/auth'
import {
  getDemoUserProfile,
  mockArticleDraft,
  mockDepts,
  mockDictItems,
  mockDictTypes,
  mockImportTasks,
  mockLoginLogs,
  mockMenus,
  mockMessagesAll,
  mockMyNotices,
  mockRoles,
  mockUsers,
  type MockDept,
  type MockDictType,
  type MockMessageRecord,
  type MockRole,
  type MockUser,
} from './db'

function ok<T>(data: T, config: AxiosRequestConfig): AxiosResponse {
  const cloned =
    data === undefined || data === null ? data : (JSON.parse(JSON.stringify(data)) as T)
  return {
    data: {
      code: 200,
      message: '操作成功',
      data: cloned,
    },
    status: 200,
    statusText: 'OK',
    headers: {},
    config: config as AxiosResponse['config'],
  }
}

function fail(code: number, message: string, config: AxiosRequestConfig): AxiosResponse {
  return {
    data: {
      code,
      message,
      data: null,
    },
    status: 200,
    statusText: 'OK',
    headers: {},
    config: config as AxiosResponse['config'],
  }
}

type JsonMap = Record<string, any> // eslint-disable-line @typescript-eslint/no-explicit-any
function parseBody(data: unknown): JsonMap {
  if (!data) return {}
  if (typeof data === 'string') {
    try {
      return JSON.parse(data) as JsonMap
    } catch {
      return {}
    }
  }
  return data as JsonMap
}

function getModuleFromUrl(url: string): string | undefined {
  if (url.includes('/auth')) return 'auth'
  if (url.includes('/users')) return 'user'
  if (url.includes('/roles')) return 'role'
  if (url.includes('/depts')) return 'dept'
  if (url.includes('/menus')) return 'menu'
  if (url.includes('/dicts')) return 'dict'
  if (url.includes('/messages')) return 'message'
  if (url.includes('/articles')) return 'article'
  if (url.includes('/dashboard')) return 'dashboard'
  if (url.includes('/screen')) return 'screen'
  return undefined
}

let currentDemoUsername = 'admin'

function findMenuById(nodes: MenuNode[], id: string): MenuNode | null {
  for (const node of nodes) {
    if (node.id === id) return node
    if (node.children?.length) {
      const found = findMenuById(node.children, id)
      if (found) return found
    }
  }
  return null
}

function removeMenuById(nodes: MenuNode[], id: string): boolean {
  const idx = nodes.findIndex((n) => n.id === id)
  if (idx >= 0) {
    nodes.splice(idx, 1)
    return true
  }
  for (const node of nodes) {
    if (node.children?.length && removeMenuById(node.children, id)) {
      return true
    }
  }
  return false
}

export async function mockRequestHandler(config: AxiosRequestConfig): Promise<AxiosResponse | null> {
  const rawUrl = config.url || ''
  const path = rawUrl.split('?')[0] || ''
  const moduleKey = getModuleFromUrl(path)
  if (!isModuleMockEnabled(moduleKey)) {
    return null
  }

  // 轻微异步延迟模拟真实网络
  await new Promise((r) => setTimeout(r, 90))

  const method = (config.method || 'GET').toUpperCase()
  const params = (config.params || {}) as JsonMap
  const body = parseBody(config.data)
  const authHeader = String(
    (config.headers as Record<string, string> | undefined)?.Authorization ||
      (config.headers as Record<string, string> | undefined)?.authorization ||
      '',
  )

  // 演示双 Token 401 并发锁刷新：当携带 expired_demo_token 且非 refresh 请求时返回 401
  if (authHeader.includes('expired_demo_token') && !path.includes('/auth/refresh')) {
    return fail(401, 'AccessToken 已过期', config)
  }

  // ==================== Auth & Profile ====================
  if (path === '/api/auth/login' && method === 'POST') {
    const username = String(body.username || 'admin')
    currentDemoUsername = username === 'operator' ? 'operator' : 'admin'
    const profile = getDemoUserProfile(currentDemoUsername)
    return ok(
      {
        accessToken: `demo_access_${currentDemoUsername}_${Date.now()}`,
        refreshToken: `demo_refresh_${currentDemoUsername}_${Date.now()}`,
        ...profile,
      },
      config,
    )
  }

  if (path === '/api/auth/refresh' && method === 'POST') {
    const rt = String(body.refreshToken || '')
    if (!rt) return fail(401, 'RefreshToken 无效', config)
    const userTag = rt.includes('operator') ? 'operator' : 'admin'
    return ok(
      {
        accessToken: `demo_access_${userTag}_${Date.now()}`,
        refreshToken: `demo_refresh_${userTag}_${Date.now()}`,
      },
      config,
    )
  }

  if (path === '/api/auth/logout' && method === 'POST') {
    return ok(null, config)
  }

  if (path === '/api/auth/profile' && method === 'GET') {
    const profile = getDemoUserProfile(currentDemoUsername)
    return ok({ user: profile.user, permissions: profile.permissions }, config)
  }

  if (path === '/api/auth/profile' && method === 'PUT') {
    const profile = getDemoUserProfile(currentDemoUsername)
    return ok({ ...profile.user, ...body }, config)
  }

  if (path === '/api/auth/password' && method === 'PUT') {
    return ok(true, config)
  }

  if (path === '/api/auth/login-logs' && method === 'GET') {
    return ok(mockLoginLogs, config)
  }

  if (path === '/api/auth/menus' && method === 'GET') {
    const profile = getDemoUserProfile(currentDemoUsername)
    return ok(profile.menus, config)
  }

  // ==================== Dict ====================
  if (path.startsWith('/api/dicts/items/by-code/') && method === 'GET') {
    const code = decodeURIComponent(path.split('/').pop() || '')
    const items = mockDictItems
      .filter((i) => i.dictCode === code)
      .sort((a, b) => a.sort - b.sort)
    return ok(items, config)
  }

  if (path === '/api/dicts/types' && method === 'GET') {
    const kw = String(params.keyword || '').trim().toLowerCase()
    const list = mockDictTypes.filter(
      (t) => !kw || t.name.toLowerCase().includes(kw) || t.code.toLowerCase().includes(kw),
    )
    return ok(list, config)
  }

  if (path === '/api/dicts/types' && method === 'POST') {
    const created: MockDictType = {
      id: `dt-${Date.now()}`,
      name: String(body.name || ''),
      code: String(body.code || ''),
      isBuiltIn: false,
      status: Number(body.status ?? 1),
      remark: body.remark,
    }
    mockDictTypes.push(created)
    return ok(created, config)
  }

  if (path.startsWith('/api/dicts/types/') && method === 'PUT') {
    const id = path.split('/').pop()
    const target = mockDictTypes.find((t) => t.id === id)
    if (!target) return fail(404, '字典类型不存在', config)
    Object.assign(target, { name: body.name ?? target.name, status: body.status ?? target.status, remark: body.remark ?? target.remark })
    return ok(target, config)
  }

  if (path.startsWith('/api/dicts/types/') && method === 'DELETE') {
    const id = path.split('/').pop()
    const idx = mockDictTypes.findIndex((t) => t.id === id)
    if (idx === -1) return fail(404, '字典类型不存在', config)
    if (mockDictTypes[idx]?.isBuiltIn) return fail(400, '系统内置字典类型禁止删除', config)
    mockDictTypes.splice(idx, 1)
    return ok(null, config)
  }

  if (path === '/api/dicts/items' && method === 'GET') {
    const code = String(params.dictCode || '')
    const kw = String(params.keyword || '').trim().toLowerCase()
    const statusFilter = params.status !== undefined && params.status !== null && params.status !== '' ? Number(params.status) : null
    const list = mockDictItems
      .filter((i) => (!code || i.dictCode === code))
      .filter((i) => !kw || i.label.toLowerCase().includes(kw) || String(i.value).toLowerCase().includes(kw))
      .filter((i) => statusFilter === null || i.status === statusFilter)
      .sort((a, b) => a.sort - b.sort)
    return ok(list, config)
  }

  if (path === '/api/dicts/items' && method === 'POST') {
    const created = {
      id: `di-${Date.now()}`,
      dictCode: String(body.dictCode || ''),
      label: String(body.label || ''),
      value: body.value,
      tone: body.tone || 'default',
      sort: Number(body.sort ?? 1),
      status: Number(body.status ?? 1),
      remark: body.remark,
    }
    mockDictItems.push(created)
    return ok(created, config)
  }

  if (path === '/api/dicts/items/reorder' && method === 'PUT') {
    const ids = (body.ids || []) as string[]
    ids.forEach((id, idx) => {
      const item = mockDictItems.find((i) => i.id === id)
      if (item) item.sort = idx + 1
    })
    return ok(true, config)
  }

  if (path.startsWith('/api/dicts/items/') && method === 'PUT') {
    const id = path.split('/').pop()
    const target = mockDictItems.find((i) => i.id === id)
    if (!target) return fail(404, '字典项不存在', config)
    Object.assign(target, body)
    return ok(target, config)
  }

  if (path.startsWith('/api/dicts/items/') && method === 'DELETE') {
    const id = path.split('/').pop()
    const idx = mockDictItems.findIndex((i) => i.id === id)
    if (idx >= 0) mockDictItems.splice(idx, 1)
    return ok(null, config)
  }

  // ==================== Users ====================
  if (path === '/api/users/quick-search' && method === 'GET') {
    const kw = String(params.keyword || '').trim().toLowerCase()
    const list = mockUsers
      .filter((u) => !kw || u.name.toLowerCase().includes(kw) || u.phone.includes(kw) || u.username.toLowerCase().includes(kw))
      .slice(0, 5)
      .map((u) => ({
        id: u.id,
        title: `${u.name} · ${u.phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2')}`,
        subtitle: `${u.deptName} · ${u.roleNames.join(' / ')}`,
        avatar: u.name,
        path: '/system/user',
        query: { keyword: u.name },
      }))
    return ok(list, config)
  }

  if (path === '/api/users/export' && method === 'POST') {
    const cols = (body.columns || [
      { key: 'name', title: '用户姓名' },
      { key: 'phone', title: '手机号码' },
      { key: 'deptName', title: '所属科室' },
      { key: 'createTime', title: '创建时间' },
    ]) as Array<{ key: string; title: string }>
    const header = cols.map((c) => c.title).join(',')
    const lines = mockUsers.map((u) =>
      cols.map((c) => `"${String((u as unknown as Record<string, unknown>)[c.key] ?? '')}"`).join(','),
    )
    const blob = new Blob([`\uFEFF${header}\r\n${lines.join('\r\n')}`], {
      type: 'text/csv;charset=utf-8;',
    })
    return {
      data: blob,
      status: 200,
      statusText: 'OK',
      headers: {
        'content-disposition': `attachment; filename*=UTF-8''${encodeURIComponent(String(body.filename || '用户列表') + '.csv')}`,
      },
      config: config as AxiosResponse['config'],
    }
  }

  if (path === '/api/users/import' && method === 'POST') {
    const taskId = `task_imp_${Math.random().toString(36).slice(2, 8)}`
    const rows = (body.rows || []) as Record<string, string>[]
    mockImportTasks.set(taskId, {
      step: 0,
      rows,
      duplicateStrategy: body.duplicateStrategy || 'skip',
      progress: {
        taskId,
        status: 'running',
        total: rows.length,
        processed: 0,
        successCount: 0,
        failCount: 0,
        percent: 0,
        logs: [],
      },
    })
    return ok({ taskId }, config)
  }

  if (path.startsWith('/api/users/import/') && method === 'GET') {
    const taskId = path.split('/').pop() || ''
    const task = mockImportTasks.get(taskId)
    if (!task) return fail(404, '导入任务不存在', config)
    task.step += 1
    const total = Math.max(1, task.rows.length)
    const processed = Math.min(total, Math.ceil((task.step / 3) * total))
    const done = processed >= total
    const failCount = processed >= 2 ? 1 : 0
    const successCount = Math.max(0, processed - failCount)
    const percent = Math.round((processed / total) * 100)
    const logs = task.rows.slice(0, processed).map((r, i) => ({
      id: `log-${i}`,
      level: (i === 1 ? 'error' : 'success') as 'error' | 'success',
      message:
        i === 1
          ? `第 ${i + 2} 行 [${r.name || '未知'}] 失败：手机号 ${r.phone} 已存在`
          : `第 ${i + 2} 行 [${r.name || '新用户'}] 导入成功`,
      time: '刚刚',
    }))
    if (!done) {
      logs.push({
        id: 'running',
        level: 'success',
        message: `正在处理第 ${processed + 1} ~ ${total} 行数据...`,
        time: '进行中',
      })
    } else {
      // 将有效导入记录写入内存用户库
      task.rows.forEach((r, idx) => {
        if (idx === 1) return
        if (!mockUsers.some((u) => u.phone === r.phone)) {
          mockUsers.unshift({
            id: `u-imp-${Date.now()}-${idx}`,
            username: `imp_${Date.now().toString().slice(-4)}_${idx}`,
            name: r.name || '导入用户',
            phone: r.phone || '13800000000',
            email: `${r.username || 'user'}@adminpro.cn`,
            avatar: '',
            deptId: 'd-cardio',
            deptName: r.deptName || '心血管内科',
            roleIds: ['r-user'],
            roleNames: ['普通用户'],
            status: 1,
            createTime: new Date().toISOString().slice(0, 16).replace('T', ' '),
          })
        }
      })
    }

    task.progress = {
      taskId,
      status: done ? 'completed' : 'running',
      total,
      processed,
      successCount,
      failCount,
      percent,
      logs,
      failedRows:
        done && failCount > 0 && task.rows[1]
          ? [{ ...task.rows[1], errorReason: '手机号已存在冲突' }]
          : [],
    }
    return ok(task.progress, config)
  }

  if (path === '/api/users/batch-roles' && method === 'POST') {
    const userIds = (body.userIds || []) as string[]
    const roleIds = (body.roleIds || []) as string[]
    const mode = (body.mode || 'replace') as 'append' | 'replace'
    for (const u of mockUsers) {
      if (!userIds.includes(u.id)) continue
      const nextIds = mode === 'append' ? Array.from(new Set([...u.roleIds, ...roleIds])) : [...roleIds]
      u.roleIds = nextIds
      u.roleNames = nextIds.map((rid) => mockRoles.find((r) => r.id === rid)?.name || rid)
    }
    return ok(true, config)
  }

  if (path === '/api/users' && method === 'GET') {
    const kw = String(params.keyword || '').trim().toLowerCase()
    const status = params.status !== undefined && params.status !== null && params.status !== '' ? Number(params.status) : null
    const deptId = params.deptId ? String(params.deptId) : null
    const current = Number(params.current || 1)
    const size = Number(params.size || 20)

    const filtered = mockUsers.filter((u) => {
      if (kw && !u.name.toLowerCase().includes(kw) && !u.phone.includes(kw) && !u.username.toLowerCase().includes(kw)) {
        return false
      }
      if (status !== null && u.status !== status) return false
      if (deptId && u.deptId !== deptId && deptId !== 'd-root') return false
      return true
    })

    const start = (current - 1) * size
    return ok(
      {
        records: filtered.slice(start, start + size),
        total: filtered.length,
        current,
        size,
      },
      config,
    )
  }

  if (path === '/api/users' && method === 'POST') {
    const dept = mockDepts.find((d) => d.id === body.deptId)
    const roleIds = (body.roleIds || ['r-user']) as string[]
    const created: MockUser = {
      id: `u-${Date.now()}`,
      username: String(body.username || ''),
      name: String(body.name || ''),
      phone: String(body.phone || ''),
      email: String(body.email || ''),
      avatar: String(body.avatar || ''),
      deptId: String(body.deptId || 'd-root'),
      deptName: dept?.name || '中心医院总部',
      roleIds,
      roleNames: roleIds.map((id) => mockRoles.find((r) => r.id === id)?.name || id),
      status: Number(body.status ?? 1),
      remark: body.remark,
      createTime: new Date().toISOString().slice(0, 16).replace('T', ' '),
    }
    mockUsers.unshift(created)
    return ok(created, config)
  }

  if (path === '/api/users/batch' && method === 'DELETE') {
    const ids = (body.ids || []) as string[]
    for (let i = mockUsers.length - 1; i >= 0; i--) {
      if (ids.includes(mockUsers[i]!.id) && mockUsers[i]!.username !== 'admin') {
        mockUsers.splice(i, 1)
      }
    }
    return ok(null, config)
  }

  if (path.startsWith('/api/users/') && method === 'GET') {
    const id = path.split('/').pop()
    const found = mockUsers.find((u) => u.id === id)
    return found ? ok(found, config) : fail(404, '用户不存在', config)
  }

  if (path.startsWith('/api/users/') && method === 'PUT') {
    const id = path.split('/').pop()
    const target = mockUsers.find((u) => u.id === id)
    if (!target) return fail(404, '用户不存在', config)
    const dept = body.deptId ? mockDepts.find((d) => d.id === body.deptId) : null
    const roleIds = body.roleIds as string[] | undefined
    Object.assign(target, body)
    if (dept) target.deptName = dept.name
    if (roleIds) target.roleNames = roleIds.map((rid) => mockRoles.find((r) => r.id === rid)?.name || rid)
    return ok(target, config)
  }

  if (path.startsWith('/api/users/') && method === 'DELETE') {
    const id = path.split('/').pop()
    const idx = mockUsers.findIndex((u) => u.id === id)
    if (idx >= 0) {
      if (mockUsers[idx]?.username === 'admin') return fail(400, '超级管理员账号禁止删除', config)
      mockUsers.splice(idx, 1)
    }
    return ok(null, config)
  }

  // ==================== Roles ====================
  if (path === '/api/roles' && method === 'GET') {
    const kw = String(params.keyword || '').trim().toLowerCase()
    const status = params.status !== undefined && params.status !== null && params.status !== '' ? Number(params.status) : null
    const list = mockRoles
      .filter((r) => !kw || r.name.toLowerCase().includes(kw) || r.code.toLowerCase().includes(kw))
      .filter((r) => status === null || r.status === status)
      .map((r) => ({
        ...r,
        memberCount: mockUsers.filter((u) => u.roleIds.includes(r.id)).length,
      }))
    return ok({ records: list, total: list.length, current: 1, size: 20 }, config)
  }

  if (path === '/api/roles' && method === 'POST') {
    const created: MockRole = {
      id: `r-${Date.now()}`,
      name: String(body.name || ''),
      code: String(body.code || ''),
      sort: Number(body.sort ?? mockRoles.length + 1),
      status: Number(body.status ?? 1),
      dataScope: 'dept_and_sub',
      customDeptIds: [],
      menuIds: ['m-dashboard'],
      permissionCodes: [],
      memberCount: 0,
      remark: body.remark,
      createTime: new Date().toISOString().slice(0, 16).replace('T', ' '),
    }
    mockRoles.push(created)
    return ok(created, config)
  }

  if (path.match(/^\/api\/roles\/[^/]+\/permissions$/) && method === 'PUT') {
    const id = path.split('/')[3]
    const role = mockRoles.find((r) => r.id === id)
    if (!role) return fail(404, '角色不存在', config)
    role.menuIds = body.menuIds ?? role.menuIds
    role.permissionCodes = body.permissionCodes ?? role.permissionCodes
    role.dataScope = body.dataScope ?? role.dataScope
    role.customDeptIds = body.customDeptIds ?? role.customDeptIds
    return ok(role, config)
  }

  if (path.match(/^\/api\/roles\/[^/]+\/members$/) && method === 'GET') {
    const id = path.split('/')[3]
    const members = mockUsers.filter((u) => u.roleIds.includes(id || ''))
    return ok(members, config)
  }

  if (path.match(/^\/api\/roles\/[^/]+\/members$/) && method === 'POST') {
    const id = path.split('/')[3] || ''
    const userIds = (body.userIds || []) as string[]
    const role = mockRoles.find((r) => r.id === id)
    for (const u of mockUsers) {
      if (userIds.includes(u.id) && !u.roleIds.includes(id)) {
        u.roleIds.push(id)
        if (role && !u.roleNames.includes(role.name)) u.roleNames.push(role.name)
      }
    }
    return ok(true, config)
  }

  if (path.match(/^\/api\/roles\/[^/]+\/members\/[^/]+$/) && method === 'DELETE') {
    const parts = path.split('/')
    const roleId = parts[3] || ''
    const userId = parts[5] || ''
    const user = mockUsers.find((u) => u.id === userId)
    const role = mockRoles.find((r) => r.id === roleId)
    if (user) {
      user.roleIds = user.roleIds.filter((r) => r !== roleId)
      if (role) user.roleNames = user.roleNames.filter((n) => n !== role.name)
    }
    return ok(true, config)
  }

  if (path.startsWith('/api/roles/') && method === 'PUT') {
    const id = path.split('/').pop()
    const target = mockRoles.find((r) => r.id === id)
    if (!target) return fail(404, '角色不存在', config)
    Object.assign(target, body)
    return ok(target, config)
  }

  if (path.startsWith('/api/roles/') && method === 'DELETE') {
    const id = path.split('/').pop()
    const idx = mockRoles.findIndex((r) => r.id === id)
    if (idx >= 0) {
      if (mockRoles[idx]?.isSuper) return fail(400, '超级管理员角色禁止删除', config)
      mockRoles.splice(idx, 1)
    }
    return ok(null, config)
  }

  // ==================== Depts ====================
  if (path === '/api/depts/quick-search' && method === 'GET') {
    const kw = String(params.keyword || '').trim().toLowerCase()
    const list = mockDepts
      .filter((d) => !kw || d.name.toLowerCase().includes(kw) || d.leaderName.toLowerCase().includes(kw))
      .slice(0, 4)
      .map((d) => ({
        id: d.id,
        title: d.name,
        subtitle: `负责人：${d.leaderName} · ${d.code}`,
        path: '/system/dept',
        query: { keyword: d.name },
      }))
    return ok(list, config)
  }

  if (path === '/api/depts' && method === 'GET') {
    const withCounts = mockDepts.map((d) => {
      const directCount = mockUsers.filter((u) => u.deptId === d.id).length
      const baseMemberCount = d.id === 'd-root' ? 186 : d.id === 'd-clinical' ? 92 : d.id === 'd-tech' ? 54 : d.id === 'd-admin' ? 40 : 24 + directCount
      return {
        ...d,
        memberCount: baseMemberCount,
      }
    })
    return ok(withCounts, config)
  }

  if (path === '/api/depts' && method === 'POST') {
    const created: MockDept = {
      id: `d-${Date.now()}`,
      parentId: body.parentId ?? 'd-root',
      name: String(body.name || ''),
      code: String(body.code || `DEPT_${Date.now().toString().slice(-4)}`),
      leaderName: String(body.leaderName || '待定'),
      phone: String(body.phone || ''),
      sort: Number(body.sort ?? 1),
      status: Number(body.status ?? 1),
      deptType: String(body.deptType || 'medical'),
      remark: body.remark,
      createTime: new Date().toISOString().slice(0, 16).replace('T', ' '),
    }
    mockDepts.push(created)
    return ok(created, config)
  }

  if (path.startsWith('/api/depts/') && method === 'PUT') {
    const id = path.split('/').pop()
    const target = mockDepts.find((d) => d.id === id)
    if (!target) return fail(404, '科室不存在', config)
    if (body.parentId === id) return fail(400, '上级科室不能设为自己', config)
    Object.assign(target, body)
    return ok(target, config)
  }

  if (path.startsWith('/api/depts/') && method === 'DELETE') {
    const id = path.split('/').pop()
    const hasChild = mockDepts.some((d) => d.parentId === id)
    if (hasChild) return fail(400, '存在下级科室，请先移除或迁移子节点', config)
    const hasMember = mockUsers.some((u) => u.deptId === id)
    if (hasMember) return fail(400, '该科室下仍存在关联人员，请先调离后再删除', config)
    const idx = mockDepts.findIndex((d) => d.id === id)
    if (idx >= 0) mockDepts.splice(idx, 1)
    return ok(null, config)
  }

  // ==================== Menus ====================
  if (path === '/api/menus' && method === 'GET') {
    return ok(mockMenus, config)
  }

  if (path === '/api/menus' && method === 'POST') {
    const created: MenuNode = {
      id: `m-${Date.now()}`,
      parentId: body.parentId || null,
      type: body.type || 'menu',
      title: String(body.title || '新菜单'),
      icon: String(body.icon || 'Circle'),
      path: String(body.path || '/new-page'),
      component: String(body.component || 'views/dashboard/index.vue'),
      sort: Number(body.sort ?? 1),
      visible: body.visible ?? true,
      keepAlive: body.keepAlive ?? true,
      status: Number(body.status ?? 1),
      permissions: body.permissions || [],
      children: [],
    }
    if (created.parentId) {
      const parent = findMenuById(mockMenus, created.parentId)
      if (parent) {
        parent.children = parent.children || []
        parent.children.push(created)
      }
    } else {
      mockMenus.push(created)
    }
    return ok(created, config)
  }

  if (path.startsWith('/api/menus/') && method === 'PUT') {
    const id = path.split('/').pop() || ''
    const target = findMenuById(mockMenus, id)
    if (!target) return fail(404, '菜单不存在', config)
    Object.assign(target, body)
    return ok(target, config)
  }

  if (path.startsWith('/api/menus/') && method === 'DELETE') {
    const id = path.split('/').pop() || ''
    removeMenuById(mockMenus, id)
    return ok(null, config)
  }

  // ==================== Messages ====================
  if (path === '/api/messages/mine' && method === 'GET') {
    return ok({ records: mockMyNotices }, config)
  }

  if (path === '/api/messages/quick-search' && method === 'GET') {
    const kw = String(params.keyword || '').trim().toLowerCase()
    const list = mockMessagesAll
      .filter((m) => !kw || m.title.toLowerCase().includes(kw))
      .slice(0, 3)
      .map((m) => ({
        id: m.id,
        title: m.title,
        subtitle: `${m.targetLabel} · ${m.createTime}`,
        path: '/message',
        query: { keyword: m.title },
      }))
    return ok(list, config)
  }

  if (path === '/api/messages/read-all' && method === 'POST') {
    mockMyNotices.forEach((n) => {
      n.read = true
    })
    return ok(true, config)
  }

  if (path === '/api/messages/clear-read' && method === 'DELETE') {
    for (let i = mockMyNotices.length - 1; i >= 0; i--) {
      if (mockMyNotices[i]?.read) mockMyNotices.splice(i, 1)
    }
    return ok(true, config)
  }

  if (path.match(/^\/api\/messages\/[^/]+\/read$/) && method === 'POST') {
    const id = path.split('/')[3]
    const item = mockMyNotices.find((n) => n.id === id)
    if (item) item.read = true
    return ok(true, config)
  }

  if (path === '/api/messages' && method === 'GET') {
    const kw = String(params.keyword || '').trim().toLowerCase()
    const category = params.category ? String(params.category) : ''
    const status = params.status ? String(params.status) : ''
    const list = mockMessagesAll.filter((m) => {
      if (kw && !m.title.toLowerCase().includes(kw)) return false
      if (category && m.category !== category) return false
      if (status && m.status !== status) return false
      return true
    })
    return ok({ records: list, total: list.length, current: 1, size: 20 }, config)
  }

  if (path === '/api/messages' && method === 'POST') {
    const created: MockMessageRecord = {
      id: `msg-${Date.now()}`,
      title: String(body.title || ''),
      content: String(body.content || ''),
      category: body.category || 'notice',
      targetType: body.targetType || 'all',
      targetLabel: String(body.targetLabel || '全体成员'),
      readCount: 1,
      totalCount: body.targetType === 'all' ? 186 : 24,
      status: 'sent',
      senderName: '陈明远',
      createTime: new Date().toISOString().slice(0, 16).replace('T', ' '),
      unreadUsers: [{ id: 'u-3', name: '李娜', deptName: '神经外科' }],
    }
    mockMessagesAll.unshift(created)
    mockMyNotices.unshift({
      id: `mn-${Date.now()}`,
      title: created.title,
      summary: created.content.slice(0, 40),
      category: created.category,
      senderName: created.senderName,
      createTime: '刚刚',
      read: false,
      actionPath: '/message',
    })
    return ok(created, config)
  }

  if (path.match(/^\/api\/messages\/[^/]+\/withdraw$/) && method === 'POST') {
    const id = path.split('/')[3]
    const msg = mockMessagesAll.find((m) => m.id === id)
    if (msg) msg.status = 'withdrawn'
    return ok(msg, config)
  }

  if (path.match(/^\/api\/messages\/[^/]+\/republish$/) && method === 'POST') {
    const id = path.split('/')[3]
    const msg = mockMessagesAll.find((m) => m.id === id)
    if (msg) msg.status = 'sent'
    return ok(msg, config)
  }

  if (path.startsWith('/api/messages/') && method === 'DELETE') {
    const id = path.split('/').pop()
    const idx = mockMessagesAll.findIndex((m) => m.id === id)
    if (idx >= 0) mockMessagesAll.splice(idx, 1)
    return ok(null, config)
  }

  // ==================== Articles ====================
  if (path === '/api/articles/draft' && method === 'GET') {
    return ok(mockArticleDraft, config)
  }

  if (path === '/api/articles' && method === 'POST') {
    Object.assign(mockArticleDraft, body, {
      autoSavedAt: new Date().toTimeString().slice(0, 5),
    })
    return ok(mockArticleDraft, config)
  }

  // ==================== Dashboard & Screen ====================
  if (path === '/api/dashboard/stats' && method === 'GET') {
    const range = String(params.range || '7d')
    const factor = range === 'today' ? 0.25 : range === '30d' ? 3.8 : 1
    return ok(
      {
        kpis: [
          { title: '总用户数', value: Math.round(12840 * (range === 'today' ? 1 : 1)), trend: '12.4%', trendType: 'up', trendLabel: '较上周', icon: 'Users', tone: 'primary' },
          { title: '今日订单', value: Math.round(326 * factor), trend: '5.2%', trendType: 'up', trendLabel: '较昨日', icon: 'ShoppingCart', tone: 'indigo' },
          { title: '本月营收', value: Math.round(482900 * (range === 'today' ? 0.12 : 1)), prefix: '¥', trend: '1.8%', trendType: 'down', trendLabel: '较上月', icon: 'CircleDollarSign', tone: 'success' },
          { title: '待办审批', value: 14, trend: '3 项加急处理', trendType: 'neutral', trendLabel: '', icon: 'ClipboardCheck', tone: 'warning' },
        ],
        trend: {
          dates: range === 'today' ? ['00:00', '04:00', '08:00', '12:00', '16:00', '20:00', '24:00'] : ['周一', '周二', '周三', '周四', '周五', '周六', '周日'],
          visits: range === 'today' ? [120, 90, 260, 480, 520, 410, 290] : [260, 490, 320, 820, 610, 510, 890],
          orders: range === 'today' ? [45, 32, 96, 180, 210, 165, 110] : [140, 230, 190, 420, 360, 295, 480],
        },
        channels: [
          { name: '直接访问', value: 42 },
          { name: '搜索引擎', value: 28 },
          { name: '社媒推广', value: 18 },
          { name: '其他渠道', value: 12 },
        ],
        todos: [
          { id: 't-1', name: '新用户实名认证审批', type: '审核', status: '待审批', tone: 'warning', time: '10分钟前', path: '/system/user' },
          { id: 't-2', name: '退款订单审核 #8291', type: '财务', status: '处理中', tone: 'info', time: '1小时前', path: '/message' },
          { id: 't-3', name: '系统安全漏洞排查', type: '运维', status: '待审批', tone: 'warning', time: '2小时前', path: '/system/role' },
          { id: 't-4', name: '周度数据备份归档', type: '数据', status: '已完成', tone: 'success', time: '今天 09:30', path: '/system/dict' },
        ],
      },
      config,
    )
  }

  return null
}
