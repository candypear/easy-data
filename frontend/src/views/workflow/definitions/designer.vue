<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NAlert,
  NButton,
  NForm,
  NFormItem,
  NInput,
  NInputNumber,
  NModal,
  NSelect,
  NSpace,
  NSwitch,
} from 'naive-ui'
import { AppIcon, IconPicker } from '@/core/components'
import { discrete } from '@/core/theme/discrete'
import { workflowApi, type FlowNode, type WfPreviewNode } from '@/api/workflow'
import NodeWrap from './components/NodeWrap.vue'
import NodeConfigDrawer from './components/NodeConfigDrawer.vue'
import FlowTimeline from './components/FlowTimeline.vue'

defineOptions({ name: 'WorkflowDesigner' })

const route = useRoute()
const router = useRouter()

const defId = ref<number | null>(route.params.id ? Number(route.params.id) : null)
const step = ref<1 | 2 | 3 | 4>(3)
const zoom = ref(100)
const saving = ref(false)
const publishing = ref(false)

const baseForm = ref({
  code: '',
  name: '未命名提数审批流',
  groupName: '数据中心提数',
  icon: 'Database',
  description: '',
})

const extraFormFields = ref<Array<{ key: string; label: string; type: string; required: boolean }>>([
  { key: 'ethicsNo', label: '伦理批件号', type: 'input', required: false },
])

const advancedConfig = ref({
  allowWithdrawBeforeApprove: true,
  urgeCooldownMinutes: 30,
  autoArchiveAfterDownload: false,
})

const rootNode = ref<FlowNode>({
  nodeId: 'start_1',
  nodeType: 'START',
  nodeName: '发起人',
  config: { scopeType: 'ALL', scopeIds: [] },
  childNode: {
    nodeId: 'appr_1',
    nodeType: 'APPROVER',
    nodeName: '科室负责人审批',
    config: { assigneeType: 'DEPT_LEADER', multiMode: 'OR', emptyPolicy: 'BLOCK', returnMode: 'REPLAY_PATH' },
    childNode: {
      nodeId: 'export_1',
      nodeType: 'EXPORT',
      nodeName: '信息科数据导出',
      config: { dispatchMode: 'CLAIM_POOL', roleIds: [4], releaseTiming: 'ON_NODE_COMPLETE', allowReturn: true },
      childNode: null,
    },
  },
})

const selectedNode = ref<FlowNode | null>(null)
const drawerShow = ref(false)
const jsonModalShow = ref(false)
const previewModalShow = ref(false)
const previewLoading = ref(false)
const previewForm = ref({ sensitiveLevel: 'MASKED', purposeType: 'RESEARCH', exportFormat: 'XLSX' })
const previewNodes = ref<WfPreviewNode[]>([])
const validateErrors = ref<Array<{ nodeId: string; message: string }>>([])

function uid(prefix: string) {
  return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}`
}

onMounted(async () => {
  if (!defId.value) return
  try {
    const detail = await workflowApi.getDefinition(defId.value)
    baseForm.value = {
      code: detail.code,
      name: detail.name,
      groupName: detail.groupName || '数据中心提数',
      icon: detail.icon || 'Database',
      description: detail.description || '',
    }
    if (detail.flowJson) {
      rootNode.value = JSON.parse(detail.flowJson) as FlowNode
    }
    if (detail.formJson) {
      const parsed = JSON.parse(detail.formJson)
      if (Array.isArray(parsed)) extraFormFields.value = parsed
    }
    if (detail.advancedConfigJson) {
      advancedConfig.value = { ...advancedConfig.value, ...JSON.parse(detail.advancedConfigJson) }
    }
  } catch {
    discrete.message.error('加载流程定义失败')
  }
})

function handleSelectNode(node: FlowNode) {
  selectedNode.value = node
  drawerShow.value = true
}

function handlePatchNode(patch: { nodeName?: string; config?: Record<string, unknown> }) {
  if (!selectedNode.value) return
  if (patch.nodeName !== undefined) selectedNode.value.nodeName = patch.nodeName
  if (patch.config !== undefined) selectedNode.value.config = patch.config
}

function handleAddChild(parentNode: FlowNode, type: 'APPROVER' | 'CC' | 'ROUTE' | 'EXPORT') {
  const existingChild = parentNode.childNode
  let newNode: FlowNode
  if (type === 'APPROVER') {
    newNode = {
      nodeId: uid('appr'),
      nodeType: 'APPROVER',
      nodeName: '审批人',
      config: { assigneeType: 'USERS', userIds: [], multiMode: 'OR', emptyPolicy: 'BLOCK', returnMode: 'REPLAY_PATH' },
      childNode: existingChild,
    }
  } else if (type === 'CC') {
    newNode = {
      nodeId: uid('cc'),
      nodeType: 'CC',
      nodeName: '抄送人',
      config: { ccType: 'USERS', userIds: [] },
      childNode: existingChild,
    }
  } else if (type === 'EXPORT') {
    newNode = {
      nodeId: uid('export'),
      nodeType: 'EXPORT',
      nodeName: '数据导出执行',
      config: { dispatchMode: 'CLAIM_POOL', roleIds: [4], releaseTiming: 'ON_NODE_COMPLETE', allowReturn: true },
      childNode: existingChild,
    }
  } else {
    newNode = {
      nodeId: uid('route'),
      nodeType: 'ROUTE',
      nodeName: '条件路由',
      config: {},
      conditionNodes: [
        {
          nodeId: uid('cond'),
          nodeType: 'CONDITION',
          nodeName: '条件1',
          priority: 1,
          isDefault: false,
          config: { logic: 'AND', rules: [{ field: 'sensitiveLevel', op: 'EQ', value: 'PLAIN' }] },
          childNode: null,
        },
        {
          nodeId: uid('cond_def'),
          nodeType: 'CONDITION',
          nodeName: '默认条件',
          priority: 2,
          isDefault: true,
          config: {},
          childNode: null,
        },
      ],
      childNode: existingChild,
    }
  }
  parentNode.childNode = newNode
}

function removeNodeRecursive(curr: FlowNode | null, targetId: string): FlowNode | null {
  if (!curr) return null
  if (curr.nodeId === targetId) return curr.childNode
  if (curr.conditionNodes) {
    for (const b of curr.conditionNodes) {
      b.childNode = removeNodeRecursive(b.childNode, targetId)
    }
  }
  curr.childNode = removeNodeRecursive(curr.childNode, targetId)
  return curr
}

function handleDeleteNode(nodeId: string) {
  rootNode.value.childNode = removeNodeRecursive(rootNode.value.childNode, nodeId)
  if (selectedNode.value?.nodeId === nodeId) {
    selectedNode.value = null
    drawerShow.value = false
  }
}

function handleAddBranch(routeNode: FlowNode) {
  if (!routeNode.conditionNodes) routeNode.conditionNodes = []
  const insertIdx = Math.max(0, routeNode.conditionNodes.length - 1)
  routeNode.conditionNodes.splice(insertIdx, 0, {
    nodeId: uid('cond'),
    nodeType: 'CONDITION',
    nodeName: `条件${insertIdx + 1}`,
    priority: insertIdx + 1,
    isDefault: false,
    config: { logic: 'AND', rules: [{ field: 'purposeType', op: 'EQ', value: 'RESEARCH' }] },
    childNode: null,
  })
  routeNode.conditionNodes.forEach((b, i) => (b.priority = i + 1))
}

function handleDeleteBranch(routeNode: FlowNode, branchIdx: number) {
  if (!routeNode.conditionNodes) return
  routeNode.conditionNodes.splice(branchIdx, 1)
  if (routeNode.conditionNodes.length < 2) {
    // 少于 2 条条件时自动收拢路由，保留路由主干后续节点
    handleDeleteNode(routeNode.nodeId)
    return
  }
  routeNode.conditionNodes.forEach((b, i) => (b.priority = i + 1))
}

function handleMoveBranch(routeNode: FlowNode, branchIdx: number, delta: -1 | 1) {
  const list = routeNode.conditionNodes
  if (!list) return
  const target = branchIdx + delta
  if (target < 0 || target >= list.length - 1) return
  const tmp = list[branchIdx]
  list[branchIdx] = list[target]
  list[target] = tmp
  list.forEach((b, i) => (b.priority = i + 1))
}

async function handleSaveDraft(): Promise<number | null> {
  saving.value = true
  try {
    const starterScope = rootNode.value.config || { scopeType: 'ALL' }
    if (!defId.value) {
      const code = baseForm.value.code.trim() || `wf_${Date.now().toString(36)}`
      const created = await workflowApi.createDefinition({
        code,
        name: baseForm.value.name.trim() || '未命名流程',
        groupName: baseForm.value.groupName,
        icon: baseForm.value.icon,
        description: baseForm.value.description,
        starterScope,
        baseConfig: baseForm.value,
        formJson: extraFormFields.value,
        flowJson: rootNode.value,
        advancedConfig: advancedConfig.value,
      })
      defId.value = created.id
      baseForm.value.code = created.code
      await router.replace(`/workflow/designer/${created.id}`)
    } else {
      await workflowApi.saveDraft(defId.value, {
        name: baseForm.value.name.trim(),
        groupName: baseForm.value.groupName,
        icon: baseForm.value.icon,
        description: baseForm.value.description,
        starterScope,
        baseConfig: baseForm.value,
        formJson: extraFormFields.value,
        flowJson: rootNode.value,
        advancedConfig: advancedConfig.value,
      })
    }
    discrete.message.success('草稿已保存')
    return defId.value
  } finally {
    saving.value = false
  }
}

async function handleValidateAndPublish() {
  const id = await handleSaveDraft()
  if (!id) return
  publishing.value = true
  try {
    const check = await workflowApi.validateDefinition(id)
    validateErrors.value = check.errors || []
    if (!check.valid) {
      step.value = 3
      discrete.message.error(`静态校验未通过（${check.errors.length} 项错误）`)
      return
    }
    const ver = await workflowApi.publishDefinition(id)
    discrete.message.success(`流程已成功发布（v${ver.versionNo}）`)
  } finally {
    publishing.value = false
  }
}

async function handleOpenPreview() {
  previewModalShow.value = true
  await runPathPreview()
}

async function runPathPreview() {
  previewLoading.value = true
  try {
    previewNodes.value = await workflowApi.previewNodes({
      flowJson: rootNode.value,
      formValues: previewForm.value,
    })
  } finally {
    previewLoading.value = false
  }
}

function addExtraField() {
  extraFormFields.value.push({
    key: `field_${extraFormFields.value.length + 1}`,
    label: '自定义扩展字段',
    type: 'input',
    required: false,
  })
}
</script>

<template>
  <div class="flex h-screen w-screen flex-col overflow-hidden bg-canvas text-fg">
    <!-- 钉钉 OA 1:1 四步顶栏 -->
    <header class="flex h-14 shrink-0 items-center justify-between border-b border-border bg-surface px-4">
      <div class="flex items-center gap-3 min-w-0">
        <button
          type="button"
          class="inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-xs font-medium text-fg-muted hover:bg-hover hover:text-fg cursor-pointer"
          @click="router.push('/workflow/definitions')"
        >
          <AppIcon name="ChevronLeft" :size="16" />
          <span>返回</span>
        </button>
        <div class="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-primary text-white">
          <AppIcon :name="baseForm.icon || 'Database'" :size="16" />
        </div>
        <span class="truncate text-sm font-semibold text-fg max-w-[200px]">{{ baseForm.name }}</span>
      </div>

      <!-- 居中 4 步页签 -->
      <nav class="flex items-center gap-1">
        <button
          v-for="tab in [
            { num: 1, label: '基础设置' },
            { num: 2, label: '表单设计' },
            { num: 3, label: '流程设计' },
            { num: 4, label: '高级设置' },
          ]"
          :key="tab.num"
          type="button"
          class="flex items-center gap-1.5 rounded-lg px-3.5 py-2 text-xs font-medium transition-colors cursor-pointer"
          :class="step === tab.num ? 'bg-primary-soft text-primary' : 'text-fg-muted hover:bg-hover hover:text-fg'"
          @click="step = tab.num as 1 | 2 | 3 | 4"
        >
          <span
            class="flex h-5 w-5 items-center justify-center rounded-full text-[11px] tabular-nums"
            :class="step === tab.num ? 'bg-primary text-white' : 'border border-border text-fg-muted'"
          >
            {{ tab.num }}
          </span>
          <span>{{ tab.label }}</span>
        </button>
      </nav>

      <!-- 右侧操作组 -->
      <NSpace size="small">
        <NButton size="small" secondary @click="handleOpenPreview">预览路径</NButton>
        <NButton size="small" secondary @click="jsonModalShow = true">JSON</NButton>
        <NButton size="small" :loading="saving" @click="handleSaveDraft">保 存</NButton>
        <NButton size="small" type="primary" :loading="publishing" @click="handleValidateAndPublish">发 布</NButton>
      </NSpace>
    </header>

    <!-- 校验错误横幅 -->
    <NAlert
      v-if="validateErrors.length > 0"
      type="error"
      closable
      class="mx-4 mt-3 shrink-0"
      @close="validateErrors = []"
    >
      <div class="text-xs font-medium">发布前静态校验发现以下问题：</div>
      <ul class="mt-1 list-disc pl-4 text-xs">
        <li v-for="(err, idx) in validateErrors" :key="idx">{{ err.message }}</li>
      </ul>
    </NAlert>

    <!-- Step 1: 基础设置 -->
    <main v-if="step === 1" class="flex-1 overflow-auto p-6">
      <div class="mx-auto max-w-2xl rounded-xl border border-border bg-surface p-6">
        <NForm label-placement="top">
          <NFormItem label="流程编码（全局唯一）">
            <NInput v-model:value="baseForm.code" :disabled="Boolean(defId)" placeholder="如 research_plain_export" class="font-mono" />
          </NFormItem>
          <NFormItem label="流程名称" required>
            <NInput v-model:value="baseForm.name" placeholder="如：科研敏感明文提数审批" />
          </NFormItem>
          <NFormItem label="所属分组">
            <NInput v-model:value="baseForm.groupName" placeholder="数据中心提数" />
          </NFormItem>
          <NFormItem label="流程图标">
            <IconPicker v-model:value="baseForm.icon" />
          </NFormItem>
          <NFormItem label="审批说明">
            <NInput v-model:value="baseForm.description" type="textarea" :rows="3" placeholder="展示在提单选流程卡片上" />
          </NFormItem>
        </NForm>
      </div>
    </main>

    <!-- Step 2: 表单设计（扩展字段配置） -->
    <main v-else-if="step === 2" class="flex-1 overflow-auto p-6">
      <div class="mx-auto max-w-3xl space-y-4 rounded-xl border border-border bg-surface p-6">
        <div class="flex items-center justify-between">
          <div>
            <div class="text-sm font-semibold text-fg">扩展表单字段配置</div>
            <div class="text-xs text-fg-muted">标准提数主表字段（用途、敏感级别、时间区间、口径说明等）已内置，此处可追加流程专属字段</div>
          </div>
          <NButton size="small" type="primary" secondary @click="addExtraField">+ 追加扩展字段</NButton>
        </div>

        <div v-for="(f, idx) in extraFormFields" :key="idx" class="grid grid-cols-12 items-center gap-2 rounded-lg border border-border bg-surface-subtle/50 p-3">
          <NInput v-model:value="f.key" size="small" placeholder="字段Key" class="col-span-3 font-mono" />
          <NInput v-model:value="f.label" size="small" placeholder="中文标签" class="col-span-4" />
          <NSelect
            v-model:value="f.type"
            size="small"
            class="col-span-3"
            :options="[
              { label: '单行文本', value: 'input' },
              { label: '多行文本', value: 'textarea' },
              { label: '日期', value: 'date' },
            ]"
          />
          <div class="col-span-2 flex items-center justify-end gap-2">
            <NSwitch v-model:value="f.required" size="small" />
            <NButton quaternary circle size="tiny" type="error" @click="extraFormFields.splice(idx, 1)">
              <template #icon><AppIcon name="Trash2" :size="13" /></template>
            </NButton>
          </div>
        </div>
      </div>
    </main>

    <!-- Step 3: 流程设计（纯净平坦画布 + 右上角缩放胶囊 + 递归树） -->
    <main v-else-if="step === 3" class="relative flex-1 overflow-auto bg-canvas">
      <!-- 右上角浮层缩放胶囊 -->
      <div class="fixed right-6 top-20 z-20 flex items-center gap-2 rounded-full border border-border bg-surface px-3 py-1.5 text-xs shadow-sm">
        <button
          type="button"
          class="px-1 text-fg-muted hover:text-primary cursor-pointer"
          @click="zoom = Math.max(50, zoom - 10)"
        >
          −
        </button>
        <span class="w-10 text-center font-medium tabular-nums">{{ zoom }}%</span>
        <button
          type="button"
          class="px-1 text-fg-muted hover:text-primary cursor-pointer"
          @click="zoom = Math.min(150, zoom + 10)"
        >
          +
        </button>
      </div>

      <!-- 纯净居中画布（无点阵网格） -->
      <div
        class="flex min-h-full min-w-max flex-col items-center py-10 px-12 origin-top transition-transform"
        :style="{ transform: `scale(${zoom / 100})` }"
      >
        <NodeWrap
          :node="rootNode"
          :selected-id="selectedNode?.nodeId"
          @select="handleSelectNode"
          @add-child="handleAddChild"
          @delete-node="handleDeleteNode"
          @add-branch="handleAddBranch"
          @delete-branch="handleDeleteBranch"
          @move-branch="handleMoveBranch"
        />

        <!-- 流程结束灰点 -->
        <div class="flex flex-col items-center gap-1.5 pt-1">
          <div class="h-3 w-3 rounded-full bg-border" />
          <span class="text-xs text-fg-muted">流程结束</span>
        </div>
      </div>
    </main>

    <!-- Step 4: 高级设置 -->
    <main v-else class="flex-1 overflow-auto p-6">
      <div class="mx-auto max-w-2xl space-y-5 rounded-xl border border-border bg-surface p-6 text-xs">
        <div class="flex items-center justify-between">
          <div>
            <div class="font-medium text-fg">允许首位审批人处理前撤回</div>
            <div class="text-fg-muted">关闭后提交即不可撤回</div>
          </div>
          <NSwitch v-model:value="advancedConfig.allowWithdrawBeforeApprove" />
        </div>
        <div class="flex items-center justify-between">
          <div>
            <div class="font-medium text-fg">催办冷却间隔（分钟）</div>
            <div class="text-fg-muted">防止频繁重复发送催办消息</div>
          </div>
          <NInputNumber v-model:value="advancedConfig.urgeCooldownMinutes" :min="5" :max="1440" size="small" class="w-28" />
        </div>
        <div class="flex items-center justify-between">
          <div>
            <div class="font-medium text-fg">下载完成后自动归档工单</div>
            <div class="text-fg-muted">默认为手动/定时归档</div>
          </div>
          <NSwitch v-model:value="advancedConfig.autoArchiveAfterDownload" />
        </div>
      </div>
    </main>

    <!-- 右侧 520px Overlay 节点配置抽屉 -->
    <NodeConfigDrawer v-model:show="drawerShow" :node="selectedNode" @patch-node="handlePatchNode" />

    <!-- JSON 预览弹窗 -->
    <NModal v-model:show="jsonModalShow" preset="card" title="递归节点树 JSON（前后端同构）" class="max-w-2xl">
      <pre class="max-h-[480px] overflow-auto rounded-lg bg-surface-subtle p-3 font-mono text-xs text-fg">{{ JSON.stringify(rootNode, null, 2) }}</pre>
    </NModal>

    <!-- 路径模拟预览弹窗 -->
    <NModal v-model:show="previewModalShow" preset="card" title="表单条件路由路径模拟预览" class="max-w-xl">
      <div class="space-y-4">
        <div class="grid grid-cols-3 gap-2">
          <NSelect
            v-model:value="previewForm.sensitiveLevel"
            size="small"
            :options="[
              { label: '不含敏感 (NONE)', value: 'NONE' },
              { label: '脱敏交付 (MASKED)', value: 'MASKED' },
              { label: '明文敏感 (PLAIN)', value: 'PLAIN' },
            ]"
            @update:value="runPathPreview"
          />
          <NSelect
            v-model:value="previewForm.purposeType"
            size="small"
            :options="[
              { label: '科研统计', value: 'RESEARCH' },
              { label: '院内运营', value: 'OPERATION' },
              { label: '医保上报', value: 'MEDICAL_INS' },
            ]"
            @update:value="runPathPreview"
          />
          <NSelect
            v-model:value="previewForm.exportFormat"
            size="small"
            :options="[
              { label: 'Excel (.xlsx)', value: 'XLSX' },
              { label: 'CSV (.csv)', value: 'CSV' },
            ]"
            @update:value="runPathPreview"
          />
        </div>
        <div v-if="previewLoading" class="py-6 text-center text-xs text-fg-muted">正在演算命中路径...</div>
        <FlowTimeline v-else :preview-nodes="previewNodes" />
      </div>
    </NModal>
  </div>
</template>
