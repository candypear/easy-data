<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { NPopover, NSwitch, NEmpty, NScrollbar } from 'naive-ui'
import AppIcon from '@/core/components/AppIcon.vue'
import { useNotificationStore, type NoticeCategory, type UserNoticeItem } from './index'

const router = useRouter()
const store = useNotificationStore()

const show = ref(false)
const activeTab = ref<'all' | NoticeCategory>('all')
const unreadOnly = ref(false)

const categoryTabs = computed(() => [
  { key: 'all' as const, label: '全部', count: store.items.length },
  {
    key: 'notice' as const,
    label: '通知',
    count: store.items.filter((i) => i.category === 'notice').length,
  },
  {
    key: 'todo' as const,
    label: '待办',
    count: store.items.filter((i) => i.category === 'todo').length,
  },
  {
    key: 'announcement' as const,
    label: '公告',
    count: store.items.filter((i) => i.category === 'announcement').length,
  },
])

const filteredList = computed(() =>
  store.items.filter((item) => {
    if (activeTab.value !== 'all' && item.category !== activeTab.value) return false
    if (unreadOnly.value && item.read) return false
    return true
  }),
)

const iconByCategory: Record<NoticeCategory, { name: string; colorClass: string }> = {
  notice: { name: 'Bell', colorClass: 'bg-primary-soft text-primary' },
  todo: { name: 'ClipboardCheck', colorClass: 'bg-amber-500/12 text-amber-600 dark:text-amber-400' },
  announcement: { name: 'Megaphone', colorClass: 'bg-sky-500/12 text-sky-600 dark:text-sky-400' },
}

async function handleItemClick(item: UserNoticeItem) {
  await store.markRead(item.id)
  if (item.actionPath) {
    show.value = false
    await router.push(item.actionPath)
  }
}

function goMessageCenter() {
  show.value = false
  void router.push('/message')
}
</script>

<template>
  <NPopover
    v-model:show="show"
    trigger="click"
    placement="bottom-end"
    :width="380"
    :show-arrow="false"
    style="padding: 0; border-radius: 12px"
  >
    <template #trigger>
      <button
        type="button"
        class="relative inline-flex h-8 w-8 items-center justify-center rounded-lg text-fg-muted transition-colors hover:bg-hover hover:text-fg"
        title="消息通知"
      >
        <AppIcon name="Bell" :size="18" />
        <span
          v-if="store.unreadCount > 0"
          class="tabular-nums absolute -top-0.5 -right-0.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-rose-500 px-1 text-[10px] font-semibold text-white"
        >
          {{ store.unreadCount > 99 ? '99+' : store.unreadCount }}
        </span>
      </button>
    </template>

    <div class="bg-surface text-fg rounded-xl overflow-hidden">
      <div class="flex items-center justify-between px-4 py-3 border-b border-divider">
        <span class="text-sm font-semibold">消息通知</span>
        <button
          type="button"
          class="text-xs text-primary hover:underline"
          @click="store.markAllRead()"
        >
          全部已读
        </button>
      </div>

      <div class="flex items-center justify-between px-4 pt-2 border-b border-divider text-xs">
        <div class="flex items-center gap-3">
          <button
            v-for="tab in categoryTabs"
            :key="tab.key"
            type="button"
            class="pb-2 border-b-2 transition-colors tabular-nums"
            :class="
              activeTab === tab.key
                ? 'border-primary text-primary font-medium'
                : 'border-transparent text-fg-muted hover:text-fg'
            "
            @click="activeTab = tab.key"
          >
            {{ tab.label }}({{ tab.count }})
          </button>
        </div>
        <div class="flex items-center gap-1.5 pb-2 text-fg-muted">
          <span>仅未读</span>
          <NSwitch v-model:value="unreadOnly" size="small" />
        </div>
      </div>

      <NScrollbar style="max-height: 320px">
        <div v-if="filteredList.length === 0" class="py-10">
          <NEmpty description="暂无消息" />
        </div>
        <div v-else class="divide-y divide-divider">
          <div
            v-for="item in filteredList"
            :key="item.id"
            class="flex items-start gap-3 px-4 py-3 cursor-pointer transition-colors hover:bg-hover"
            @click="handleItemClick(item)"
          >
            <div class="relative mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full" :class="iconByCategory[item.category].colorClass">
              <AppIcon :name="iconByCategory[item.category].name" :size="15" />
              <span
                v-if="!item.read"
                class="absolute -left-2 top-3 h-1.5 w-1.5 rounded-full bg-primary"
              />
            </div>
            <div class="min-w-0 flex-1">
              <div class="flex items-center justify-between gap-2">
                <span class="truncate text-xs font-medium" :class="item.read ? 'text-fg-muted' : 'text-fg'">
                  {{ item.title }}
                </span>
                <span class="tabular-nums shrink-0 text-[11px] text-fg-muted">{{ item.createTime }}</span>
              </div>
              <p class="mt-0.5 line-clamp-1 text-xs text-fg-muted">{{ item.summary }}</p>
            </div>
          </div>
        </div>
      </NScrollbar>

      <div class="flex items-center justify-between px-4 py-2.5 border-t border-divider bg-surface-subtle text-xs">
        <button type="button" class="text-fg-muted hover:text-fg" @click="store.clearRead()">
          清空已读
        </button>
        <button type="button" class="inline-flex items-center gap-1 text-primary font-medium hover:underline" @click="goMessageCenter">
          <span>查看全部消息</span>
          <AppIcon name="ArrowRight" :size="13" />
        </button>
      </div>
    </div>
  </NPopover>
</template>
