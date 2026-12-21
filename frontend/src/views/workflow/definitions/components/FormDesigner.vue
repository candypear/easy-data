<script setup lang="ts">
import { computed, ref } from 'vue'
import {
  NButton,
  NCheckbox,
  NCheckboxGroup,
  NDatePicker,
  NDivider,
  NInput,
  NInputNumber,
  NModal,
  NRadio,
  NRadioButton,
  NRadioGroup,
  NScrollbar,
  NSelect,
  NSpace,
  NSwitch,
} from 'naive-ui'
import { AppIcon } from '@/core/components'
import {
  FORM_CONTROLS,
  QUICK_FIELD_PRESETS,
  hasFieldOptions,
  type FormControlMeta,
  type FormFieldDef,
  type FormFieldType,
} from '../formSchema'

const props = defineProps<{
  fields: FormFieldDef[]
}>()

const emit = defineEmits<{
  'update:fields': [val: FormFieldDef[]]
}>()

const selectedIdx = ref<number>(props.fields.length > 0 ? 0 : -1)
const previewMode = ref(false)
const jsonModalShow = ref(false)
const builtInExpanded = ref(false)
const previewValues = ref<Record<string, unknown>>({})

// 拖拽状态
const dragSource = ref<{ kind: 'palette'; type: FormFieldType } | { kind: 'preset'; presetIdx: number } | { kind: 'canvas'; idx: number } | null>(null)
const dragOverIdx = ref<number | null>(null)
const isDraggingOverEnd = ref(false)

const controlGroups = [
  { key: 'basic', title: '基础输入' },
  { key: 'choice', title: '选择控件' },
  { key: 'date', title: '日期时间' },
] as const

const typeOptions = FORM_CONTROLS.map((c) => ({ label: c.label, value: c.type }))

const selectedField = computed<FormFieldDef | null>(() => {
  if (selectedIdx.value < 0 || selectedIdx.value >= props.fields.length) return null
  return props.fields[selectedIdx.value] || null
})

function makeUniqueKey(prefix: string): string {
  const existing = new Set(props.fields.map((f) => f.key))
  if (!existing.has(prefix)) return prefix
  let n = 1
  while (existing.has(`${prefix}_${n}`)) n += 1
  return `${prefix}_${n}`
}

function buildFieldFromControl(meta: FormControlMeta): FormFieldDef {
  return {
    key: makeUniqueKey(meta.type),
    label: meta.label,
    type: meta.type,
    required: false,
    span: meta.defaultSpan,
    placeholder: meta.defaultPlaceholder || '',
    tip: '',
    options: meta.hasOptions
      ? [
          { label: '选项一', value: 'opt_1' },
          { label: '选项二', value: 'opt_2' },
        ]
      : undefined,
  }
}

function buildFieldFromPreset(presetIdx: number): FormFieldDef {
  const p = QUICK_FIELD_PRESETS[presetIdx]!
  return {
    key: makeUniqueKey(p.keyPrefix),
    label: p.label,
    type: p.type,
    required: Boolean(p.required),
    span: p.span ?? 1,
    placeholder: p.placeholder || '',
    tip: p.tip || '',
    options: p.options ? p.options.map((o) => ({ ...o })) : undefined,
  }
}

function updateList(next: FormFieldDef[], focusIdx?: number) {
  emit('update:fields', next)
  if (typeof focusIdx === 'number') {
    selectedIdx.value = focusIdx
  } else if (selectedIdx.value >= next.length) {
    selectedIdx.value = next.length - 1
  }
}

function appendField(field: FormFieldDef, insertIdx?: number) {
  const next = [...props.fields]
  const at = typeof insertIdx === 'number' ? Math.max(0, Math.min(insertIdx, next.length)) : next.length
  next.splice(at, 0, field)
  updateList(next, at)
}

function handleAddControl(meta: FormControlMeta) {
  appendField(buildFieldFromControl(meta))
}

function handleAddPreset(presetIdx: number) {
  appendField(buildFieldFromPreset(presetIdx))
}

function patchSelected(patch: Partial<FormFieldDef>) {
  if (selectedIdx.value < 0 || selectedIdx.value >= props.fields.length) return
  const next = props.fields.map((f, i) => (i === selectedIdx.value ? { ...f, ...patch } : f))
  updateList(next)
}

function handleTypeChange(nextType: FormFieldType) {
  const meta = FORM_CONTROLS.find((c) => c.type === nextType)
  const cur = selectedField.value
  if (!cur) return
  const patch: Partial<FormFieldDef> = {
    type: nextType,
    span: meta?.defaultSpan ?? cur.span ?? 1,
  }
  if (hasFieldOptions(nextType) && (!cur.options || cur.options.length === 0)) {
    patch.options = [
      { label: '选项一', value: 'opt_1' },
      { label: '选项二', value: 'opt_2' },
    ]
  }
  patchSelected(patch)
}

function duplicateField(idx: number) {
  const src = props.fields[idx]
  if (!src) return
  const copy: FormFieldDef = {
    ...src,
    key: makeUniqueKey(`${src.key}_copy`),
    label: `${src.label} 副本`,
    options: src.options ? src.options.map((o) => ({ ...o })) : undefined,
  }
  appendField(copy, idx + 1)
}

function moveField(idx: number, delta: -1 | 1) {
  const target = idx + delta
  if (target < 0 || target >= props.fields.length) return
  const next = [...props.fields]
  const tmp = next[idx]!
  next[idx] = next[target]!
  next[target] = tmp
  updateList(next, target)
}

function removeField(idx: number) {
  const next = [...props.fields]
  next.splice(idx, 1)
  updateList(next, Math.min(idx, next.length - 1))
}

function addOption() {
  const cur = selectedField.value
  if (!cur) return
  const list = [...(cur.options || [])]
  const n = list.length + 1
  list.push({ label: `选项${n}`, value: `opt_${n}` })
  patchSelected({ options: list })
}

function patchOption(idx: number, patch: { label?: string; value?: string }) {
  const cur = selectedField.value
  if (!cur?.options) return
  const list = cur.options.map((o, i) => (i === idx ? { ...o, ...patch } : o))
  patchSelected({ options: list })
}

function removeOption(idx: number) {
  const cur = selectedField.value
  if (!cur?.options || cur.options.length <= 1) return
  const list = [...cur.options]
  list.splice(idx, 1)
  patchSelected({ options: list })
}

// 拖拽事件
function onPaletteDragStart(type: FormFieldType, e: DragEvent) {
  dragSource.value = { kind: 'palette', type }
  e.dataTransfer?.setData('text/plain', `palette:${type}`)
}

function onPresetDragStart(presetIdx: number, e: DragEvent) {
  dragSource.value = { kind: 'preset', presetIdx }
  e.dataTransfer?.setData('text/plain', `preset:${presetIdx}`)
}

function onCanvasDragStart(idx: number, e: DragEvent) {
  if (previewMode.value) return
  dragSource.value = { kind: 'canvas', idx }
  e.dataTransfer?.setData('text/plain', `canvas:${idx}`)
}

function clearDragState() {
  dragSource.value = null
  dragOverIdx.value = null
  isDraggingOverEnd.value = false
}

function handleDropAt(targetIdx: number) {
  const src = dragSource.value
  clearDragState()
  if (!src) return
  if (src.kind === 'palette') {
    const meta = FORM_CONTROLS.find((c) => c.type === src.type)
    if (meta) appendField(buildFieldFromControl(meta), targetIdx)
  } else if (src.kind === 'preset') {
    appendField(buildFieldFromPreset(src.presetIdx), targetIdx)
  } else if (src.kind === 'canvas') {
    if (src.idx === targetIdx) return
    const next = [...props.fields]
    const [moved] = next.splice(src.idx, 1)
    if (!moved) return
    const adj = src.idx < targetIdx ? targetIdx - 1 : targetIdx
    next.splice(adj, 0, moved)
    updateList(next, adj)
  }
}

function handleDropEnd() {
  handleDropAt(props.fields.length)
}

const builtInFields = [
  { label: '工单标题', span: 2 },
  { label: '用途分类', span: 1 },
  { label: '目标数据源', span: 1 },
  { label: '数据时间范围', span: 2 },
  { label: '敏感级别', span: 1 },
  { label: '导出格式', span: 1 },
  { label: '需求字段与口径说明', span: 2 },
]

const controlLabelMap = computed(() => {
  const map: Record<string, string> = {}
  for (const c of FORM_CONTROLS) map[c.type] = c.label
  return map
})

function safeStringArray(val: unknown): string[] {
  return Array.isArray(val) ? (val as string[]) : []
}
</script>

<template>
  <div class="flex h-full min-h-0 w-full overflow-hidden bg-canvas">
    <!-- 左栏：组件库与常用业务预设 -->
    <aside class="flex w-60 shrink-0 flex-col border-r border-border bg-surface">
      <div class="border-b border-divider px-4 py-3 text-xs font-semibold text-fg">控件组件库</div>
      <NScrollbar class="flex-1 min-h-0" content-class="p-3 space-y-4">
        <div v-for="group in controlGroups" :key="group.key" class="space-y-2">
          <div class="px-1 text-[11px] font-medium text-fg-muted">{{ group.title }}</div>
          <div class="grid grid-cols-2 gap-2">
            <button
              v-for="ctrl in FORM_CONTROLS.filter((c) => c.group === group.key)"
              :key="ctrl.type"
              type="button"
              draggable="true"
              class="flex flex-col items-center gap-1.5 rounded-lg border border-border bg-surface-subtle/60 px-2 py-2.5 text-[11px] font-medium text-fg transition-colors hover:border-primary hover:bg-primary-soft hover:text-primary cursor-grab active:cursor-grabbing"
              @dragstart="onPaletteDragStart(ctrl.type, $event)"
              @dragend="clearDragState"
              @click="handleAddControl(ctrl)"
            >
              <AppIcon :name="ctrl.icon" :size="15" />
              <span>{{ ctrl.label }}</span>
            </button>
          </div>
        </div>

        <NDivider class="!my-2" />

        <div class="space-y-2">
          <div class="px-1 text-[11px] font-medium text-fg-muted">医院提数快捷字段</div>
          <div class="space-y-1.5">
            <button
              v-for="(preset, pIdx) in QUICK_FIELD_PRESETS"
              :key="preset.keyPrefix"
              type="button"
              draggable="true"
              class="flex w-full items-center justify-between rounded-lg border border-border bg-surface px-2.5 py-2 text-left text-xs text-fg transition-colors hover:border-primary hover:bg-primary-soft hover:text-primary cursor-grab"
              @dragstart="onPresetDragStart(pIdx, $event)"
              @dragend="clearDragState"
              @click="handleAddPreset(pIdx)"
            >
              <span class="truncate font-medium">{{ preset.label }}</span>
              <span class="shrink-0 text-[10px] text-fg-muted">{{ controlLabelMap[preset.type] }}</span>
            </button>
          </div>
        </div>
      </NScrollbar>
    </aside>

    <!-- 中栏：所见即所得可视化画布 -->
    <section class="flex min-w-0 flex-1 flex-col">
      <!-- 画布顶部微工具条 -->
      <div class="flex h-11 shrink-0 items-center justify-between border-b border-border bg-surface px-4 text-xs">
        <div class="flex items-center gap-2 text-fg-muted">
          <span class="font-medium text-fg">提数表单画布</span>
          <span>· 已配置 {{ fields.length }} 个扩展字段</span>
        </div>
        <NSpace size="small" align="center">
          <NButton
            size="tiny"
            :type="previewMode ? 'primary' : 'default'"
            secondary
            @click="previewMode = !previewMode"
          >
            <template #icon><AppIcon :name="previewMode ? 'Pencil' : 'Eye'" :size="13" /></template>
            {{ previewMode ? '返回设计' : '交互预览' }}
          </NButton>
          <NButton size="tiny" quaternary @click="jsonModalShow = true">
            <template #icon><AppIcon name="Code2" :size="13" /></template>
            Schema
          </NButton>
          <NButton
            size="tiny"
            quaternary
            type="error"
            :disabled="fields.length === 0"
            @click="updateList([], -1)"
          >
            清空
          </NButton>
        </NSpace>
      </div>

      <NScrollbar class="flex-1 min-h-0" content-class="p-6">
        <div class="mx-auto max-w-[740px] space-y-4 rounded-xl border border-border bg-surface p-6 shadow-sm">
          <!-- 内置标准提数主表字段（只读折叠提示） -->
          <div class="rounded-lg border border-border bg-surface-subtle/60">
            <button
              type="button"
              class="flex w-full items-center justify-between px-3.5 py-2.5 text-xs cursor-pointer"
              @click="builtInExpanded = !builtInExpanded"
            >
              <div class="flex items-center gap-2">
                <AppIcon name="Lock" :size="13" class="text-fg-muted" />
                <span class="font-medium text-fg">系统内置提数主字段（{{ builtInFields.length }} 项）</span>
                <span class="text-fg-muted">已默认包含，审批与条件路由自动关联</span>
              </div>
              <AppIcon :name="builtInExpanded ? 'ChevronUp' : 'ChevronDown'" :size="14" class="text-fg-muted" />
            </button>
            <div v-if="builtInExpanded" class="grid grid-cols-2 gap-2 border-t border-divider p-3">
              <div
                v-for="bf in builtInFields"
                :key="bf.label"
                class="rounded-md border border-border/80 bg-surface px-2.5 py-1.5 text-[11px] text-fg-muted"
                :class="bf.span === 2 ? 'col-span-2' : ''"
              >
                {{ bf.label }}
              </div>
            </div>
          </div>

          <NDivider class="!mt-2 !mb-4">
            <span class="text-[11px] text-fg-muted">流程专属扩展字段（可拖拽排序）</span>
          </NDivider>

          <!-- 可视化字段网格 -->
          <div
            v-if="fields.length === 0"
            class="flex flex-col items-center justify-center gap-2 rounded-xl border border-dashed py-14 text-center transition-colors"
            :class="isDraggingOverEnd ? 'border-primary bg-primary-soft' : 'border-border bg-surface-subtle/30'"
            @dragover.prevent="isDraggingOverEnd = true"
            @dragleave="isDraggingOverEnd = false"
            @drop.prevent="handleDropEnd"
          >
            <AppIcon name="MousePointerClick" :size="26" class="text-fg-muted" />
            <div class="text-sm font-medium text-fg">从左侧拖拽或点击控件添加到表单</div>
            <div class="text-xs text-fg-muted">保存并发布后，申请人在「我的申请」选择本流程时会自动渲染</div>
          </div>

          <div v-else class="grid grid-cols-2 gap-3">
            <div
              v-for="(f, idx) in fields"
              :key="`${f.key}_${idx}`"
              :draggable="!previewMode"
              class="group relative rounded-lg border p-3 transition-all"
              :class="[
                f.span === 2 || f.type === 'textarea' || f.type === 'radio' || f.type === 'checkbox' || f.type === 'daterange'
                  ? 'col-span-2'
                  : 'col-span-1',
                !previewMode && selectedIdx === idx
                  ? 'border-primary bg-primary-soft/20 ring-2 ring-primary/15'
                  : 'border-border bg-surface hover:border-primary/50',
                !previewMode && dragOverIdx === idx ? 'ring-2 ring-primary' : '',
                !previewMode ? 'cursor-pointer' : '',
              ]"
              @click="!previewMode && (selectedIdx = idx)"
              @dragstart="onCanvasDragStart(idx, $event)"
              @dragover.prevent="!previewMode && (dragOverIdx = idx)"
              @dragleave="dragOverIdx = null"
              @drop.prevent="!previewMode && handleDropAt(idx)"
              @dragend="clearDragState"
            >
              <!-- 选中/悬停操作条 -->
              <div
                v-if="!previewMode"
                class="absolute -top-3 right-2 z-10 flex items-center gap-0.5 rounded-md border border-border bg-surface px-1 py-0.5 shadow-sm transition-opacity"
                :class="selectedIdx === idx ? 'opacity-100' : 'opacity-0 group-hover:opacity-100'"
                @click.stop
              >
                <button
                  type="button"
                  class="rounded p-1 text-fg-muted hover:bg-hover hover:text-fg disabled:opacity-30 cursor-pointer"
                  title="上移"
                  :disabled="idx === 0"
                  @click="moveField(idx, -1)"
                >
                  <AppIcon name="ArrowUp" :size="12" />
                </button>
                <button
                  type="button"
                  class="rounded p-1 text-fg-muted hover:bg-hover hover:text-fg disabled:opacity-30 cursor-pointer"
                  title="下移"
                  :disabled="idx === fields.length - 1"
                  @click="moveField(idx, 1)"
                >
                  <AppIcon name="ArrowDown" :size="12" />
                </button>
                <button
                  type="button"
                  class="rounded p-1 text-fg-muted hover:bg-hover hover:text-primary cursor-pointer"
                  title="复制"
                  @click="duplicateField(idx)"
                >
                  <AppIcon name="Copy" :size="12" />
                </button>
                <button
                  type="button"
                  class="rounded p-1 text-fg-muted hover:bg-hover hover:text-rose-500 cursor-pointer"
                  title="删除"
                  @click="removeField(idx)"
                >
                  <AppIcon name="Trash2" :size="12" />
                </button>
              </div>

              <!-- 标签行 -->
              <div class="mb-1.5 flex items-center justify-between gap-2 text-xs">
                <div class="font-medium text-fg">
                  <span v-if="f.required" class="mr-0.5 text-rose-500">*</span>
                  {{ f.label || '未命名字段' }}
                </div>
                <span v-if="!previewMode" class="font-mono text-[10px] text-fg-muted">{{ f.key }}</span>
              </div>

              <!-- 控件实时渲染 -->
              <div :class="previewMode ? '' : 'pointer-events-none'">
                <NInput
                  v-if="f.type === 'input'"
                  :value="String(previewValues[f.key] ?? f.defaultValue ?? '')"
                  :placeholder="f.placeholder || `请输入${f.label}`"
                  size="small"
                  @update:value="(v) => (previewValues[f.key] = v)"
                />
                <NInput
                  v-else-if="f.type === 'textarea'"
                  :value="String(previewValues[f.key] ?? f.defaultValue ?? '')"
                  type="textarea"
                  :rows="2"
                  :placeholder="f.placeholder || `请输入${f.label}`"
                  size="small"
                  @update:value="(v) => (previewValues[f.key] = v)"
                />
                <NInputNumber
                  v-else-if="f.type === 'number'"
                  :value="(previewValues[f.key] as number | null) ?? null"
                  :placeholder="f.placeholder || '请输入数字'"
                  size="small"
                  class="w-full"
                  @update:value="(v) => (previewValues[f.key] = v)"
                />
                <NSelect
                  v-else-if="f.type === 'select'"
                  :value="(previewValues[f.key] as string | null) ?? null"
                  :options="f.options || []"
                  :placeholder="f.placeholder || '请选择'"
                  size="small"
                  clearable
                  @update:value="(v) => (previewValues[f.key] = v)"
                />
                <NRadioGroup
                  v-else-if="f.type === 'radio'"
                  :value="(previewValues[f.key] as string | null) ?? null"
                  size="small"
                  @update:value="(v) => (previewValues[f.key] = v)"
                >
                  <NSpace>
                    <NRadio v-for="opt in f.options || []" :key="opt.value" :value="opt.value">
                      {{ opt.label }}
                    </NRadio>
                  </NSpace>
                </NRadioGroup>
                <NCheckboxGroup
                  v-else-if="f.type === 'checkbox'"
                  :value="safeStringArray(previewValues[f.key])"
                  @update:value="(v) => (previewValues[f.key] = v)"
                >
                  <NSpace>
                    <NCheckbox v-for="opt in f.options || []" :key="opt.value" :value="opt.value">
                      {{ opt.label }}
                    </NCheckbox>
                  </NSpace>
                </NCheckboxGroup>
                <NSwitch
                  v-else-if="f.type === 'switch'"
                  :value="Boolean(previewValues[f.key] ?? f.defaultValue)"
                  size="small"
                  @update:value="(v) => (previewValues[f.key] = v)"
                />
                <NDatePicker
                  v-else-if="f.type === 'date'"
                  :formatted-value="(previewValues[f.key] as string | null) ?? null"
                  type="date"
                  value-format="yyyy-MM-dd"
                  size="small"
                  class="w-full"
                  :placeholder="f.placeholder || '请选择日期'"
                  @update:formatted-value="(v) => (previewValues[f.key] = v)"
                />
                <NDatePicker
                  v-else-if="f.type === 'daterange'"
                  :formatted-value="(previewValues[f.key] as [string, string] | null) ?? null"
                  type="daterange"
                  value-format="yyyy-MM-dd"
                  size="small"
                  class="w-full"
                  @update:formatted-value="(v) => (previewValues[f.key] = v)"
                />
              </div>

              <div v-if="f.tip" class="mt-1 text-[11px] text-fg-muted">{{ f.tip }}</div>
            </div>

            <!-- 底部拖拽追加槽 -->
            <div
              v-if="!previewMode"
              class="col-span-2 rounded-lg border border-dashed py-3 text-center text-[11px] text-fg-muted transition-colors"
              :class="isDraggingOverEnd ? 'border-primary bg-primary-soft text-primary' : 'border-border/80'"
              @dragover.prevent="isDraggingOverEnd = true"
              @dragleave="isDraggingOverEnd = false"
              @drop.prevent="handleDropEnd"
            >
              拖拽控件到此处追加至表单末尾
            </div>
          </div>
        </div>
      </NScrollbar>
    </section>

    <!-- 右栏：属性配置面板 -->
    <aside class="flex w-72 shrink-0 flex-col border-l border-border bg-surface">
      <div class="border-b border-divider px-4 py-3 text-xs font-semibold text-fg">
        字段属性配置
      </div>
      <NScrollbar class="flex-1 min-h-0" content-class="p-4">
        <div v-if="!selectedField" class="py-16 text-center text-xs text-fg-muted">
          请在中间画布选中一个字段<br />在此调整名称、类型、选项与布局
        </div>
        <div v-else class="space-y-3.5 text-xs">
          <div>
            <label class="mb-1 block font-medium text-fg">字段标识 (Key)</label>
            <NInput
              :value="selectedField.key"
              size="small"
              class="font-mono"
              placeholder="英文唯一键，如 ethicsNo"
              @update:value="(v) => patchSelected({ key: v.trim() })"
            />
          </div>

          <div>
            <label class="mb-1 block font-medium text-fg">字段标题</label>
            <NInput
              :value="selectedField.label"
              size="small"
              placeholder="显示在申请表单上的标签"
              @update:value="(v) => patchSelected({ label: v })"
            />
          </div>

          <div>
            <label class="mb-1 block font-medium text-fg">控件类型</label>
            <NSelect
              :value="selectedField.type"
              :options="typeOptions"
              size="small"
              @update:value="(v) => handleTypeChange(v as FormFieldType)"
            />
          </div>

          <div v-if="selectedField.type !== 'switch' && selectedField.type !== 'radio' && selectedField.type !== 'checkbox' && selectedField.type !== 'daterange'">
            <label class="mb-1 block font-medium text-fg">占位提示</label>
            <NInput
              :value="selectedField.placeholder || ''"
              size="small"
              placeholder="输入框内的灰字提示"
              @update:value="(v) => patchSelected({ placeholder: v })"
            />
          </div>

          <div>
            <label class="mb-1 block font-medium text-fg">填写说明</label>
            <NInput
              :value="selectedField.tip || ''"
              size="small"
              placeholder="显示在控件下方的辅助说明"
              @update:value="(v) => patchSelected({ tip: v })"
            />
          </div>

          <div>
            <label class="mb-1 block font-medium text-fg">表单宽度</label>
            <NRadioGroup
              :value="selectedField.span || 1"
              size="small"
              @update:value="(v) => patchSelected({ span: v as 1 | 2 })"
            >
              <NRadioButton :value="1">半宽（双列）</NRadioButton>
              <NRadioButton :value="2">整行（单列）</NRadioButton>
            </NRadioGroup>
          </div>

          <div class="flex items-center justify-between pt-1">
            <span class="font-medium text-fg">设为必填项</span>
            <NSwitch
              :value="Boolean(selectedField.required)"
              size="small"
              @update:value="(v) => patchSelected({ required: v })"
            />
          </div>

          <!-- 选项配置（select / radio / checkbox） -->
          <div v-if="hasFieldOptions(selectedField.type)" class="space-y-2 border-t border-divider pt-3">
            <div class="flex items-center justify-between">
              <span class="font-medium text-fg">可选项列表</span>
              <NButton size="tiny" type="primary" secondary @click="addOption">+ 添加选项</NButton>
            </div>
            <div
              v-for="(opt, oIdx) in selectedField.options || []"
              :key="oIdx"
              class="flex items-center gap-1.5"
            >
              <NInput
                :value="opt.label"
                size="tiny"
                placeholder="显示名"
                @update:value="(v) => patchOption(oIdx, { label: v })"
              />
              <NInput
                :value="opt.value"
                size="tiny"
                placeholder="值"
                class="font-mono"
                @update:value="(v) => patchOption(oIdx, { value: v })"
              />
              <NButton
                quaternary
                circle
                size="tiny"
                type="error"
                :disabled="(selectedField.options?.length || 0) <= 1"
                @click="removeOption(oIdx)"
              >
                <template #icon><AppIcon name="X" :size="12" /></template>
              </NButton>
            </div>
          </div>

          <div class="border-t border-divider pt-3">
            <NButton
              size="small"
              type="error"
              secondary
              block
              @click="removeField(selectedIdx)"
            >
              <template #icon><AppIcon name="Trash2" :size="13" /></template>
              删除当前字段
            </NButton>
          </div>
        </div>
      </NScrollbar>
    </aside>

    <!-- 表单 Schema JSON 预览 -->
    <NModal v-model:show="jsonModalShow" preset="card" title="表单字段 Schema JSON" class="max-w-xl">
      <pre class="max-h-[460px] overflow-auto rounded-lg bg-surface-subtle p-3 font-mono text-xs text-fg">{{ JSON.stringify(fields, null, 2) }}</pre>
    </NModal>
  </div>
</template>
