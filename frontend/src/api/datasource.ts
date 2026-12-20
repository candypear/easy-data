import { http, type PageResult } from '@/core/http'

export interface DatasourceItem {
  id: number
  name: string
  code: string
  envTag: string
  driverId: number
  driverName?: string
  dbType?: string
  host: string
  port: number
  databaseOrNs: string
  jdbcUrl: string
  username: string
  extParamsJson?: string
  maxPoolSize?: number
  queryTimeoutSec?: number
  maxPreviewRows?: number
  maxExportRows?: number
  metaSyncMode: string
  metaFilterJson?: string
  ownerUserId?: number
  ownerUserName?: string
  lastSyncTime?: string
  status: number
  remark?: string
  createTime?: string
}

export interface DatasourceGrantItem {
  targetType: 'ROLE' | 'DEPT' | 'USER'
  targetId: number
  targetName?: string
  allowRequest: number
  allowWorkbench: number
}

export interface DatasourceTestResult {
  ok: boolean
  latencyMs: number
  dbVersion?: string
  message: string
}

export interface TableMetaItem {
  id?: number
  schemaName: string
  tableName: string
  tableType: string
  tableComment?: string
  colsSynced?: number
  pinned?: boolean
  pinId?: number
  pinScope?: string
}

export interface ColumnMetaItem {
  columnName: string
  dataType: string
  columnSize?: number
  nullable?: number
  isPrimaryKey?: number
  refTargetTable?: string
  ordinalPosition?: number
  columnComment?: string
}

export interface TableColumnsResult {
  schemaName: string
  tableName: string
  fromCache: boolean
  columns: ColumnMetaItem[]
}

export const datasourceApi = {
  list: (params: Record<string, unknown>) =>
    http.get<PageResult<DatasourceItem>>('/api/datasources', { params }),
  available: (scene: 'request' | 'workbench' = 'request') =>
    http.get<DatasourceItem[]>('/api/datasources/available', { params: { scene } }),
  detail: (id: number | string) =>
    http.get<DatasourceItem>(`/api/datasources/${id}`),
  create: (data: Record<string, unknown>) =>
    http.post<DatasourceItem>('/api/datasources', data),
  update: (id: number | string, data: Record<string, unknown>) =>
    http.put<DatasourceItem>(`/api/datasources/${id}`, data),
  remove: (id: number | string) =>
    http.delete<void>(`/api/datasources/${id}`),
  test: (id: number | string) =>
    http.post<DatasourceTestResult>(`/api/datasources/${id}/test`),
  testDraft: (data: Record<string, unknown>) =>
    http.post<DatasourceTestResult>('/api/datasources/test-draft', data),
  getGrants: (id: number | string) =>
    http.get<DatasourceGrantItem[]>(`/api/datasources/${id}/grants`),
  saveGrants: (id: number | string, grants: DatasourceGrantItem[]) =>
    http.put<void>(`/api/datasources/${id}/grants`, { grants }),
  syncMetadata: (id: number | string) =>
    http.post<{ tableCount: number; columnCount: number; durationMs: number; mode: string }>(
      `/api/datasources/${id}/metadata/sync`,
    ),
  listSchemas: (id: number | string) =>
    http.get<string[]>(`/api/datasources/${id}/metadata/schemas`),
  listTables: (
    id: number | string,
    params: { mode?: 'pinned' | 'recent' | 'search'; schema?: string; keyword?: string; limit?: number },
  ) => http.get<TableMetaItem[]>(`/api/datasources/${id}/metadata/tables`, { params }),
  fetchColumns: (id: number | string, tables: string) =>
    http.get<TableColumnsResult[]>(`/api/datasources/${id}/metadata/columns`, { params: { tables } }),
  pinTable: (id: number | string, payload: { schemaName: string; tableName: string; scope: 'PERSONAL' | 'GLOBAL' }) =>
    http.post<{ id: number }>(`/api/datasources/${id}/metadata/pins`, payload),
  unpinTable: (id: number | string, pinId: number | string) =>
    http.delete<void>(`/api/datasources/${id}/metadata/pins/${pinId}`),
}
