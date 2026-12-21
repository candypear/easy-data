import { createCrudApi, http, type PageResult } from '@/core/http'
import type { RoleForm, RoleItem, RolePermissionPayload, RoleQuery } from '@/views/system/role/types'
import type { UserItem } from '@/views/system/user/types'

export const roleApi = {
  ...createCrudApi<RoleItem, RoleQuery, RoleForm>('/api/roles'),
  listAll: async (): Promise<RoleItem[]> => {
    const res = await http.get<PageResult<RoleItem>>('/api/roles', {
      params: { current: 1, size: 200 },
    })
    return res?.records || []
  },
  savePermissions: (id: string, payload: RolePermissionPayload) =>
    http.put(`/api/roles/${id}/permissions`, payload),
  getMembers: (id: string) => http.get<UserItem[]>(`/api/roles/${id}/members`),
  addMembers: (id: string, userIds: string[]) =>
    http.post(`/api/roles/${id}/members`, { userIds }),
  removeMember: (id: string, userId: string) =>
    http.delete(`/api/roles/${id}/members/${userId}`),
}
