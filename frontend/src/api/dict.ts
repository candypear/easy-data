import { http } from '@/core/http'
import type { DictItemOption } from '@/core/dict'
import type { DictItemForm, DictTypeForm, DictTypeItem } from '@/views/system/dict/types'

export const dictApi = {
  listTypes: (keyword?: string) => http.get<DictTypeItem[]>('/api/dicts/types', { params: { keyword } }),
  createType: (data: DictTypeForm) => http.post<DictTypeItem>('/api/dicts/types', data),
  updateType: (id: string, data: Partial<DictTypeForm>) => http.put<DictTypeItem>(`/api/dicts/types/${id}`, data),
  removeType: (id: string) => http.delete<void>(`/api/dicts/types/${id}`),

  listItems: (params: { dictCode: string; keyword?: string; status?: number | null }) =>
    http.get<DictItemOption[]>('/api/dicts/items', { params }),
  createItem: (data: DictItemForm) => http.post<DictItemOption>('/api/dicts/items', data),
  updateItem: (id: string, data: Partial<DictItemForm>) =>
    http.put<DictItemOption>(`/api/dicts/items/${id}`, data),
  reorderItems: (ids: string[]) => http.put<void>('/api/dicts/items/reorder', { ids }),
  removeItem: (id: string) => http.delete<void>(`/api/dicts/items/${id}`),
  refreshCache: () => http.post<void>('/api/dicts/cache/refresh'),
}
