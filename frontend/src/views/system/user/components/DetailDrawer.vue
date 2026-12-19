<script setup lang="ts">
import { NDescriptions, NDescriptionsItem, NTabPane, NTabs } from 'naive-ui'
import { DictTag } from '@/core/dict'
import { DetailDrawer } from '@/core/components'
import type { UserItem } from '../types'

defineProps<{
  show: boolean
  record: UserItem | null
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'edit', record: UserItem): void
}>()
</script>

<template>
  <DetailDrawer
    :show="show"
    title="用户详情"
    :width="680"
    @update:show="(val) => emit('update:show', val)"
    @edit="record && emit('edit', record)"
  >
    <NTabs v-if="record" type="line">
      <NTabPane name="basic" tab="基础信息">
        <NDescriptions :column="2" label-placement="left" bordered class="mt-3">
          <NDescriptionsItem label="用户 ID">
            <span class="font-mono text-xs">{{ record.id }}</span>
          </NDescriptionsItem>
          <NDescriptionsItem label="登录账号">
            <span class="font-mono">{{ record.username }}</span>
          </NDescriptionsItem>
          <NDescriptionsItem label="用户姓名">{{ record.name }}</NDescriptionsItem>
          <NDescriptionsItem label="手机号码">
            <span class="tabular-nums">{{ record.phone }}</span>
          </NDescriptionsItem>
          <NDescriptionsItem label="电子邮箱">{{ record.email || '-' }}</NDescriptionsItem>
          <NDescriptionsItem label="所属科室">{{ record.deptName }}</NDescriptionsItem>
          <NDescriptionsItem label="账号状态">
            <DictTag code="sys_user_status" :value="record.status" />
          </NDescriptionsItem>
          <NDescriptionsItem label="创建时间">
            <span class="tabular-nums">{{ record.createTime }}</span>
          </NDescriptionsItem>
          <NDescriptionsItem label="拥有角色" :span="2">
            <div class="flex flex-wrap gap-1.5">
              <span
                v-for="r in record.roleNames"
                :key="r"
                class="rounded-md bg-primary-soft px-2 py-0.5 text-xs font-medium text-primary"
              >
                {{ r }}
              </span>
            </div>
          </NDescriptionsItem>
          <NDescriptionsItem label="备注说明" :span="2">
            {{ record.remark || '暂无备注' }}
          </NDescriptionsItem>
        </NDescriptions>
      </NTabPane>

      <NTabPane name="audit" tab="安全动态">
        <div class="mt-3 rounded-xl border border-border bg-surface-subtle p-4 text-xs text-fg-muted space-y-2">
          <div>最近登录时间：<span class="tabular-nums text-fg">2026-12-13 15:20</span></div>
          <div>最近登录 IP：<span class="font-mono text-fg">192.168.10.24</span></div>
          <div>双因子认证：<span class="text-fg">已启用手机短信校验</span></div>
        </div>
      </NTabPane>
    </NTabs>
  </DetailDrawer>
</template>
