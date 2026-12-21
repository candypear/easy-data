import { h } from 'vue'
import { NDropdown, NPopconfirm } from 'naive-ui'
import { hasPermission } from '@/core/auth'
import { DictTag } from '@/core/dict'
import type { ProTableColumn } from '@/core/components'
import type { UserItem } from './types'

export function createUserColumns(actions: {
  onDetail: (row: UserItem) => void
  onEdit: (row: UserItem) => void
  onDelete: (row: UserItem) => void
  onToggleStatus: (row: UserItem) => void
  onAssignRole: (row: UserItem) => void
  onResetPassword: (row: UserItem) => void
}): ProTableColumn<UserItem>[] {
  return [
    {
      key: 'name',
      title: '用户姓名',
      minWidth: 150,
      render: (row) =>
        h('div', { class: 'flex items-center gap-2.5' }, [
          h(
            'div',
            {
              class:
                'flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-primary-soft text-xs font-semibold text-primary',
            },
            row.name.slice(0, 1),
          ),
          h('div', { class: 'min-w-0' }, [
            h('div', { class: 'truncate text-sm font-medium text-fg' }, row.name),
            h('div', { class: 'truncate text-[11px] font-mono text-fg-muted' }, row.username),
          ]),
        ]),
    },
    {
      key: 'phone',
      title: '手机号码',
      width: 140,
      render: (row) =>
        h(
          'span',
          { class: 'tabular-nums text-fg' },
          row.phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2'),
        ),
    },
    {
      key: 'deptName',
      title: '所属科室',
      width: 130,
    },
    {
      key: 'roleNames',
      title: '角色',
      minWidth: 140,
      render: (row) =>
        h(
          'div',
          { class: 'flex flex-wrap gap-1' },
          row.roleNames.map((name) =>
            h(
              'span',
              {
                class:
                  'rounded-md bg-primary-soft px-2 py-0.5 text-xs font-medium text-primary',
              },
              name,
            ),
          ),
        ),
    },
    {
      key: 'status',
      title: '状态',
      width: 110,
      render: (row) => h(DictTag, { code: 'sys_user_status', value: row.status }),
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
      width: 195,
      fixed: 'right',
      render: (row) => {
        const canEdit = hasPermission('system:user:edit')
        const canDelete = hasPermission('system:user:delete') && row.username !== 'admin'
        const items = [
          h(
            'button',
            {
              type: 'button',
              class: 'text-primary hover:underline cursor-pointer',
              onClick: () => actions.onDetail(row),
            },
            '详情',
          ),
        ]
        if (canEdit) {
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
        if (canDelete) {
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
                default: () => `确认删除用户「${row.name}」吗？`,
              },
            ),
          )
        }
        if (canEdit) {
          const menuOptions =
            row.username === 'admin'
              ? [{ label: '重置密码', key: 'resetPwd' }]
              : [
                  { label: row.status === 1 ? '停用账号' : '启用账号', key: 'toggle' },
                  { label: '分配角色', key: 'role' },
                  { label: '重置密码', key: 'resetPwd' },
                ]
          items.push(
            h(
              NDropdown,
              {
                trigger: 'click',
                options: menuOptions,
                onSelect: (key: string) => {
                  if (key === 'toggle') actions.onToggleStatus(row)
                  if (key === 'role') actions.onAssignRole(row)
                  if (key === 'resetPwd') actions.onResetPassword(row)
                },
              },
              {
                default: () =>
                  h(
                    'button',
                    { type: 'button', class: 'text-fg-muted hover:text-fg cursor-pointer' },
                    '更多 ▾',
                  ),
              },
            ),
          )
        }
        return h('div', { class: 'flex items-center gap-3 text-xs' }, items)
      },
    },
  ]
}
