import type { AxiosResponse } from 'axios'
import { http } from './index'

export type EntityId = string | number

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export interface CrudApi<T, Query = Record<string, unknown>, Form = Partial<T>> {
  list: (params?: Query) => Promise<PageResult<T>>
  detail: (id: EntityId) => Promise<T>
  create: (data: Form) => Promise<T>
  update: (id: EntityId, data: Form) => Promise<T>
  remove: (id: EntityId) => Promise<void>
  batchRemove: (ids: EntityId[]) => Promise<void>
  exportFile: (payload?: Record<string, unknown>) => Promise<AxiosResponse<Blob>>
}

export function createCrudApi<T, Query = Record<string, unknown>, Form = Partial<T>>(
  baseUrl: string,
): CrudApi<T, Query, Form> {
  return {
    list: (params?: Query) => http.get<PageResult<T>>(baseUrl, { params }),
    detail: (id: EntityId) => http.get<T>(`${baseUrl}/${id}`),
    create: (data: Form) => http.post<T>(baseUrl, data),
    update: (id: EntityId, data: Form) => http.put<T>(`${baseUrl}/${id}`, data),
    remove: (id: EntityId) => http.delete<void>(`${baseUrl}/${id}`),
    batchRemove: (ids: EntityId[]) =>
      http.delete<void>(`${baseUrl}/batch`, { data: { ids } }),
    exportFile: (payload?: Record<string, unknown>) =>
      http.post<AxiosResponse<Blob>>(`${baseUrl}/export`, payload, { responseType: 'blob' }),
  }
}
