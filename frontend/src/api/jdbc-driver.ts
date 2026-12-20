import { http, type PageResult } from '@/core/http'

export interface JdbcDriverItem {
  id: number
  name: string
  dbType: string
  driverVersion: string
  driverClass: string
  jarPath?: string
  jarSha256?: string
  extraJarsJson?: string
  jdbcUrlTemplate?: string
  defaultPort?: number
  status: number
  referencedCount?: number
  remark?: string
  createTime?: string
  updateTime?: string
}

export interface JdbcDriverTemplate {
  dbType: string
  label: string
  driverClass: string
  jdbcUrlTemplate: string
  defaultPort: number
  validationQuery: string
}

export const jdbcDriverApi = {
  list: (params: Record<string, unknown>) =>
    http.get<PageResult<JdbcDriverItem>>('/api/jdbc-drivers', { params }),
  detail: (id: number | string) =>
    http.get<JdbcDriverItem>(`/api/jdbc-drivers/${id}`),
  templates: () =>
    http.get<JdbcDriverTemplate[]>('/api/jdbc-drivers/templates'),
  upload: (formData: FormData) =>
    http.post<JdbcDriverItem>('/api/jdbc-drivers', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),
  update: (id: number | string, formData: FormData) =>
    http.put<JdbcDriverItem>(`/api/jdbc-drivers/${id}`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),
  remove: (id: number | string) =>
    http.delete<void>(`/api/jdbc-drivers/${id}`),
}
