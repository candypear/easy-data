<script setup lang="ts">
import { computed, h, reactive, ref } from 'vue'
import { NButton, NDrawer, NDrawerContent, NForm, NFormItem, NInput, NPopconfirm, NProgress, NSelect, NTabPane, NTabs } from 'naive-ui'
import { messageApi, type MessageManageItem, type PublishMessageForm } from '@/api/message'
import { hasPermission } from '@/core/auth'
import { DictTag } from '@/core/dict'
import { useNotificationStore } from '@/core/notification'
import { discrete } from '@/core/theme/discrete'
import { FormDrawer, PageContainer, ProTable, type ProTableColumn, type SearchSchema } from '@/core/components'

defineOptions({ name: 'MessageCenter' })

const notificationStore = useNotificationStore()
const isAdmin = computed(() => hasPermission('system:message:publish'))
const activeTab = ref<'manage' | 'mine'>(isAdmin.value ? 'manage' : 'mine')
const tableRef = ref<InstanceType<typeof ProTable> | null>(null)

const publishVisible = ref(false)
const publishing = ref(false)
const unreadDrawerVisible = ref(false)
const currentMessage = ref<MessageManageItem | null>(null)

const publishForm = reactive<PublishMessageForm>({
  title: '',
  content: '',
  category: 'notice',
  targetType: 'all',
  targetLabel: '全体成员',
})

const searchSchemas: SearchSchema[] = [
  { key: 'keyword', label: '消息标题', type: 'input', placeholder: '请输入消息标题' },
  { key: 'category', label: '消息类型', type: 'dict', dictCode: 'sys_notice_type' },
  {
    key: 'status',
    label: '发送状态',
    type: 'select',
    options: [
      { label: '已发送', value: 'sent' },
      { label: '已撤回', value: 'withdrawn' },
    ],
  },
]

const columns: ProTableColumn<MessageManageItem>[] = [
  { key: 'title', title: '消息标题', minWidth: 230 },
  {
    key: 'category',
    title: '类型',
    width: 110,
    render: (row) => h(DictTag, { code: 'sys_notice_type', value: row.category }),
  },
  {
    key: 'targetLabel',
    title: '接收范围',
    width: 120,
    render: (row) =>
      h(
        'span',
        { class: 'rounded-md border border-border bg-surface-subtle px-2 py-0.5 text-xs text-fg-muted' },
        row.targetLabel,
      ),
  },
  {
    key: 'readProgress',
    title: '阅读进度',
    width: 170,
    render: (row) => {
      const percent = row.totalCount > 0 ? Math.round((row.readCount / row.totalCount) * 100) : 0
      return h('div', { class: 'space-y-1 cursor-pointer', onClick: () => openUnreadDrawer(row) }, [
        h('div', { class: 'text-xs tabular-nums text-fg' }, `${row.readCount} / ${row.totalCount} (${percent}%)`),
        h(NProgress, { type: 'line', percentage: percent, showIndicator: false, height: 5 }),
      ])
    },
  },
  {
    key: 'createTime',
    title: '发送时间',
    width: 150,
    render: (row) => h('span', { class: 'tabular-nums text-fg-muted' }, row.createTime),
  },
  {
    key: 'status',
    title: '状态',
    width: 100,
    render: (row) =>
      h(
        'span',
        {
          class: [
            'inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium',
            row.status === 'sent'
              ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400'
              : 'bg-surface-subtle text-fg-muted border border-border',
          ],
        },
        [
          h('span', { class: ['h-1.5 w-1.5 rounded-full', row.status === 'sent' ? 'bg-emerald-500' : 'bg-fg-muted'] }),
          row.status === 'sent' ? '已发送' : '已撤回',
        ],
      ),
  },
  {
    key: 'actions',
    title: '操作',
    width: 180,
    fixed: 'right',
    render: (row) =>
      h('div', { class: 'flex items-center gap-3 text-xs' }, [
        h(
          'button',
          { type: 'button', class: 'text-primary hover:underline', onClick: () => openUnreadDrawer(row) },
          '详情',
        ),
        row.status === 'sent'
          ? h(
              'button',
              { type: 'button', class: 'text-primary hover:underline', onClick: () => handleWithdraw(row) },
              '撤回',
            )
          : h(
              'button',
              { type: 'button', class: 'text-primary hover:underline', onClick: () => handleRepublish(row) },
              '重新发布',
            ),
        h(
          NPopconfirm,
          { onPositiveClick: () => handleDelete(row.id) },
          {
            trigger: () => h('button', { type: 'button', class: 'text-rose-500 hover:underline' }, '删除'),
            default: () => '确认永久删除该消息记录？',
          },
        ),
      ]),
  },
]

function openUnreadDrawer(row: MessageManageItem) {
  currentMessage.value = row
  unreadDrawerVisible.value = true
}

function handleWithdraw(row: MessageManageItem) {
  discrete.dialog.warning({
    title: '撤回全员消息确认',
    content: `确定要撤回《${row.title}》吗？撤回后接收人将不再看到该消息，且支持后续重新发布。`,
    positiveText: '确认撤回',
    negativeText: '取消',
    onPositiveClick: async () => {
      await messageApi.withdraw(row.id)
      discrete.message.success('消息已撤回')
      tableRef.value?.reload()
    },
  })
}

async function handleRepublish(row: MessageManageItem) {
  await messageApi.republish(row.id)
  discrete.message.success('消息已重新发布')
  tableRef.value?.reload()
}

async function handleDelete(id: string) {
  await messageApi.remove(id)
  discrete.message.success('删除成功')
  tableRef.value?.reload()
}

async function handlePublishSubmit() {
  if (!publishForm.title.trim()) {
    discrete.message.warning('请输入消息标题')
    return
  }
  publishing.value = true
  try {
    await messageApi.publish({ ...publishForm })
    discrete.message.success('消息发布成功')
    publishVisible.value = false
    publishForm.title = ''
    publishForm.content = ''
    tableRef.value?.resetAndReload()
    void notificationStore.fetchMyMessages(true)
  } finally {
    publishing.value = false
  }
}
</script>

<template>
  <PageContainer>
    <div class="rounded-xl border border-border bg-surface p-5 flex-1 flex flex-col gap-4">
      <NTabs
        v-model:value="activeTab"
        type="line"
        class="flex-1 flex flex-col"
        pane-wrapper-class="flex-1 flex flex-col"
        pane-class="flex-1 flex flex-col"
      >
        <NTabPane v-if="isAdmin" name="manage" tab="全部消息管理">
          <div class="pt-2 flex-1 flex flex-col">
            <ProTable
              ref="tableRef"
              row-key="id"
              :columns="columns"
              :search-schemas="searchSchemas"
              :request="messageApi.list"
            >
              <template #toolbar-left>
                <NButton v-permission="['system:message:publish']" type="primary" @click="publishVisible = true">
                  + 发布消息 / 公告
                </NButton>
              </template>
            </ProTable>
          </div>
        </NTabPane>

        <NTabPane name="mine" :tab="`我的消息 (${notificationStore.unreadCount})`">
          <div class="pt-2 space-y-3">
            <div class="flex items-center justify-between">
              <span class="text-xs text-fg-muted tabular-nums">共 {{ notificationStore.items.length }} 条消息</span>
              <div class="flex items-center gap-2">
                <NButton size="small" @click="notificationStore.markAllRead()">全部标为已读</NButton>
                <NButton size="small" @click="notificationStore.clearRead()">清空已读</NButton>
              </div>
            </div>

            <div class="divide-y divide-divider rounded-xl border border-border">
              <div
                v-for="item in notificationStore.items"
                :key="item.id"
                class="flex items-center justify-between gap-4 px-4 py-3.5 hover:bg-hover cursor-pointer"
                @click="notificationStore.markRead(item.id)"
              >
                <div class="flex items-start gap-3 min-w-0">
                  <span
                    class="mt-1.5 h-2 w-2 shrink-0 rounded-full"
                    :class="item.read ? 'bg-border' : 'bg-primary'"
                  />
                  <div class="min-w-0">
                    <div class="flex items-center gap-2">
                      <span class="text-sm font-medium" :class="item.read ? 'text-fg-muted' : 'text-fg'">
                        {{ item.title }}
                      </span>
                      <DictTag code="sys_notice_type" :value="item.category" />
                    </div>
                    <p class="mt-1 text-xs text-fg-muted">{{ item.summary }}</p>
                  </div>
                </div>
                <span class="shrink-0 text-xs text-fg-muted tabular-nums">{{ item.createTime }}</span>
              </div>
            </div>
          </div>
        </NTabPane>
      </NTabs>
    </div>

    <!-- 定向发布消息抽屉 -->
    <FormDrawer
      v-model:show="publishVisible"
      title="发布消息 / 公告"
      :width="600"
      :loading="publishing"
      submit-text="立即发送"
      @submit="handlePublishSubmit"
    >
      <NForm :model="publishForm" label-placement="top">
        <NFormItem label="消息标题" required>
          <NInput v-model:value="publishForm.title" placeholder="请输入醒目的消息标题" />
        </NFormItem>
        <NFormItem label="消息类型">
          <NSelect
            v-model:value="publishForm.category"
            :options="[
              { label: '业务通知', value: 'notice' },
              { label: '待办提醒', value: 'todo' },
              { label: '系统公告', value: 'announcement' },
            ]"
          />
        </NFormItem>
        <NFormItem label="定向发送范围">
          <NSelect
            v-model:value="publishForm.targetType"
            :options="[
              { label: '全体成员', value: 'all' },
              { label: '指定科室 (临床医疗中心)', value: 'dept' },
              { label: '指定角色 (运营管理员)', value: 'role' },
              { label: '指定人员', value: 'user' },
            ]"
            @update:value="
              (val) => {
                publishForm.targetLabel =
                  val === 'all' ? '全体成员' : val === 'dept' ? '临床医疗中心' : val === 'role' ? '运营管理员' : '指定人员'
              }
            "
          />
        </NFormItem>
        <NFormItem label="正文内容" required>
          <NInput
            v-model:value="publishForm.content"
            type="textarea"
            :rows="5"
            placeholder="请输入消息详情内容..."
          />
        </NFormItem>
      </NForm>
    </FormDrawer>

    <!-- 阅读进度与未读名单详情抽屉 -->
    <NDrawer v-model:show="unreadDrawerVisible" :width="520" placement="right">
      <NDrawerContent :title="currentMessage?.title || '消息阅读详情'" closable>
        <div v-if="currentMessage" class="space-y-5 text-sm">
          <div class="rounded-xl border border-border bg-surface-subtle p-4 space-y-2">
            <div class="text-xs text-fg-muted">消息正文</div>
            <p class="leading-6 text-fg">{{ currentMessage.content }}</p>
            <div class="pt-1 text-xs text-fg-muted tabular-nums">
              发送人：{{ currentMessage.senderName }} · 范围：{{ currentMessage.targetLabel }} · {{ currentMessage.createTime }}
            </div>
          </div>

          <div class="space-y-2">
            <div class="flex items-center justify-between text-xs">
              <span class="font-semibold text-fg">阅读进度统计</span>
              <span class="tabular-nums text-fg-muted">
                已读 {{ currentMessage.readCount }} / {{ currentMessage.totalCount }}
              </span>
            </div>
            <NProgress
              type="line"
              :percentage="currentMessage.totalCount > 0 ? Math.round((currentMessage.readCount / currentMessage.totalCount) * 100) : 0"
            />
          </div>

          <div class="space-y-2">
            <div class="text-xs font-semibold text-fg">未读人员名单</div>
            <div v-if="currentMessage.unreadUsers.length === 0" class="rounded-lg border border-border p-4 text-center text-xs text-fg-muted">
              全部接收人已阅读该消息
            </div>
            <div v-else class="divide-y divide-divider rounded-xl border border-border">
              <div
                v-for="u in currentMessage.unreadUsers"
                :key="u.id"
                class="flex items-center justify-between px-3.5 py-2.5 text-xs"
              >
                <span class="font-medium text-fg">{{ u.name }}</span>
                <span class="text-fg-muted">{{ u.deptName }}</span>
              </div>
            </div>
          </div>
        </div>
      </NDrawerContent>
    </NDrawer>
  </PageContainer>
</template>
