import { h } from 'vue'
import { NPopconfirm } from 'naive-ui'
import type { MenuNode } from '@/core/auth'
import { AppIcon, type ProTableColumn } from '@/core/components'

export function createMenuColumns(actions: {
  onAddChild: (row: MenuNode) => void
  onEdit: (row: MenuNode) => void
  onPermission: (row: MenuNode) => void
  onDelete: (row: MenuNode) => void
}): ProTableColumn<MenuNode>[] {
  return [
    {
      key: 'title',
      title: '菜单名称',
      minWidth: 190,
      render: (row) =>
        h('div', { class: 'inline-flex items-center gap-2' }, [
          h(AppIcon, { name: 'GripVertical', size: 14, class: 'text-fg-muted' }),
          h(AppIcon, { name: row.icon || 'Circle', size: 15, class: 'text-fg-muted' }),
          h('span', { class: 'font-medium text-fg' }, row.title),
        ]),
    },
    {
      key: 'type',
      title: '类型',
      width: 90,
      render: (row) => {
        const label = row.type === 'catalog' ? '目录' : row.type === 'link' ? '外链' : '菜单'
        const cls =
          row.type === 'catalog'
            ? 'bg-primary-soft text-primary'
            : 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400'
        return h('span', { class: `rounded px-2 py-0.5 text-xs font-medium ${cls}` }, label)
      },
    },
    {
      key: 'path',
      title: '路由路径',
      minWidth: 160,
      render: (row) => h('span', { class: 'font-mono text-xs text-fg' }, row.path),
    },
    {
      key: 'component',
      title: '组件路径',
      minWidth: 190,
      render: (row) => h('span', { class: 'font-mono text-xs text-fg-muted' }, row.component || '-'),
    },
    {
      key: 'permissions',
      title: '按钮权限',
      minWidth: 200,
      render: (row) => {
        const list = row.permissions || []
        if (list.length === 0) return h('span', { class: 'text-fg-muted' }, '-')
        const visible = list.slice(0, 3)
        const extra = list.length - visible.length
        return h('div', { class: 'flex flex-wrap items-center gap-1' }, [
          ...visible.map((p) =>
            h(
              'span',
              {
                class:
                  'rounded border border-border bg-surface-subtle px-1.5 py-0.5 text-[11px] text-fg-muted',
              },
              p.name.replace(/用户|科室|角色|菜单|字典|文章/g, '') || p.name,
            ),
          ),
          ...(extra > 0
            ? [
                h(
                  'span',
                  {
                    class:
                      'rounded border border-border bg-surface-subtle px-1.5 py-0.5 text-[11px] tabular-nums text-fg-muted',
                  },
                  `+${extra}`,
                ),
              ]
            : []),
        ])
      },
    },
    {
      key: 'sort',
      title: '排序',
      width: 70,
      render: (row) => h('span', { class: 'tabular-nums text-fg' }, String(row.sort)),
    },
    {
      key: 'status',
      title: '状态',
      width: 90,
      render: (row) =>
        h(
          'span',
          {
            class: [
              'inline-flex items-center gap-1.5 text-xs font-medium',
              row.status === 1 ? 'text-emerald-600 dark:text-emerald-400' : 'text-fg-muted',
            ],
          },
          [
            h('span', {
              class: ['h-1.5 w-1.5 rounded-full', row.status === 1 ? 'bg-emerald-500' : 'bg-fg-muted'],
            }),
            row.status === 1 ? '正常' : '停用',
          ],
        ),
    },
    {
      key: 'actions',
      title: '操作',
      width: 170,
      fixed: 'right',
      render: (row) =>
        h('div', { class: 'flex items-center gap-3 text-xs' }, [
          row.type === 'catalog'
            ? h(
                'button',
                { type: 'button', class: 'text-primary hover:underline', onClick: () => actions.onAddChild(row) },
                '+下级',
              )
            : h(
                'button',
                { type: 'button', class: 'text-primary hover:underline', onClick: () => actions.onPermission(row) },
                '权限',
              ),
          h(
            'button',
            { type: 'button', class: 'text-primary hover:underline', onClick: () => actions.onEdit(row) },
            '编辑',
          ),
          h(
            NPopconfirm,
            { onPositiveClick: () => actions.onDelete(row) },
            {
              trigger: () => h('button', { type: 'button', class: 'text-rose-500 hover:underline' }, '删除'),
              default: () => `确认删除「${row.title}」及其子菜单？`,
            },
          ),
        ]),
    },
  ]
}
