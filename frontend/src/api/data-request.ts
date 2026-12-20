import { http, type PageResult } from '@/core/http'
import type { WfTimeline } from './workflow'

export interface DataRequestAttachItem {
  id: number
  fileName: string
  fileSize: number
  mimeType?: string
  downloadUrl: string
  createTime?: string
}

export interface DataRequestExportFileItem {
  exportRecordId: number
  nodeId: string
  fileFormat: string
  fileSize: number
  finalRowCount: number
  releaseStatus: 'PENDING_REVIEW' | 'RELEASED' | 'EXPIRED'
  downloadable: boolean
  downloadUrl?: string | null
  expireTime?: string
  downloadCount: number
  maxDownloads: number
  createTime?: string
}

export interface DataRequestItem {
  id: number
  requestNo: string
  title: string
  applicantId: number
  applicantName?: string
  deptId: number
  deptName?: string
  definitionId: number
  definitionName?: string
  versionId?: number
  purposeType: string
  datasourceId?: number | null
  datasourceName?: string
  dateStart: string
  dateEnd: string
  objectDesc?: string
  fieldDesc: string
  sensitiveLevel: 'NONE' | 'MASKED' | 'PLAIN'
  exportFormat: 'XLSX' | 'CSV'
  expectDate?: string | null
  extraFormJson?: string
  status: string
  instanceId?: number
  currentNodeId?: string
  currentNodeName?: string
  roundNo?: number
  submitTime?: string
  archivedAt?: string
  createTime?: string
  updateTime?: string
  attachments?: DataRequestAttachItem[]
  exportFiles?: DataRequestExportFileItem[]
  timeline?: WfTimeline
}

export const dataRequestApi = {
  list: (params: Record<string, unknown>) =>
    http.get<PageResult<DataRequestItem>>('/api/data-requests', { params }),
  detail: (id: number | string) =>
    http.get<DataRequestItem>(`/api/data-requests/${id}`),
  create: (data: Record<string, unknown>) =>
    http.post<DataRequestItem>('/api/data-requests', data),
  update: (id: number | string, data: Record<string, unknown>) =>
    http.put<DataRequestItem>(`/api/data-requests/${id}`, data),
  submit: (id: number | string, selectedAssignees?: Record<string, number[]>) =>
    http.post<DataRequestItem>(`/api/data-requests/${id}/submit`, { selectedAssignees }),
  withdraw: (id: number | string, comment?: string) =>
    http.post<void>(`/api/data-requests/${id}/withdraw`, { comment }),
  urge: (id: number | string, comment?: string) =>
    http.post<void>(`/api/data-requests/${id}/urge`, { comment }),
  copy: (id: number | string) =>
    http.post<DataRequestItem>(`/api/data-requests/${id}/copy`),
  remove: (id: number | string) =>
    http.delete<void>(`/api/data-requests/${id}`),
}
