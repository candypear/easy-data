import { http } from '@/core/http'

export interface DashboardStats {
  kpis: Array<{
    title: string
    value: number
    prefix?: string
    trend: string
    trendType: 'up' | 'down' | 'neutral'
    trendLabel: string
    icon: string
    tone: 'primary' | 'indigo' | 'success' | 'warning'
  }>
  trend: {
    dates: string[]
    visits: number[]
    orders: number[]
  }
  channels: Array<{ name: string; value: number }>
  todos: Array<{
    id: string
    name: string
    type: string
    status: string
    tone: 'warning' | 'info' | 'success'
    time: string
    path: string
  }>
}

export const dashboardApi = {
  getStats: (range: 'today' | '7d' | '30d') =>
    http.get<DashboardStats>('/api/dashboard/stats', { params: { range } }),
}
