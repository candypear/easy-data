import { http, type PageResult } from '@/core/http'

export interface SqlExecuteResult {
  queryId: string
  execLogId?: number
  status: string
  columns: Array<{ name: string; label: string; typeName: string; jdbcType: number }>
  rows: Array<Record<string, unknown>>
  rowCount: number
  truncated: boolean
  maxRows: number
  durationMs: number
  message?: string
}

export interface SqlExecLogItem {
  id: number
  queryId: string
  userId: number
  userName?: string
  execMode: string
  requestId?: number
  taskId?: number
  datasourceId: number
  datasourceName?: string
  sqlText: string
  status: string
  rowCount: number
  durationMs: number
  errorMsg?: string
  clientIp?: string
  createTime: string
}

export interface SqlDraftItem {
  id: number
  taskId?: number | null
  title: string
  datasourceId?: number | null
  sqlText?: string
  sortNo?: number
  updateTime?: string
}

export type PipelineStepType =
  | 'FILTER'
  | 'DEDUP'
  | 'GROUP_AGG'
  | 'SORT'
  | 'MASK'
  | 'SELECT_REORDER'
  | 'RENAME'

export interface PipelineStep {
  stepId: string
  type: PipelineStepType
  enabled: boolean
  config: Record<string, unknown>
}

export interface PipelineColumnSchema {
  name: string
  originColumn: string
  dataType: string
  masked: boolean
  maskPreset?: string | null
}

export interface SensitiveWarningItem {
  columnName: string
  originColumn: string
  sensitiveType: string
  recommendedPreset: string
  reason: string
  sampleHitRate?: number | null
}

export interface PipelinePreviewResult {
  columns: PipelineColumnSchema[]
  rows: Array<Record<string, unknown>>
  rawRowCount: number
  finalRowCount: number
  truncated: boolean
  errors: Array<{ stepId: string; stepType: string; message: string }>
  orderWarnings: string[]
  sensitiveWarnings: SensitiveWarningItem[]
  exemptRequired: boolean
  durationMs: number
}

export interface ExportJobItem {
  exportRecordId: number
  requestId: number
  taskId: number
  nodeId: string
  fileFormat: string
  jobStatus: 'QUEUED' | 'RUNNING' | 'SUCCESS' | 'FAILED'
  progressPct: number
  stageMsg?: string
  errorMsg?: string
  rawRowCount: number
  finalRowCount: number
  fileSize: number
  fileSha256?: string
  releaseStatus: string
  sensitiveWarnings?: SensitiveWarningItem[]
  exemptReason?: string
  durationMs: number
  createTime?: string
}

export interface MaskPresetItem {
  code: string
  name: string
  category: string
  example: string
  description: string
}

export const sqlWorkbenchApi = {
  execute: (payload: {
    queryId?: string
    datasourceId: number
    sqlText: string
    execMode: 'EXPLORE' | 'TASK_PREVIEW'
    taskId?: number | null
    maxRows?: number
  }) => http.post<SqlExecuteResult>('/api/sql-workbench/execute', payload),
  executeAsync: (payload: {
    queryId?: string
    datasourceId: number
    sqlText: string
    execMode: 'EXPLORE' | 'TASK_PREVIEW'
    taskId?: number | null
    maxRows?: number
  }) => http.post<SqlExecuteResult>('/api/sql-workbench/execute-async', payload),
  getAsyncResult: (queryId: string) =>
    http.get<SqlExecuteResult>(`/api/sql-workbench/execute-async/${encodeURIComponent(queryId)}`, {
      _silent: true,
    }),
  cancel: (queryId: string) =>
    http.post<void>('/api/sql-workbench/cancel', { queryId }),
  history: (params: Record<string, unknown>) =>
    http.get<PageResult<SqlExecLogItem>>('/api/sql-workbench/history', { params }),
  listDrafts: (taskId?: number | null) =>
    http.get<SqlDraftItem[]>('/api/sql-workbench/drafts', { params: taskId ? { taskId } : {} }),
  saveDraft: (payload: {
    id?: number
    taskId?: number | null
    title: string
    datasourceId?: number | null
    sqlText: string
    mode?: string
  }) => http.post<SqlDraftItem>('/api/sql-workbench/drafts', payload),
  deleteDraft: (id: number | string) =>
    http.delete<void>(`/api/sql-workbench/drafts/${id}`),
  lockForPipeline: (payload: {
    taskId: number
    datasourceId: number
    sqlText: string
    execLogId?: number
    execMode: 'TASK_PREVIEW'
  }) =>
    http.post<{ taskId: number; datasourceId: number; sqlText: string; execLogId?: number }>(
      '/api/sql-workbench/lock-for-pipeline',
      payload,
    ),
}

export const pipelineApi = {
  preview: (payload: { taskId: number; steps: PipelineStep[]; maxRows?: number }) =>
    http.post<PipelinePreviewResult>('/api/pipelines/preview', payload),
  submitExportJob: (payload: {
    taskId: number
    fileFormat: 'XLSX' | 'CSV'
    steps: PipelineStep[]
    confirmExempt?: boolean
    exemptReason?: string
  }) => http.post<ExportJobItem>('/api/pipelines/export-jobs', payload),
  getExportJob: (exportRecordId: number | string) =>
    http.get<ExportJobItem>(`/api/pipelines/export-jobs/${exportRecordId}`, { _silent: true }),
  maskPresets: () => http.get<MaskPresetItem[]>('/api/pipelines/mask-presets'),
}
