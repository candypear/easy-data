<script setup lang="ts">
import { computed } from 'vue'
import { NSelect } from 'naive-ui'
import { useDict } from './index'

const props = withDefaults(
  defineProps<{
    code: string
    value?: string | number | Array<string | number> | null
    placeholder?: string
    clearable?: boolean
    multiple?: boolean
    disabled?: boolean
    numeric?: boolean
  }>(),
  {
    value: null,
    placeholder: '请选择',
    clearable: true,
    multiple: false,
    disabled: false,
    numeric: false,
  },
)

const emit = defineEmits<{
  (e: 'update:value', val: string | number | Array<string | number> | null): void
}>()

const { getOptions, loading } = useDict(props.code)

const selectOptions = computed(() =>
  getOptions(props.code).map((item) => ({
    label: item.label,
    value: props.numeric && !Number.isNaN(Number(item.value)) ? Number(item.value) : item.value,
  })),
)
</script>

<template>
  <NSelect
    :value="value"
    :options="selectOptions"
    :loading="loading"
    :placeholder="placeholder"
    :clearable="clearable"
    :multiple="multiple"
    :disabled="disabled"
    @update:value="(val) => emit('update:value', val)"
  />
</template>
