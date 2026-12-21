import { http } from '@/core/http'
import { downloadFile } from '@/core/http/download'
import type { DeptForm, DeptItem } from '@/views/system/dept/types'

export type DeptImportMode = 'UPSERT' | 'INSERT_ONLY'

export interface DeptExportPayload {
  name?: string
  leaderName?: string
  status?: number | null
  filename?: string
  includeAncestors?: boolean
}

export interface DeptImportRow {
  rowNum: number
  code: string
  name: string
  parentCode: string
  resolvedParentName?: string
  oldParentCode?: string
  deptType: string
  deptTypeLabel?: string
  leaderUsername?: string
  leaderName?: string
  phone?: string
  sort: number
  status: number
  remark?: string
  action: 'CREATE' | 'UPDATE' | 'MOVE' | 'SKIP' | 'ERROR'
  errors: string[]
  warnings: string[]
}

export interface DeptImportPreview {
  mode: DeptImportMode
  totalCount: number
  createCount: number
  updateCount: number
  moveCount: number
  skipCount: number
  errorCount: number
  canCommit: boolean
  rows: DeptImportRow[]
}

export interface DeptImportResult {
  createdCount: number
  updatedCount: number
  movedCount: number
  skippedCount: number
  totalProcessed: number
}

export const deptApi = {
  listAll: () => http.get<DeptItem[]>('/api/depts'),
  create: (data: DeptForm) => http.post<DeptItem>('/api/depts', data),
  update: (id: string, data: DeptForm) => http.put<DeptItem>(`/api/depts/${id}`, data),
  remove: (id: string) => http.delete<void>(`/api/depts/${id}`),
  downloadTemplate: () =>
    downloadFile('/api/depts/import/template', { method: 'GET', filename: '科室导入模板.xlsx' }),
  exportExcel: (data: DeptExportPayload = {}) =>
    downloadFile('/api/depts/export', {
      method: 'POST',
      data,
      filename: `${data.filename || '组织架构科室'}.xlsx`,
    }),
  previewImport: (file: File, mode: DeptImportMode) => {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('mode', mode)
    return http.post<DeptImportPreview>('/api/depts/import/preview', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
  commitImport: (file: File, mode: DeptImportMode) => {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('mode', mode)
    return http.post<DeptImportResult>('/api/depts/import/commit', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
}
