import { downloadFile, http, type PageResult } from '@/core/http'
import type { PipelineColumnSchema, SensitiveWarningItem, SqlExecLogItem } from './sql-workbench'
import type { WfTimeline } from './workflow'

export interface DataDownloadLogItem {
  id: number
  exportRecordId: number
  requestNo?: string
  requestTitle?: string
  downloaderId: number
  downloaderName: string
  downloadTime: string
  clientIp?: string
  fileSha256?: string
  result: 'SUCCESS' | 'DENIED'
  denyReason?: string
}

export interface ArchiveRecordItem {
  id: number
  requestId: number
  requestNo?: string
  requestTitle?: string
  requestStatus?: string
  purposeType?: string
  sensitiveLevel?: string
  applicantId?: number
  applicantName?: string
  deptId?: number
  deptName?: string
  taskId: number
  nodeId: string
  datasourceId: number
  datasourceName?: string
  operatorId: number
  operatorName?: string
  sqlText: string
  pipelineStepsJson?: string
  rawRowCount: number
  finalRowCount: number
  fileFormat: string
  fileSize: number
  fileSha256?: string
  releaseStatus: 'PENDING_REVIEW' | 'RELEASED' | 'EXPIRED'
  fileExpired: boolean
  downloadable: boolean
  expireTime?: string
  downloadCount: number
  maxDownloads: number
  hasExempt: boolean
  sensitiveWarnings?: SensitiveWarningItem[]
  exemptReason?: string
  exemptOperatorName?: string
  exemptTime?: string
  durationMs: number
  archivedAt?: string
  createTime: string
  timeline?: WfTimeline
  downloadLogs?: DataDownloadLogItem[]
}

export interface ArchivePreviewData {
  exportRecordId: number
  columns: PipelineColumnSchema[]
  rows: Array<Record<string, unknown>>
  rowCount: number
  sensitivePlain: boolean
  doubleMasked: boolean
  fileExpired: boolean
}

export interface AuditOperationLogItem {
  id: number
  operatorId: number
  operatorName: string
  module: string
  action: string
  targetType?: string
  targetId?: string
  detailJson?: string
  traceId?: string
  clientIp?: string
  result: string
  errorMsg?: string
  createTime: string
}

export interface AuditLoginLogItem {
  id: number
  userId?: number
  username: string
  clientIp?: string
  userAgent?: string
  status: number
  message?: string
  createTime: string
}

export const archiveApi = {
  list: (params: Record<string, unknown>) =>
    http.get<PageResult<ArchiveRecordItem>>('/api/archives', { params }),
  detail: (id: number | string) =>
    http.get<ArchiveRecordItem>(`/api/archives/${id}`),
  preview: (id: number | string) =>
    http.get<ArchivePreviewData>(`/api/archives/${id}/preview`),
  previewSensitive: (id: number | string, reason: string) =>
    http.post<ArchivePreviewData>(`/api/archives/${id}/preview-sensitive`, { reason }),
  download: (id: number | string) =>
    downloadFile(`/api/archives/${id}/download`, { method: 'GET' }),
  manualArchive: (id: number | string) =>
    http.post<void>(`/api/archives/${id}/archive`),
}

export const auditLogApi = {
  operationLogs: (params: Record<string, unknown>) =>
    http.get<PageResult<AuditOperationLogItem>>('/api/audit-logs', { params }),
  loginLogs: (params: Record<string, unknown>) =>
    http.get<PageResult<AuditLoginLogItem>>('/api/audit-logs/logins', { params }),
  sqlLogs: (params: Record<string, unknown>) =>
    http.get<PageResult<SqlExecLogItem>>('/api/audit-logs/sql', { params }),
  downloadLogs: (params: Record<string, unknown>) =>
    http.get<PageResult<DataDownloadLogItem>>('/api/audit-logs/downloads', { params }),
  exportExcel: (payload: Record<string, unknown>) =>
    downloadFile('/api/audit-logs/export', { method: 'POST', data: payload }),
}
