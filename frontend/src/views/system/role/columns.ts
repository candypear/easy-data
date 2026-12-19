import { h } from 'vue'
import { NPopconfirm } from 'naive-ui'
import { hasPermission } from '@/core/auth'
import type { ProTableColumn } from '@/core/components'
import type { RoleItem } from './types'

export function createRoleColumns(actions: {
  onPermission: (row: RoleItem) => void
  onMembers: (row: RoleItem) => void
  onEdit: (row: RoleItem) => void
  onDelete: (row: RoleItem) => void
}): ProTableColumn<RoleItem>[] {
  return [
    { key: 'name', title: '角色名称', minWidth: 140 },
    {
      key: 'code',
      title: '角色编码',
      width: 160,
      render: (row) => h('span', { class: 'font-mono text-xs text-fg' }, row.code),
    },
    {
      key: 'memberCount',
      title: '关联成员',
      width: 110,
      render: (row) =>
        h(
          'button',
          {
            type: 'button',
            class: 'tabular-nums text-primary font-medium hover:underline cursor-pointer',
            onClick: () => actions.onMembers(row),
          },
          `${row.memberCount} 人`,
        ),
    },
    {
      key: 'status',
      title: '状态',
      width: 100,
      render: (row) =>
        h(
          'span',
          {
            class: [
              'inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium',
              row.status === 1
                ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400'
                : 'bg-surface-subtle text-fg-muted border border-border',
            ],
          },
          [
            h('span', { class: ['h-1.5 w-1.5 rounded-full', row.status === 1 ? 'bg-emerald-500' : 'bg-fg-muted'] }),
            row.status === 1 ? '启用' : '停用',
          ],
        ),
    },
    {
      key: 'createTime',
      title: '创建时间',
      width: 150,
      render: (row) => h('span', { class: 'tabular-nums text-fg-muted' }, row.createTime),
    },
    {
      key: 'actions',
      title: '操作',
      width: 220,
      fixed: 'right',
      render: (row) => {
        const items = [
          h(
            'button',
            {
              type: 'button',
              class: 'text-primary hover:underline cursor-pointer',
              onClick: () => actions.onPermission(row),
            },
            '权限配置',
          ),
          h(
            'button',
            {
              type: 'button',
              class: 'text-primary hover:underline cursor-pointer',
              onClick: () => actions.onMembers(row),
            },
            '成员',
          ),
        ]
        if (hasPermission('system:role:edit')) {
          items.push(
            h(
              'button',
              {
                type: 'button',
                class: 'text-primary hover:underline cursor-pointer',
                onClick: () => actions.onEdit(row),
              },
              '编辑',
            ),
          )
        }
        if (hasPermission('system:role:delete') && !row.isSuper) {
          items.push(
            h(
              NPopconfirm,
              { onPositiveClick: () => actions.onDelete(row) },
              {
                trigger: () =>
                  h(
                    'button',
                    { type: 'button', class: 'text-rose-500 hover:underline cursor-pointer' },
                    '删除',
                  ),
                default: () => `确认删除角色「${row.name}」吗？`,
              },
            ),
          )
        }
        return h('div', { class: 'flex items-center gap-3 text-xs' }, items)
      },
    },
  ]
}
