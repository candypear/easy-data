import { http, type PageResult } from '@/core/http'

export interface JdbcDriverItem {
  id: number
  name: string
  dbType: string
  driverVersion: string
  driverClass: string
  urlTemplate?: string
  defaultPort?: number
  jarPaths?: string[]
  sha256?: string
  status: number
  referencedDatasourceCount?: number
  uploaderName?: string
  remark?: string
  createTime?: string
  updateTime?: string
}

export interface JdbcDriverTemplate {
  dbType: string
  label: string
  driverClass: string
  urlTemplate: string
  defaultPort: number
  testQuery?: string
  hint?: string
}

export const jdbcDriverApi = {
  list: (params: Record<string, unknown>) =>
    http.get<PageResult<JdbcDriverItem>>('/api/jdbc-drivers', { params }),
  detail: (id: number | string) =>
    http.get<JdbcDriverItem>(`/api/jdbc-drivers/${id}`),
  templates: () =>
    http.get<JdbcDriverTemplate[]>('/api/jdbc-drivers/templates'),
  upload: (formData: FormData) =>
    http.post<JdbcDriverItem>('/api/jdbc-drivers', formData),
  update: (id: number | string, formData: FormData) =>
    http.put<JdbcDriverItem>(`/api/jdbc-drivers/${id}`, formData),
  remove: (id: number | string) =>
    http.delete<void>(`/api/jdbc-drivers/${id}`),
}
