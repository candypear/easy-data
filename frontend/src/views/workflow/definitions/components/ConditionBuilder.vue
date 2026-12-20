<script setup lang="ts">
import { computed } from 'vue'
import { NButton, NInput, NRadioButton, NRadioGroup, NSelect } from 'naive-ui'
import { AppIcon } from '@/core/components'

export interface ConditionRuleItem {
  field: string
  op: string
  value: string
}

const props = defineProps<{
  config: Record<string, unknown>
}>()

const emit = defineEmits<{
  'update:config': [val: Record<string, unknown>]
}>()

const fieldOptions = [
  { label: '敏感级别 (sensitiveLevel)', value: 'sensitiveLevel' },
  { label: '用途分类 (purposeType)', value: 'purposeType' },
  { label: '导出格式 (exportFormat)', value: 'exportFormat' },
  { label: '目标数据源ID (datasourceId)', value: 'datasourceId' },
  { label: '申请科室ID (deptId)', value: 'deptId' },
]

const opOptions = [
  { label: '等于 (EQ)', value: 'EQ' },
  { label: '不等于 (NEQ)', value: 'NEQ' },
  { label: '包含于 (IN)', value: 'IN' },
  { label: '不包含于 (NOT_IN)', value: 'NOT_IN' },
  { label: '文本包含 (CONTAINS)', value: 'CONTAINS' },
  { label: '为空 (IS_EMPTY)', value: 'IS_EMPTY' },
  { label: '非空 (NOT_EMPTY)', value: 'NOT_EMPTY' },
]

const logic = computed({
  get: () => String(props.config.logic || 'AND'),
  set: (v: string) => emit('update:config', { ...props.config, logic: v }),
})

const rules = computed<ConditionRuleItem[]>(() => {
  const raw = props.config.rules
  return Array.isArray(raw) ? (raw as ConditionRuleItem[]) : []
})

function updateRules(next: ConditionRuleItem[]) {
  emit('update:config', { ...props.config, logic: logic.value, rules: next })
}

function addRule() {
  updateRules([...rules.value, { field: 'sensitiveLevel', op: 'EQ', value: 'PLAIN' }])
}

function removeRule(idx: number) {
  const next = [...rules.value]
  next.splice(idx, 1)
  updateRules(next)
}

function patchRule(idx: number, patch: Partial<ConditionRuleItem>) {
  const next = rules.value.map((r, i) => (i === idx ? { ...r, ...patch } : r))
  updateRules(next)
}
</script>

<template>
  <div class="space-y-3">
    <div class="flex items-center justify-between">
      <span class="text-xs font-medium text-fg">满足条件逻辑</span>
      <NRadioGroup v-model:value="logic" size="small">
        <NRadioButton value="AND">同时满足 (AND)</NRadioButton>
        <NRadioButton value="OR">任一满足 (OR)</NRadioButton>
      </NRadioGroup>
    </div>

    <div class="space-y-2">
      <div
        v-for="(rule, idx) in rules"
        :key="idx"
        class="grid grid-cols-12 items-center gap-2 rounded-lg border border-border bg-surface-subtle/50 p-2"
      >
        <div class="col-span-4">
          <NSelect
            :value="rule.field"
            :options="fieldOptions"
            filterable
            tag
            size="small"
            placeholder="字段"
            @update:value="(v) => patchRule(idx, { field: String(v) })"
          />
        </div>
        <div class="col-span-3">
          <NSelect
            :value="rule.op"
            :options="opOptions"
            size="small"
            @update:value="(v) => patchRule(idx, { op: String(v) })"
          />
        </div>
        <div class="col-span-4">
          <NInput
            v-if="rule.op !== 'IS_EMPTY' && rule.op !== 'NOT_EMPTY'"
            :value="String(rule.value ?? '')"
            size="small"
            placeholder="值（IN用逗号分隔）"
            @update:value="(v) => patchRule(idx, { value: v })"
          />
          <span v-else class="text-xs text-fg-muted">无需填值</span>
        </div>
        <div class="col-span-1 flex justify-end">
          <NButton quaternary circle size="tiny" type="error" @click="removeRule(idx)">
            <template #icon><AppIcon name="Trash2" :size="13" /></template>
          </NButton>
        </div>
      </div>
    </div>

    <NButton size="small" dashed block @click="addRule">
      <template #icon><AppIcon name="Plus" :size="14" /></template>
      添加条件规则
    </NButton>
  </div>
</template>
