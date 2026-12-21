<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import {
  NCheckbox,
  NDivider,
  NDrawer,
  NDrawerContent,
  NInput,
  NRadio,
  NRadioGroup,
  NSelect,
  NSpace,
  NSwitch,
} from 'naive-ui'
import { userApi } from '@/api/user'
import { roleApi } from '@/api/role'
import { deptApi } from '@/api/dept'
import type { FlowNode } from '@/api/workflow'
import ConditionBuilder from './ConditionBuilder.vue'

const props = defineProps<{
  show: boolean
  node: FlowNode | null
}>()

const emit = defineEmits<{
  'update:show': [val: boolean]
  patchNode: [patch: { nodeName?: string; config?: Record<string, unknown> }]
}>()

const userOptions = ref<Array<{ label: string; value: number }>>([])
const roleOptions = ref<Array<{ label: string; value: number }>>([])
const deptOptions = ref<Array<{ label: string; value: number }>>([])

async function loadOptions() {
  const [usersRes, rolesRes, deptsRes] = await Promise.allSettled([
    userApi.options({}),
    roleApi.listAll(),
    deptApi.listAll(),
  ])
  if (usersRes.status === 'fulfilled') {
    userOptions.value = (usersRes.value || []).map((u) => ({
      label: `${u.name || u.username} (${u.username})`,
      value: Number(u.id),
    }))
  }
  if (rolesRes.status === 'fulfilled') {
    roleOptions.value = (rolesRes.value || []).map((r) => ({
      label: r.name,
      value: Number(r.id),
    }))
  }
  if (deptsRes.status === 'fulfilled') {
    deptOptions.value = (deptsRes.value || []).map((d) => ({
      label: d.name,
      value: Number(d.id),
    }))
  }
}

onMounted(() => {
  void loadOptions()
})

watch(
  () => props.show,
  (visible) => {
    if (visible) {
      void loadOptions()
    }
  },
)

const cfg = computed<Record<string, unknown>>(() => props.node?.config || {})

const candidateScope = computed<Record<string, unknown>>(() => {
  const raw = cfg.value.candidateScope
  if (raw && typeof raw === 'object') {
    return raw as Record<string, unknown>
  }
  return { scopeType: 'ALL', roleIds: [], deptIds: [], userIds: [] }
})

const approverTypeGrid = [
  { value: 'USERS', label: '指定成员' },
  { value: 'INITIATOR_SELECT', label: '发起人自选' },
  { value: 'DIRECT_LEADER', label: '直属主管' },
  { value: 'ROLE', label: '角色' },
  { value: 'DEPT_LEADER', label: '科室负责人' },
  { value: 'DATASOURCE_OWNER', label: '数据源负责人' },
]

const exportDispatchGrid = [
  { value: 'CLAIM_POOL', label: '导出任务认领池' },
  { value: 'ASSIGNED', label: '指定执行人' },
  { value: 'DATASOURCE_OWNER', label: '数据源负责人' },
  { value: 'INITIATOR_SELECT', label: '发起人自选' },
]

function setName(val: string) {
  emit('patchNode', { nodeName: val })
}

function setCfg(key: string, val: unknown) {
  emit('patchNode', { config: { ...cfg.value, [key]: val } })
}

function setCandidateScope(key: string, val: unknown) {
  emit('patchNode', {
    config: {
      ...cfg.value,
      candidateScope: { ...candidateScope.value, [key]: val },
    },
  })
}

function replaceConfig(nextCfg: Record<string, unknown>) {
  emit('patchNode', { config: nextCfg })
}
</script>

<template>
  <NDrawer
    :show="show"
    :width="520"
    placement="right"
    :mask-closable="true"
    @update:show="(v) => emit('update:show', v)"
  >
    <NDrawerContent v-if="node" closable>
      <template #header>
        <div class="flex items-center gap-2 pr-4">
          <NInput
            :value="node.nodeName"
            size="small"
            placeholder="请输入节点名称"
            class="max-w-[320px] font-medium"
            @update:value="setName"
          />
        </div>
      </template>

      <!-- START 节点 -->
      <div v-if="node.nodeType === 'START'" class="space-y-4 text-xs">
        <div class="font-medium text-fg">谁可以发起本审批流程</div>
        <NRadioGroup
          :value="String(cfg.scopeType || 'ALL')"
          @update:value="(v) => setCfg('scopeType', v)"
        >
          <NSpace>
            <NRadio value="ALL">全院成员</NRadio>
            <NRadio value="ROLE">指定角色</NRadio>
            <NRadio value="DEPT">指定科室</NRadio>
            <NRadio value="USERS">指定人员</NRadio>
          </NSpace>
        </NRadioGroup>
        <NSelect
          v-if="cfg.scopeType === 'ROLE'"
          :value="(cfg.roleIds as number[]) || []"
          :options="roleOptions"
          multiple
          filterable
          placeholder="选择可发起角色"
          @update:value="(v) => setCfg('roleIds', v)"
        />
        <NSelect
          v-if="cfg.scopeType === 'DEPT'"
          :value="(cfg.deptIds as number[]) || []"
          :options="deptOptions"
          multiple
          filterable
          placeholder="选择可发起科室"
          @update:value="(v) => setCfg('deptIds', v)"
        />
        <NSelect
          v-if="cfg.scopeType === 'USERS'"
          :value="(cfg.userIds as number[]) || []"
          :options="userOptions"
          multiple
          filterable
          placeholder="选择可发起人员"
          @update:value="(v) => setCfg('userIds', v)"
        />
      </div>

      <!-- APPROVER 节点 -->
      <div v-else-if="node.nodeType === 'APPROVER'" class="space-y-4 text-xs">
        <div>
          <div class="mb-2 font-medium text-fg">设置审批人</div>
          <NRadioGroup
            :value="String(cfg.assigneeType || 'USERS')"
            class="w-full"
            @update:value="(v) => setCfg('assigneeType', v)"
          >
            <div class="grid grid-cols-3 gap-2.5">
              <NRadio v-for="opt in approverTypeGrid" :key="opt.value" :value="opt.value">
                {{ opt.label }}
              </NRadio>
            </div>
          </NRadioGroup>
        </div>

        <NSelect
          v-if="cfg.assigneeType === 'USERS' || !cfg.assigneeType"
          :value="(cfg.userIds as number[]) || []"
          :options="userOptions"
          multiple
          filterable
          placeholder="请选择审批成员"
          @update:value="(v) => setCfg('userIds', v)"
        />

        <NSelect
          v-if="cfg.assigneeType === 'ROLE'"
          :value="(cfg.roleIds as number[]) || []"
          :options="roleOptions"
          multiple
          filterable
          placeholder="请选择审批角色"
          @update:value="(v) => setCfg('roleIds', v)"
        />

        <!-- 发起人自选范围配置 -->
        <div v-if="cfg.assigneeType === 'INITIATOR_SELECT'" class="space-y-3 rounded-lg border border-border bg-surface-subtle/50 p-3">
          <div class="flex items-center justify-between">
            <span class="font-medium text-fg">选择模式</span>
            <NRadioGroup
              :value="String(cfg.selectMode || 'SINGLE')"
              size="small"
              @update:value="(v) => setCfg('selectMode', v)"
            >
              <NSpace>
                <NRadio value="SINGLE">单选一人</NRadio>
                <NRadio value="MULTIPLE">多选多人</NRadio>
              </NSpace>
            </NRadioGroup>
          </div>
          <div class="flex items-center justify-between">
            <span class="text-fg">提单时是否必填</span>
            <NSwitch
              :value="cfg.selectRequired !== false"
              size="small"
              @update:value="(v) => setCfg('selectRequired', v)"
            />
          </div>
          <div class="font-medium text-fg">限定候选人范围（防提单人乱选）</div>
          <NRadioGroup
            :value="String(candidateScope.scopeType || 'ALL')"
            @update:value="(v) => setCandidateScope('scopeType', v)"
          >
            <NSpace>
              <NRadio value="ALL">全院</NRadio>
              <NRadio value="ROLE">按角色</NRadio>
              <NRadio value="DEPT">按科室</NRadio>
              <NRadio value="USERS">固定名单</NRadio>
            </NSpace>
          </NRadioGroup>
          <NSelect
            v-if="candidateScope.scopeType === 'ROLE'"
            :value="(candidateScope.roleIds as number[]) || []"
            :options="roleOptions"
            multiple
            filterable
            placeholder="选择候选角色"
            @update:value="(v) => setCandidateScope('roleIds', v)"
          />
          <NSelect
            v-if="candidateScope.scopeType === 'DEPT'"
            :value="(candidateScope.deptIds as number[]) || []"
            :options="deptOptions"
            multiple
            filterable
            placeholder="选择候选科室"
            @update:value="(v) => setCandidateScope('deptIds', v)"
          />
          <NSelect
            v-if="candidateScope.scopeType === 'USERS'"
            :value="(candidateScope.userIds as number[]) || []"
            :options="userOptions"
            multiple
            filterable
            placeholder="选择固定候选白名单"
            @update:value="(v) => setCandidateScope('userIds', v)"
          />
        </div>

        <NDivider class="!my-3" />

        <div>
          <div class="mb-2 font-medium text-fg">多人审批时采用的审批方式</div>
          <NRadioGroup
            :value="String(cfg.multiMode || 'OR')"
            @update:value="(v) => setCfg('multiMode', v)"
          >
            <NSpace vertical>
              <NRadio value="SEQ">依次审批（按顺序逐级审批）</NRadio>
              <NRadio value="AND">会签（须所有审批人同意）</NRadio>
              <NRadio value="OR">或签（一名审批人同意或拒绝即可）</NRadio>
            </NSpace>
          </NRadioGroup>
        </div>

        <NDivider class="!my-3" />

        <div>
          <div class="mb-2 font-medium text-fg">审批人为空时</div>
          <NRadioGroup
            :value="String(cfg.emptyPolicy || 'BLOCK')"
            @update:value="(v) => setCfg('emptyPolicy', v)"
          >
            <NSpace vertical>
              <NRadio value="BLOCK">阻断流转并提示错误</NRadio>
              <NRadio value="AUTO_PASS">自动通过并记审计日志</NRadio>
              <NRadio value="TRANSFER_ADMIN">自动转交给兜底管理员</NRadio>
            </NSpace>
          </NRadioGroup>
          <NSelect
            v-if="cfg.emptyPolicy === 'TRANSFER_ADMIN'"
            class="mt-2"
            :value="(cfg.fallbackUserIds as number[]) || []"
            :options="userOptions"
            multiple
            filterable
            placeholder="选择兜底管理员"
            @update:value="(v) => setCfg('fallbackUserIds', v)"
          />
        </div>

        <NDivider class="!my-3" />

        <div>
          <div class="mb-2 font-medium text-fg">退回历史节点后的流转策略</div>
          <NRadioGroup
            :value="String(cfg.returnMode || 'REPLAY_PATH')"
            @update:value="(v) => setCfg('returnMode', v)"
          >
            <NSpace vertical>
              <NRadio value="REPLAY_PATH">按流程顺序重走后续节点（合规默认）</NRadio>
              <NRadio value="RETURN_TO_CURRENT">目标节点通过后直接回到本节点</NRadio>
            </NSpace>
          </NRadioGroup>
        </div>
      </div>

      <!-- EXPORT 节点 -->
      <div v-else-if="node.nodeType === 'EXPORT'" class="space-y-4 text-xs">
        <div>
          <div class="mb-2 font-medium text-fg">导出任务派单方式</div>
          <NRadioGroup
            :value="String(cfg.dispatchMode || 'CLAIM_POOL')"
            class="w-full"
            @update:value="(v) => setCfg('dispatchMode', v)"
          >
            <div class="grid grid-cols-2 gap-2.5">
              <NRadio v-for="opt in exportDispatchGrid" :key="opt.value" :value="opt.value">
                {{ opt.label }}
              </NRadio>
            </div>
          </NRadioGroup>
        </div>

        <NSelect
          v-if="cfg.dispatchMode === 'CLAIM_POOL' || !cfg.dispatchMode"
          :value="(cfg.roleIds as number[]) || []"
          :options="roleOptions"
          multiple
          filterable
          placeholder="选择可认领导出任务的角色"
          @update:value="(v) => setCfg('roleIds', v)"
        />
        <NSelect
          v-if="cfg.dispatchMode === 'ASSIGNED'"
          :value="(cfg.userIds as number[]) || []"
          :options="userOptions"
          multiple
          filterable
          placeholder="选择指定导出执行人"
          @update:value="(v) => setCfg('userIds', v)"
        />

        <NDivider class="!my-3" />

        <div>
          <div class="mb-2 font-medium text-fg">导出文件开放下载时机</div>
          <NRadioGroup
            :value="String(cfg.releaseTiming || 'ON_NODE_COMPLETE')"
            @update:value="(v) => setCfg('releaseTiming', v)"
          >
            <NSpace vertical>
              <NRadio value="ON_NODE_COMPLETE">本导出节点完成即开放申请人下载</NRadio>
              <NRadio value="ON_FLOW_END">先置待复核（PENDING_REVIEW），待后续审批通过、流程办结统一开放</NRadio>
            </NSpace>
          </NRadioGroup>
        </div>

        <div class="flex items-center justify-between pt-2">
          <span class="font-medium text-fg">允许导出人退回发起人或上游审批节点</span>
          <NCheckbox
            :checked="cfg.allowReturn !== false"
            @update:checked="(v) => setCfg('allowReturn', v)"
          />
        </div>
      </div>

      <!-- CC 抄送节点 -->
      <div v-else-if="node.nodeType === 'CC'" class="space-y-4 text-xs">
        <div class="font-medium text-fg">抄送对象设置</div>
        <NRadioGroup
          :value="String(cfg.ccType || 'USERS')"
          @update:value="(v) => setCfg('ccType', v)"
        >
          <NSpace>
            <NRadio value="USERS">指定成员</NRadio>
            <NRadio value="ROLE">指定角色</NRadio>
            <NRadio value="STARTER">发起人</NRadio>
          </NSpace>
        </NRadioGroup>
        <NSelect
          v-if="cfg.ccType === 'USERS' || !cfg.ccType"
          :value="(cfg.userIds as number[]) || []"
          :options="userOptions"
          multiple
          filterable
          placeholder="选择抄送人员"
          @update:value="(v) => setCfg('userIds', v)"
        />
        <NSelect
          v-if="cfg.ccType === 'ROLE'"
          :value="(cfg.roleIds as number[]) || []"
          :options="roleOptions"
          multiple
          filterable
          placeholder="选择抄送角色"
          @update:value="(v) => setCfg('roleIds', v)"
        />
      </div>

      <!-- CONDITION 分支节点 -->
      <div v-else-if="node.nodeType === 'CONDITION'" class="space-y-3">
        <div v-if="node.isDefault" class="rounded-lg border border-border bg-surface-subtle p-3 text-xs text-fg-muted">
          当前分支为默认兜底分支（当其他条件均不满足时自动命中），无需配置条件规则。
        </div>
        <ConditionBuilder
          v-else
          :config="cfg"
          @update:config="replaceConfig"
        />
      </div>
    </NDrawerContent>
  </NDrawer>
</template>
