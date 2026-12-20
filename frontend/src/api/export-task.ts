import { http, type PageResult } from '@/core/http'
import type { WfTaskItem } from './workflow'

export const exportTaskApi = {
  list: (params: Record<string, unknown>) =>
    http.get<PageResult<WfTaskItem>>('/api/export-tasks', { params }),
  claim: (taskId: number | string) =>
    http.post<void>(`/api/export-tasks/${taskId}/claim`),
  release: (taskId: number | string, comment?: string) =>
    http.post<void>(`/api/export-tasks/${taskId}/release`, { comment }),
  transfer: (taskId: number | string, targetUserId: number, comment?: string) =>
    http.post<void>(`/api/export-tasks/${taskId}/transfer`, { targetUserId, comment }),
  complete: (taskId: number | string, comment?: string) =>
    http.post<void>(`/api/export-tasks/${taskId}/complete`, { comment }),
  returnTask: (taskId: number | string, targetNodeId: string, comment: string) =>
    http.post<void>(`/api/export-tasks/${taskId}/return`, { targetNodeId, comment }),
}
