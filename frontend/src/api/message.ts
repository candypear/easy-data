import { http, type PageResult } from '@/core/http'

export interface MessageManageItem {
  id: string
  title: string
  content: string
  category: 'notice' | 'todo' | 'announcement'
  targetType: 'all' | 'dept' | 'role' | 'user'
  targetLabel: string
  readCount: number
  totalCount: number
  status: 'sent' | 'withdrawn'
  senderName: string
  createTime: string
  unreadUsers: Array<{ id: string; name: string; deptName: string }>
}

export interface PublishMessageForm {
  title: string
  content: string
  category: 'notice' | 'todo' | 'announcement'
  targetType: 'all' | 'dept' | 'role' | 'user'
  targetLabel: string
}

export const messageApi = {
  list: (params?: Record<string, unknown>) =>
    http.get<PageResult<MessageManageItem>>('/api/messages', { params }),
  publish: (data: PublishMessageForm) => http.post<MessageManageItem>('/api/messages', data),
  withdraw: (id: string) => http.post<MessageManageItem>(`/api/messages/${id}/withdraw`),
  republish: (id: string) => http.post<MessageManageItem>(`/api/messages/${id}/republish`),
  remove: (id: string) => http.delete<void>(`/api/messages/${id}`),
}
