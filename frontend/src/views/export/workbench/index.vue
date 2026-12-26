<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NAlert,
  NButton,
  NDataTable,
  NInput,
  NSelect,
  NSpace,
  NTag,
} from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { AppIcon, DetailDrawer, PageContainer } from '@/core/components'
import { discrete } from '@/core/theme/discrete'
import SqlCodeEditor from '@/components/sql-editor/SqlCodeEditor.vue'
import type { SqlCompletionSchema } from '@/components/sql-editor/SqlEditorInner.vue'
import { datasourceApi, type ColumnMetaItem, type DatasourceItem, type TableMetaItem } from '@/api/datasource'
import {
  sqlWorkbenchApi,
  type SqlDraftItem,
  type SqlExecLogItem,
  type SqlExecuteResult,
} from '@/api/sql-workbench'
import { dataRequestApi, type DataRequestItem } from '@/api/data-request'
import PipelineWizardDrawer from './components/PipelineWizardDrawer.vue'

defineOptions({ name: 'SqlWorkbench' })

const route = useRoute()
const router = useRouter()

const taskId = computed(() => (route.query.taskId ? Number(route.query.taskId) : null))
const requestId = computed(() => (route.query.requestId ? Number(route.query.requestId) : null))
const isTaskMode = computed(() => Boolean(taskId.value))
const boundRequest = ref<DataRequestItem | null>(null)

const datasources = ref<DatasourceItem[]>([])
const currentDsId = ref<number | null>(null)
const currentDs = computed(() => datasources.value.find((d) => d.id === currentDsId.value) || null)

// 左侧分层懒加载元数据树
const metaMode = ref<'pinned' | 'recent' | 'search'>('pinned')
const metaKeyword = ref('')
const metaTables = ref<TableMetaItem[]>([])
const metaLoading = ref(false)
const expandedTables = ref<Record<string, boolean>>({})
const columnsCache = ref<Record<string, ColumnMetaItem[]>>({})

// 多 Tab 草稿
const tabs = ref<Array<{ key: string; draftId?: number; title: string; sql: string }>>([
  { key: 'tab_1', title: '查询 1.sql', sql: 'SELECT 1 AS demo' },
])
const activeTabKey = ref('tab_1')
const activeTab = computed(() => tabs.value.find((t) => t.key === activeTabKey.value) || tabs.value[0])
const editorRef = ref<{ formatSql: () => void; insertText: (s: string) => void } | null>(null)

// 执行状态与结果
const running = ref(false)
const activeQueryId = ref<string | null>(null)
const execResult = ref<SqlExecuteResult | null>(null)
const execError = ref<string | null>(null)
const execProgressMsg = ref('')
let pollRunSeq = 0

onBeforeUnmount(() => {
  pollRunSeq++
})

// 执行历史与二次加工向导
const historyShow = ref(false)
const historyLogs = ref<SqlExecLogItem[]>([])
const pipelineShow = ref(false)
const locking = ref(false)

const completionSchema = computed<SqlCompletionSchema>(() => ({
  tables: metaTables.value.map((t) => ({
    label: t.schemaName ? `${t.schemaName}.${t.tableName}` : t.tableName,
    detail: t.tableComment || t.tableType,
  })),
  columnsByTable: Object.fromEntries(
    Object.entries(columnsCache.value).map(([k, cols]) => [
      k,
      cols.map((c) => ({
        label: c.columnName,
        detail: c.dataType,
        refTarget: c.refTargetTable || undefined,
      })),
    ]),
  ),
}))

const resultColumns = computed<DataTableColumns<Record<string, unknown>>>(() =>
  (execResult.value?.columns || []).map((c) => ({
    title: c.label || c.name,
    key: c.label || c.name,
    width: 160,
    ellipsis: { tooltip: true },
  })),
)

onMounted(async () => {
  try {
    datasources.value = await datasourceApi.available('workbench')
    const qDsId = route.query.datasourceId ? Number(route.query.datasourceId) : null
    currentDsId.value =
      qDsId && datasources.value.some((d) => d.id === qDsId)
        ? qDsId
        : datasources.value[0]?.id || null
  } catch {
    datasources.value = []
  }

  if (requestId.value) {
    try {
      boundRequest.value = await dataRequestApi.detail(requestId.value)
    } catch {
      boundRequest.value = null
    }
  }

  await loadDrafts()
  if (currentDsId.value) {
    await loadMetaTables()
  }
})

watch(currentDsId, (val) => {
  expandedTables.value = {}
  columnsCache.value = {}
  if (val) void loadMetaTables()
})

async function loadDrafts() {
  try {
    const list: SqlDraftItem[] = await sqlWorkbenchApi.listDrafts(taskId.value)
    if (list && list.length > 0) {
      tabs.value = list.map((d) => ({
        key: `draft_${d.id}`,
        draftId: d.id,
        title: d.title,
        sql: d.sqlText || '',
      }))
      activeTabKey.value = tabs.value[0].key
    }
  } catch {
    // keep default tab
  }
}

async function loadMetaTables() {
  if (!currentDsId.value) return
  metaLoading.value = true
  try {
    metaTables.value = await datasourceApi.listTables(currentDsId.value, {
      mode: metaMode.value,
      keyword: metaKeyword.value.trim() || undefined,
      limit: 50,
    })
  } finally {
    metaLoading.value = false
  }
}

function tableFullName(t: TableMetaItem) {
  return t.schemaName ? `${t.schemaName}.${t.tableName}` : t.tableName
}

async function toggleExpandTable(t: TableMetaItem) {
  const full = tableFullName(t)
  if (expandedTables.value[full]) {
    expandedTables.value[full] = false
    return
  }
  expandedTables.value[full] = true
  if (!columnsCache.value[full] && currentDsId.value) {
    try {
      const res = await datasourceApi.fetchColumns(currentDsId.value, full)
      columnsCache.value[full] = res[0]?.columns || []
    } catch {
      columnsCache.value[full] = []
    }
  }
}

async function togglePin(t: TableMetaItem) {
  if (!currentDsId.value) return
  if (t.pinned && t.pinId) {
    await datasourceApi.unpinTable(currentDsId.value, t.pinId)
    discrete.message.success('已取消星标')
  } else {
    await datasourceApi.pinTable(currentDsId.value, {
      schemaName: t.schemaName || '',
      tableName: t.tableName,
      scope: 'PERSONAL',
    })
    discrete.message.success('已加入常用星标表')
  }
  void loadMetaTables()
}

function addTab() {
  const idx = tabs.value.length + 1
  const key = `tab_${Date.now().toString(36)}`
  tabs.value.push({ key, title: `查询 ${idx}.sql`, sql: '' })
  activeTabKey.value = key
}

async function closeTab(key: string) {
  if (tabs.value.length <= 1) return
  const target = tabs.value.find((t) => t.key === key)
  if (target?.draftId) {
    try {
      await sqlWorkbenchApi.deleteDraft(target.draftId)
    } catch {
      // ignore
    }
  }
  tabs.value = tabs.value.filter((t) => t.key !== key)
  if (activeTabKey.value === key) {
    activeTabKey.value = tabs.value[0].key
  }
}

async function handleSaveDraft() {
  const tab = activeTab.value
  if (!tab) return
  const saved = await sqlWorkbenchApi.saveDraft({
    id: tab.draftId,
    taskId: taskId.value,
    title: tab.title,
    datasourceId: currentDsId.value,
    sqlText: tab.sql,
    mode: isTaskMode.value ? 'TASK_PREVIEW' : 'EXPLORE',
  })
  tab.draftId = saved.id
  discrete.message.success('草稿已保存')
}

async function handleExecute() {
  if (running.value) {
    discrete.message.warning('已有查询正在后台执行，界面可正常操作；如需换查新 SQL 请先点击「停止」')
    return
  }
  const dsId = currentDsId.value
  if (!dsId) {
    discrete.message.warning('请先选择目标数据源')
    return
  }
  const sqlText = activeTab.value?.sql?.trim() || ''
  if (!sqlText) {
    discrete.message.warning('请输入只读 SELECT / WITH 查询语句')
    return
  }
  const seq = ++pollRunSeq
  running.value = true
  execError.value = null
  execProgressMsg.value = '正在提交后台查询任务...'
  const qid = `Q-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`
  activeQueryId.value = qid
  try {
    await sqlWorkbenchApi.executeAsync({
      queryId: qid,
      datasourceId: dsId,
      sqlText,
      execMode: isTaskMode.value ? 'TASK_PREVIEW' : 'EXPLORE',
      taskId: taskId.value,
      maxRows: 1000,
    })

    let pollErrors = 0
    while (seq === pollRunSeq) {
      await new Promise((resolve) => setTimeout(resolve, 800))
      if (seq !== pollRunSeq) return
      try {
        const res = await sqlWorkbenchApi.getAsyncResult(qid)
        pollErrors = 0
        if (res.status === 'QUEUED' || res.status === 'RUNNING') {
          const sec = res.durationMs ? `（已耗时 ${(res.durationMs / 1000).toFixed(1)}s）` : ''
          execProgressMsg.value = `${res.message || '查询正在后台执行中'}${sec}`
          continue
        }
        if (res.status === 'SUCCESS') {
          execResult.value = res
          execError.value = null
        } else if (res.status === 'CANCELED') {
          execError.value = null
          discrete.message.info(res.message || '查询已取消')
        } else {
          execResult.value = null
          execError.value = res.message || 'SQL 执行失败'
        }
        return
      } catch (err) {
        pollErrors++
        if (pollErrors >= 5) throw err
      }
    }
  } catch (err: unknown) {
    if (seq === pollRunSeq) {
      execError.value = err instanceof Error ? err.message : 'SQL 提交失败，请稍后重试'
    }
  } finally {
    if (seq === pollRunSeq) {
      running.value = false
      activeQueryId.value = null
      execProgressMsg.value = ''
    }
  }
}

async function handleCancel() {
  if (!activeQueryId.value) return
  await sqlWorkbenchApi.cancel(activeQueryId.value)
  discrete.message.info('已发送停止指令，后台正在终止 SQL 执行')
}

async function openHistory() {
  const page = await sqlWorkbenchApi.history({
    current: 1,
    size: 30,
    taskId: taskId.value || undefined,
  })
  historyLogs.value = page.records || []
  historyShow.value = true
}

async function handleLockAndOpenPipeline() {
  if (!isTaskMode.value || !taskId.value) {
    discrete.message.warning('自由探查模式禁止触发导出，请从「导出任务池」进入')
    return
  }
  if (!currentDsId.value || !activeTab.value?.sql?.trim()) {
    discrete.message.warning('请先编写并预览通过 SQL 查询')
    return
  }
  locking.value = true
  try {
    await sqlWorkbenchApi.lockForPipeline({
      taskId: taskId.value,
      datasourceId: currentDsId.value,
      sqlText: activeTab.value.sql,
      execLogId: execResult.value?.execLogId,
      execMode: 'TASK_PREVIEW',
    })
    discrete.message.success('已锁定只读 SQL 快照，进入 DuckDB 二次加工向导')
    pipelineShow.value = true
  } finally {
    locking.value = false
  }
}
</script>

<template>
  <PageContainer :full-height="true">
    <div class="flex h-full flex-col gap-3">
      <!-- 顶部上下文模式条 -->
      <div class="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-border bg-surface px-4 py-2.5">
        <div class="flex items-center gap-2.5 text-xs">
          <NTag :type="isTaskMode ? 'success' : 'info'" size="small" :bordered="false">
            {{ isTaskMode ? '工单导出模式 (TASK_PREVIEW)' : '自由只读探查模式 (EXPLORE)' }}
          </NTag>
          <span v-if="boundRequest" class="font-medium text-fg">
            {{ boundRequest.requestNo }} · {{ boundRequest.title }}
          </span>
          <span v-else class="text-fg-muted">
            只读安全网关全程保护（仅放行单条 SELECT/WITH，自动适配 Caché 2016.2 箭头语法 -> 与 %ID）
          </span>
        </div>
        <NSpace size="small" align="center">
          <NSelect
            v-model:value="currentDsId"
            size="small"
            class="w-60"
            placeholder="选择授权数据源"
            :options="datasources.map((d) => ({ label: `${d.name} (${d.dbType})`, value: d.id }))"
          />
          <NButton
            v-if="isTaskMode"
            size="small"
            type="primary"
            :loading="locking"
            @click="handleLockAndOpenPipeline"
          >
            锁定 SQL 并二次加工 →
          </NButton>
        </NSpace>
      </div>

      <!-- 主工作区：左分层懒加载元数据树 + 右编辑器与结果集 -->
      <div class="grid flex-1 grid-cols-12 gap-3 min-h-0">
        <!-- 左侧：★ 常用 / 最近 / 搜索 懒加载元数据树 -->
        <aside class="col-span-3 flex flex-col rounded-xl border border-border bg-surface overflow-hidden">
          <div class="border-b border-divider p-2.5 space-y-2">
            <div class="grid grid-cols-3 gap-1 rounded-lg bg-surface-subtle p-0.5 text-[11px]">
              <button
                v-for="m in [
                  { k: 'pinned', label: '★ 常用' },
                  { k: 'recent', label: '最近' },
                  { k: 'search', label: '搜索' },
                ]"
                :key="m.k"
                type="button"
                class="rounded-md py-1 font-medium transition-colors cursor-pointer"
                :class="metaMode === m.k ? 'bg-surface text-primary shadow-xs' : 'text-fg-muted hover:text-fg'"
                @click="
                  metaMode = m.k as 'pinned' | 'recent' | 'search';
                  loadMetaTables()
                "
              >
                {{ m.label }}
              </button>
            </div>
            <NInput
              v-model:value="metaKeyword"
              size="tiny"
              clearable
              placeholder="搜表名（Top 50 懒加载）"
              @keyup.enter="
                metaMode = 'search';
                loadMetaTables()
              "
            />
          </div>

          <div class="flex-1 overflow-auto p-2 space-y-1 text-xs">
            <div v-if="metaLoading" class="py-6 text-center text-fg-muted">加载元数据中...</div>
            <div v-else-if="metaTables.length === 0" class="py-6 text-center text-fg-muted">
              暂无匹配表，试试切换「搜索」输入关键字
            </div>
            <div v-for="t in metaTables" :key="tableFullName(t)" class="space-y-0.5">
              <div class="group flex items-center justify-between gap-1 rounded-md px-2 py-1.5 hover:bg-hover cursor-pointer">
                <div class="flex items-center gap-1.5 min-w-0 flex-1" @click="toggleExpandTable(t)">
                  <AppIcon :name="expandedTables[tableFullName(t)] ? 'ChevronDown' : 'ChevronRight'" :size="13" class="shrink-0 text-fg-muted" />
                  <AppIcon name="Table2" :size="13" class="shrink-0 text-primary" />
                  <span class="truncate font-mono text-fg" :title="t.tableComment || tableFullName(t)">
                    {{ tableFullName(t) }}
                  </span>
                </div>
                <div class="flex items-center gap-1 shrink-0 opacity-70 group-hover:opacity-100">
                  <button
                    type="button"
                    class="text-fg-muted hover:text-primary cursor-pointer"
                    title="插入表名"
                    @click.stop="editorRef?.insertText(tableFullName(t))"
                  >
                    +
                  </button>
                  <button
                    type="button"
                    class="cursor-pointer"
                    :class="t.pinned ? 'text-amber-500' : 'text-fg-muted hover:text-amber-500'"
                    title="星标常用表"
                    @click.stop="togglePin(t)"
                  >
                    ★
                  </button>
                </div>
              </div>

              <!-- 懒加载列清单（含 Caché 箭头引用提示） -->
              <div v-if="expandedTables[tableFullName(t)]" class="pl-6 space-y-0.5">
                <div
                  v-for="col in columnsCache[tableFullName(t)] || []"
                  :key="col.columnName"
                  class="flex items-center justify-between gap-1 rounded px-1.5 py-0.5 text-[11px] hover:bg-hover cursor-pointer"
                  @click="editorRef?.insertText(col.columnName)"
                >
                  <span class="truncate font-mono text-fg">
                    {{ col.columnName }}
                    <span v-if="col.refTargetTable" class="text-emerald-600 dark:text-emerald-400">→ {{ col.refTargetTable }}</span>
                  </span>
                  <span class="shrink-0 text-[10px] text-fg-muted">{{ col.dataType }}</span>
                </div>
              </div>
            </div>
          </div>
        </aside>

        <!-- 右侧：多 Tab CodeMirror 6 编辑器 + 结果表格 -->
        <section class="col-span-9 flex flex-col gap-3 min-h-0">
          <div class="flex flex-col rounded-xl border border-border bg-surface overflow-hidden">
            <!-- 多 Tab 栏 + 工具栏 -->
            <div class="flex flex-wrap items-center justify-between gap-2 border-b border-divider bg-surface-subtle/50 px-3 py-1.5">
              <div class="flex items-center gap-1 overflow-x-auto">
                <div
                  v-for="t in tabs"
                  :key="t.key"
                  class="flex items-center gap-1.5 rounded-md px-2.5 py-1 text-xs cursor-pointer"
                  :class="activeTabKey === t.key ? 'bg-surface font-medium text-primary shadow-xs' : 'text-fg-muted hover:text-fg'"
                  @click="activeTabKey = t.key"
                >
                  <span>{{ t.title }}</span>
                  <button
                    v-if="tabs.length > 1"
                    type="button"
                    class="text-fg-muted hover:text-rose-500 cursor-pointer"
                    @click.stop="closeTab(t.key)"
                  >
                    ×
                  </button>
                </div>
                <button
                  type="button"
                  class="rounded-md px-2 py-1 text-xs text-fg-muted hover:bg-hover hover:text-primary cursor-pointer"
                  title="新建查询标签"
                  @click="addTab"
                >
                  +
                </button>
              </div>

              <NSpace size="small">
                <NButton size="tiny" type="primary" :loading="running" @click="handleExecute">
                  执行预览 (Ctrl+Enter)
                </NButton>
                <NButton v-if="running" size="tiny" type="error" secondary @click="handleCancel">
                  停止
                </NButton>
                <NButton size="tiny" secondary @click="editorRef?.formatSql()">格式化 SQL</NButton>
                <NButton size="tiny" secondary @click="handleSaveDraft">保存草稿</NButton>
                <NButton size="tiny" secondary @click="openHistory">执行历史</NButton>
              </NSpace>
            </div>

            <!-- 独立懒加载 CodeMirror 6 SQL 编辑器 -->
            <div class="p-2">
              <SqlCodeEditor
                v-if="activeTab"
                ref="editorRef"
                v-model:value="activeTab.sql"
                :dialect="currentDs?.dbType || 'MYSQL'"
                :schema="completionSchema"
                height="240px"
                @execute="handleExecute"
              />
            </div>
          </div>

          <!-- 报错/只读拦截提示 -->
          <NAlert v-if="execError" type="error" closable @close="execError = null">
            {{ execError }}
          </NAlert>

          <!-- 结果集预览表（上限 1,000 行） -->
          <div class="flex-1 flex flex-col rounded-xl border border-border bg-surface p-3 min-h-0">
            <div class="mb-2 flex items-center justify-between text-xs text-fg-muted tabular-nums">
              <span class="font-medium text-fg">
                查询结果预览
                <span v-if="running" class="ml-2 font-normal text-primary">{{ execProgressMsg }}</span>
              </span>
              <span v-if="execResult && !running">
                返回 {{ execResult.rowCount }} 行
                <NTag v-if="execResult.truncated" size="tiny" type="warning" :bordered="false" class="ml-1">
                  已截断至预览上限 {{ execResult.maxRows }} 行
                </NTag>
                · 耗时 {{ execResult.durationMs }} ms
              </span>
            </div>
            <NDataTable
              size="small"
              :loading="running"
              :columns="resultColumns"
              :data="execResult?.rows || []"
              :max-height="260"
              virtual-scroll
              :scroll-x="Math.max(700, (execResult?.columns.length || 1) * 160)"
            />
          </div>
        </section>
      </div>
    </div>

    <!-- 执行历史抽屉 -->
    <DetailDrawer v-model:show="historyShow" title="SQL 执行与只读拦截历史" :width="640">
      <div class="space-y-2.5 text-xs">
        <div v-for="log in historyLogs" :key="log.id" class="rounded-lg border border-border bg-surface-subtle/40 p-3 space-y-1.5">
          <div class="flex items-center justify-between">
            <NSpace size="small">
              <NTag
                size="tiny"
                :type="log.status === 'SUCCESS' ? 'success' : log.status === 'BLOCKED' ? 'error' : 'warning'"
                :bordered="false"
              >
                {{ log.status }}
              </NTag>
              <span class="text-fg-muted">{{ log.datasourceName }} · {{ log.rowCount }} 行 · {{ log.durationMs }}ms</span>
            </NSpace>
            <span class="tabular-nums text-fg-muted">{{ log.createTime }}</span>
          </div>
          <pre class="overflow-x-auto rounded bg-surface p-2 font-mono text-[11px] text-fg">{{ log.sqlText }}</pre>
          <div v-if="log.errorMsg" class="text-rose-500">{{ log.errorMsg }}</div>
          <div class="text-right">
            <NButton
              size="tiny"
              quaternary
              type="primary"
              @click="
                if (activeTab) activeTab.sql = log.sqlText;
                historyShow = false
              "
            >
              填入编辑器
            </NButton>
          </div>
        </div>
      </div>
    </DetailDrawer>

    <!-- 嵌入式 DuckDB 二次加工向导抽屉 -->
    <PipelineWizardDrawer
      v-model:show="pipelineShow"
      :task-id="taskId"
      :request-title="boundRequest?.title"
      :sensitive-level="boundRequest?.sensitiveLevel"
      @delivered="router.push('/export/tasks')"
    />
  </PageContainer>
</template>
