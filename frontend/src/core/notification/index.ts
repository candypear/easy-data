import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { http } from '@/core/http'
import { discrete } from '@/core/theme/discrete'

export type NoticeCategory = 'notice' | 'todo' | 'announcement'

export interface UserNoticeItem {
  id: string | number
  title: string
  summary: string
  category: NoticeCategory
  senderName: string
  createTime: string
  read: boolean
  actionPath?: string
}

export interface NotificationRealtimeAdapter {
  connect: (onMessage: (item: UserNoticeItem) => void) => void
  disconnect: () => void
}

let customRealtimeAdapter: NotificationRealtimeAdapter | null = null

export function registerNotificationAdapter(adapter: NotificationRealtimeAdapter) {
  customRealtimeAdapter = adapter
}

export const useNotificationStore = defineStore('admin-notification', () => {
  const items = ref<UserNoticeItem[]>([])
  const loading = ref(false)
  let pollTimer: ReturnType<typeof setInterval> | null = null
  let visibilityBound = false

  const unreadCount = computed(() => items.value.filter((i) => !i.read).length)

  async function fetchMyMessages(silent = true) {
    if (!silent) loading.value = true
    try {
      const prevIds = new Set(items.value.map((i) => i.id))
      const res = await http.get<{ records: UserNoticeItem[] }>('/api/messages/mine', {
        _silent: true,
      })
      const incoming = res.records || []
      if (items.value.length > 0) {
        const brandNew = incoming.filter((n) => !n.read && !prevIds.has(n.id))
        if (brandNew.length > 0 && brandNew[0]) {
          discrete.notification.info({
            title: '新消息提醒',
            content: brandNew[0].title,
            duration: 3500,
          })
        }
      }
      items.value = incoming
    } catch {
      // silent polling failure
    } finally {
      loading.value = false
    }
  }

  async function markRead(id: string | number) {
    const target = items.value.find((i) => i.id === id)
    if (!target || target.read) return
    await http.post(`/api/messages/${id}/read`, {}, { _silent: true })
    target.read = true
  }

  async function markAllRead() {
    await http.post('/api/messages/read-all', {}, { _silent: true })
    items.value.forEach((i) => {
      i.read = true
    })
    discrete.message.success('已全部标为已读')
  }

  async function clearRead() {
    await http.delete('/api/messages/clear-read', { _silent: true })
    items.value = items.value.filter((i) => !i.read)
    discrete.message.success('已清空已读消息')
  }

  function startPolling(intervalMs = 30000) {
    stopPolling()
    void fetchMyMessages(false)

    if (customRealtimeAdapter) {
      customRealtimeAdapter.connect((msg) => {
        items.value.unshift(msg)
        discrete.notification.info({
          title: '新消息提醒',
          content: msg.title,
          duration: 3500,
        })
      })
      return
    }

    const startTimer = () => {
      if (pollTimer) clearInterval(pollTimer)
      pollTimer = setInterval(() => {
        if (typeof document !== 'undefined' && document.hidden) return
        void fetchMyMessages(true)
      }, intervalMs)
    }

    startTimer()

    if (!visibilityBound && typeof document !== 'undefined') {
      visibilityBound = true
      document.addEventListener('visibilitychange', () => {
        if (!document.hidden && pollTimer) {
          void fetchMyMessages(true)
        }
      })
    }
  }

  function stopPolling() {
    if (pollTimer) {
      clearInterval(pollTimer)
      pollTimer = null
    }
    customRealtimeAdapter?.disconnect()
  }

  return {
    items,
    loading,
    unreadCount,
    fetchMyMessages,
    markRead,
    markAllRead,
    clearRead,
    startPolling,
    stopPolling,
  }
})
