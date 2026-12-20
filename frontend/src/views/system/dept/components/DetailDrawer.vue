<script setup lang="ts">
import { NDescriptions, NDescriptionsItem } from 'naive-ui'
import { DictTag } from '@/core/dict'
import { DetailDrawer } from '@/core/components'
import type { DeptItem } from '../types'

defineProps<{
  show: boolean
  record: DeptItem | null
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'edit', record: DeptItem): void
}>()
</script>

<template>
  <DetailDrawer
    :show="show"
    title="科室详情"
    :width="640"
    @update:show="(val) => emit('update:show', val)"
    @edit="record && emit('edit', record)"
  >
    <NDescriptions v-if="record" :column="2" label-placement="left" bordered>
      <NDescriptionsItem label="科室名称">{{ record.name }}</NDescriptionsItem>
      <NDescriptionsItem label="科室编码">
        <span class="font-mono text-xs">{{ record.code }}</span>
      </NDescriptionsItem>
      <NDescriptionsItem label="负责人">{{ record.leaderName || '待指定' }}</NDescriptionsItem>
      <NDescriptionsItem label="联系电话">
        <span class="tabular-nums">{{ record.phone || '-' }}</span>
      </NDescriptionsItem>
      <NDescriptionsItem label="科室类型">
        <DictTag code="dept_type" :value="record.deptType" />
      </NDescriptionsItem>
      <NDescriptionsItem label="人员数量">
        <span class="tabular-nums font-semibold">{{ record.memberCount }} 人</span>
      </NDescriptionsItem>
      <NDescriptionsItem label="状态">
        <DictTag code="sys_common_status" :value="record.status" />
      </NDescriptionsItem>
      <NDescriptionsItem label="创建时间">
        <span class="tabular-nums">{{ record.createTime }}</span>
      </NDescriptionsItem>
      <NDescriptionsItem label="职能说明" :span="2">
        {{ record.remark || '暂无说明' }}
      </NDescriptionsItem>
    </NDescriptions>
  </DetailDrawer>
</template>
