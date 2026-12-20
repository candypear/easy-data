import { http, type PageResult } from '@/core/http'

export type FlowNodeType = 'START' | 'APPROVER' | 'CC' | 'ROUTE' | 'CONDITION' | 'EXPORT'

export interface FlowNode {
  nodeId: string
  nodeType: FlowNodeType
  nodeName: string
  priority?: number
  isDefault?: boolean
  config: Record<string, unknown>
  conditionNodes?: FlowNode[]
  childNode: FlowNode | null
}

export interface WfDefinitionItem {
  id: number
  code: string
  name: string
  groupName: string
  icon: string
  description?: string
  starterScopeJson?: string
  adminUserIds?: string
  publishedVersionId?: number
  publishedVersionNo?: number
  draftVersionId?: number
  latestVersionNo?: number
  hasUnpublishedChanges?: boolean
  status: number
  baseConfigJson?: string
  formJson?: string
  flowJson?: string
  advancedConfigJson?: string
  createTime?: string
  updateTime?: string
}

export interface WfVersionItem {
  id: number
  definitionId: number
  versionNo: number
  status: number
  publishTime?: string
  publisherName?: string
  createTime?: string
}

export interface WfValidateResult {
  valid: boolean
  errors: Array<{ nodeId: string; message: string }>
}

export interface UserBrief {
  id: number
  username: string
  realName: string
  deptName?: string
}

export interface WfPreviewNode {
  nodeId: string
  nodeType: FlowNodeType
  nodeName: string
  assigneeType?: string
  dispatchMode?: string
  multiMode?: string
  initiatorSelect: boolean
  selectMode?: 'SINGLE' | 'MULTIPLE'
  selectRequired?: boolean
  releaseTiming?: string
  resolvedUsers?: UserBrief[]
  candidates?: UserBrief[]
  candidateRoleNames?: string[]
  summary?: string
}

export interface WfTaskItem {
  id: number
  instanceId: number
  requestId: number
  requestNo?: string
  requestTitle?: string
  applicantId?: number
  applicantName?: string
  deptName?: string
  purposeType?: string
  sensitiveLevel?: string
  datasourceId?: number
  definitionName?: string
  roundNo: number
  nodeId: string
  nodeName: string
  nodeType: 'APPROVER' | 'EXPORT'
  assigneeId?: number | null
  assigneeName?: string
  candidateRoleIds?: string
  multiMode?: string
  status: string
  comment?: string
  handleTime?: string
  dueTime?: string
  lockedDsId?: number
  lockedSqlText?: string
  allowReturn?: boolean
  createTime?: string
}

export interface WfCcRecordItem {
  id: number
  instanceId: number
  requestId?: number
  requestNo?: string
  requestTitle?: string
  applicantName?: string
  definitionName?: string
  roundNo: number
  nodeId: string
  nodeName: string
  isRead: number
  readTime?: string
  createTime?: string
}

export interface WfReturnTarget {
  nodeId: string
  nodeName: string
  nodeType: string
  roundNo?: number
  lastHandlerName?: string
  lastHandleTime?: string
}

export interface WfTimeline {
  instanceId: number
  requestId: number
  definitionId: number
  definitionName: string
  versionNo?: number
  currentNodeId?: string
  currentNodeName?: string
  roundNo: number
  status: string
  finishTime?: string
  activeTasks: WfTaskItem[]
  logs: Array<{
    id: number
    roundNo: number
    taskId?: number
    nodeId: string
    nodeName?: string
    targetNodeId?: string
    targetNodeName?: string
    operatorId: number
    operatorName: string
    action: string
    fromStatus?: string
    toStatus?: string
    comment?: string
    createTime: string
  }>
}

export const workflowApi = {
  listDefinitions: (params: Record<string, unknown>) =>
    http.get<PageResult<WfDefinitionItem>>('/api/workflows/definitions', { params }),
  availableDefinitions: () =>
    http.get<WfDefinitionItem[]>('/api/workflows/definitions/available'),
  getDefinition: (id: number | string) =>
    http.get<WfDefinitionItem>(`/api/workflows/definitions/${id}`),
  createDefinition: (data: Record<string, unknown>) =>
    http.post<WfDefinitionItem>('/api/workflows/definitions', data),
  saveDraft: (id: number | string, data: Record<string, unknown>) =>
    http.put<WfDefinitionItem>(`/api/workflows/definitions/${id}/draft`, data),
  validateDefinition: (id: number | string) =>
    http.post<WfValidateResult>(`/api/workflows/definitions/${id}/validate`),
  publishDefinition: (id: number | string) =>
    http.post<WfVersionItem>(`/api/workflows/definitions/${id}/publish`),
  copyDefinition: (id: number | string) =>
    http.post<WfDefinitionItem>(`/api/workflows/definitions/${id}/copy`),
  updateStatus: (id: number | string, status: number) =>
    http.put<void>(`/api/workflows/definitions/${id}/status`, { status }),
  deleteDefinition: (id: number | string) =>
    http.delete<void>(`/api/workflows/definitions/${id}`),
  listVersions: (id: number | string) =>
    http.get<WfVersionItem[]>(`/api/workflows/definitions/${id}/versions`),
  previewNodes: (payload: {
    definitionId?: number | string
    versionId?: number | string
    flowJson?: FlowNode
    formValues?: Record<string, unknown>
  }) => http.post<WfPreviewNode[]>('/api/workflows/preview-nodes', payload),
  todoTasks: (params: Record<string, unknown>) =>
    http.get<PageResult<WfTaskItem>>('/api/workflows/tasks/todo', { params }),
  doneTasks: (params: Record<string, unknown>) =>
    http.get<PageResult<WfTaskItem>>('/api/workflows/tasks/done', { params }),
  ccRecords: (params: Record<string, unknown>) =>
    http.get<PageResult<WfCcRecordItem>>('/api/workflows/tasks/cc', { params }),
  markCcRead: (ccId: number | string) =>
    http.post<void>(`/api/workflows/tasks/cc/${ccId}/read`),
  approveTask: (taskId: number | string, comment?: string) =>
    http.post<void>(`/api/workflows/tasks/${taskId}/approve`, { comment }),
  rejectTask: (taskId: number | string, comment: string) =>
    http.post<void>(`/api/workflows/tasks/${taskId}/reject`, { comment }),
  returnTargets: (taskId: number | string) =>
    http.get<WfReturnTarget[]>(`/api/workflows/tasks/${taskId}/return-targets`),
  returnTask: (taskId: number | string, targetNodeId: string, comment: string) =>
    http.post<void>(`/api/workflows/tasks/${taskId}/return`, { targetNodeId, comment }),
  transferTask: (taskId: number | string, targetUserId: number, comment?: string) =>
    http.post<void>(`/api/workflows/tasks/${taskId}/transfer`, { targetUserId, comment }),
  addSignTask: (taskId: number | string, mode: 'BEFORE' | 'AFTER', targetUserIds: number[], comment?: string) =>
    http.post<void>(`/api/workflows/tasks/${taskId}/add-sign`, { mode, targetUserIds, comment }),
  getTimeline: (instanceId: number | string) =>
    http.get<WfTimeline>(`/api/workflows/instances/${instanceId}/timeline`),
}
