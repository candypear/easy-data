<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { NButton, NDrawer, NDrawerContent, NEmpty, NPopconfirm, NSelect } from 'naive-ui'
import { roleApi } from '@/api/role'
import { userApi } from '@/api/user'
import { discrete } from '@/core/theme/discrete'
import type { UserItem } from '@/views/system/user/types'
import type { RoleItem } from '../types'

const props = defineProps<{
  show: boolean
  role: RoleItem | null
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'saved'): void
}>()

const members = ref<UserItem[]>([])
const allUsers = ref<UserItem[]>([])
const selectedToAdd = ref<string[]>([])
const adding = ref(false)

async function loadData() {
  if (!props.role) return
  const [memList, userRes] = await Promise.all([
    roleApi.getMembers(props.role.id),
    userApi.list({ current: 1, size: 100 }),
  ])
  members.value = memList
  allUsers.value = userRes.records
}

watch(
  () => props.show,
  (val) => {
    if (val) {
      selectedToAdd.value = []
      void loadData()
    }
  },
)

const candidateOptions = computed(() => {
  const currentIds = new Set(members.value.map((m) => m.id))
  return allUsers.value
    .filter((u) => !currentIds.has(u.id))
    .map((u) => ({ label: `${u.name} (${u.deptName})`, value: u.id }))
})

async function handleAddMembers() {
  if (!props.role || selectedToAdd.value.length === 0) return
  adding.value = true
  try {
    await roleApi.addMembers(props.role.id, selectedToAdd.value)
    discrete.message.success(`已添加 ${selectedToAdd.value.length} 名成员`)
    selectedToAdd.value = []
    await loadData()
    emit('saved')
  } finally {
    adding.value = false
  }
}

async function handleRemove(user: UserItem) {
  if (!props.role) return
  await roleApi.removeMember(props.role.id, user.id)
  discrete.message.success(`已将 ${user.name} 移出该角色`)
  await loadData()
  emit('saved')
}
</script>

<template>
  <NDrawer
    :show="show"
    :width="560"
    placement="right"
    @update:show="(val) => emit('update:show', val)"
  >
    <NDrawerContent :title="`角色成员管理 · ${role?.name || ''}`" closable>
      <div class="space-y-4">
        <div class="flex items-center gap-2">
          <NSelect
            v-model:value="selectedToAdd"
            :options="candidateOptions"
            multiple
            filterable
            placeholder="按姓名或科室选择要批量拉入的用户..."
            class="flex-1"
          />
          <NButton
            type="primary"
            :disabled="selectedToAdd.length === 0"
            :loading="adding"
            @click="handleAddMembers"
          >
            添加成员
          </NButton>
        </div>

        <div v-if="members.length === 0" class="py-12">
          <NEmpty description="该角色暂无关联成员" />
        </div>

        <div v-else class="divide-y divide-divider rounded-xl border border-border">
          <div
            v-for="user in members"
            :key="user.id"
            class="flex items-center justify-between px-4 py-3 text-sm hover:bg-hover"
          >
            <div class="flex items-center gap-3">
              <div class="flex h-8 w-8 items-center justify-center rounded-full bg-primary-soft text-xs font-semibold text-primary">
                {{ user.name.slice(0, 1) }}
              </div>
              <div>
                <div class="font-medium text-fg">{{ user.name }}</div>
                <div class="text-xs text-fg-muted">{{ user.deptName }} · <span class="font-mono">{{ user.username }}</span></div>
              </div>
            </div>

            <NPopconfirm
              v-if="!(role?.isSuper && user.username === 'admin')"
              @positive-click="handleRemove(user)"
            >
              <template #trigger>
                <button type="button" class="text-xs text-rose-500 hover:underline">移出</button>
              </template>
              确定将「{{ user.name }}」移出该角色吗？
            </NPopconfirm>
            <span v-else class="text-xs text-fg-muted">锁定保护</span>
          </div>
        </div>
      </div>
    </NDrawerContent>
  </NDrawer>
</template>
