import { http } from '@/core/http'
import type { MenuNode } from '@/core/auth'
import type { MenuFormPayload } from '@/views/system/menu/types'

export const menuApi = {
  tree: () => http.get<MenuNode[]>('/api/menus'),
  create: (data: MenuFormPayload) => http.post<MenuNode>('/api/menus', data),
  update: (id: string, data: Partial<MenuFormPayload>) => http.put<MenuNode>(`/api/menus/${id}`, data),
  remove: (id: string) => http.delete<void>(`/api/menus/${id}`),
}
