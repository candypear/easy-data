import { h } from 'vue'
import { NPopconfirm } from 'naive-ui'
import { hasPermission } from '@/core/auth'
import { DictTag } from '@/core/dict'
import type { ProTableColumn } from '@/core/components'
import type { DeptItem } from './types'

export function createDeptColumns(actions: {
  onAddChild: (row: DeptItem) => void
  onEdit: (row: DeptItem) => void
  onDetail: (row: DeptItem) => void
  onDelete: (row: DeptItem) => void
  onMemberClick: (row: DeptItem) => void
}): ProTableColumn<DeptItem>[] {
  return [
    { key: 'name', title: '科室名称', minWidth: 180 },
    {
      key: 'code',
      title: '科室编码',
      width: 130,
      render: (row) => h('span', { class: 'font-mono text-xs text-fg' }, row.code),
    },
    {
      key: 'deptType',
      title: '类型',
      width: 110,
      render: (row) => h(DictTag, { code: 'dept_type', value: row.deptType }),
    },
    { key: 'leaderName', title: '负责人', width: 110 },
    {
      key: 'memberCount',
      title: '人员数量',
      width: 100,
      render: (row) =>
        h(
          'button',
          {
            type: 'button',
            class: 'tabular-nums text-primary font-medium hover:underline cursor-pointer',
            onClick: () => actions.onMemberClick(row),
          },
          `${row.memberCount} 人`,
        ),
    },
    {
      key: 'status',
      title: '状态',
      width: 100,
      render: (row) => h(DictTag, { code: 'sys_common_status', value: row.status }),
    },
    {
      key: 'actions',
      title: '操作',
      width: 210,
      fixed: 'right',
      render: (row) => {
        const items = [
          h(
            'button',
            { type: 'button', class: 'text-primary hover:underline', onClick: () => actions.onDetail(row) },
            '详情',
          ),
        ]
        if (hasPermission('system:dept:add')) {
          items.push(
            h(
              'button',
              { type: 'button', class: 'text-primary hover:underline', onClick: () => actions.onAddChild(row) },
              '+下级',
            ),
          )
        }
        if (hasPermission('system:dept:edit')) {
          items.push(
            h(
              'button',
              { type: 'button', class: 'text-primary hover:underline', onClick: () => actions.onEdit(row) },
              '编辑',
            ),
          )
        }
        if (hasPermission('system:dept:delete') && row.parentId !== null) {
          items.push(
            h(
              NPopconfirm,
              { onPositiveClick: () => actions.onDelete(row) },
              {
                trigger: () => h('button', { type: 'button', class: 'text-rose-500 hover:underline' }, '删除'),
                default: () => `确认删除科室「${row.name}」吗？`,
              },
            ),
          )
        }
        return h('div', { class: 'flex items-center gap-3 text-xs' }, items)
      },
    },
  ]
}
