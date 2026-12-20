import { createCrudApi, http } from '@/core/http'
import type { ImportTaskProgress } from '@/core/components'
import type { SearchResultItem } from '@/core/search'
import type { UserForm, UserItem, UserQuery } from '@/views/system/user/types'

export const userApi = {
  ...createCrudApi<UserItem, UserQuery, UserForm>('/api/users'),
  assignRoles: (id: string, roleIds: string[]) =>
    http.put(`/api/users/${id}/roles`, { roleIds }),
  batchAssignRoles: (payload: {
    userIds: string[]
    roleIds: string[]
    mode: 'append' | 'replace'
  }) => http.post('/api/users/batch-roles', payload),
  importTask: (payload: { rows: Record<string, string>[]; duplicateStrategy: 'skip' | 'overwrite' }) =>
    http.post<{ taskId: string }>('/api/users/import', payload),
  pollImportTask: (taskId: string) =>
    http.get<ImportTaskProgress>(`/api/users/import/${taskId}`, { _silent: true }),
  quickSearch: (keyword: string, signal?: AbortSignal) =>
    http.get<SearchResultItem[]>('/api/users/quick-search', { params: { keyword }, signal }),
  options: (params?: { deptId?: string | number | null; keyword?: string }) =>
    http.get<UserItem[]>('/api/users/options', { params }),
  resetPassword: (id: string | number, password?: string) =>
    http.put<void>(`/api/users/${id}/reset-password`, password ? { password } : {}),
}
