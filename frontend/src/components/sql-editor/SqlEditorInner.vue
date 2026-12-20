<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { EditorState, Compartment } from '@codemirror/state'
import { EditorView, keymap, placeholder as cmPlaceholder, lineNumbers, highlightActiveLine } from '@codemirror/view'
import { defaultKeymap, history, historyKeymap } from '@codemirror/commands'
import { defaultHighlightStyle, syntaxHighlighting, bracketMatching } from '@codemirror/language'
import { autocompletion, completionKeymap, type CompletionContext, type CompletionResult } from '@codemirror/autocomplete'
import { sql, MySQL, PostgreSQL, StandardSQL } from '@codemirror/lang-sql'
import { format as formatSqlRaw } from 'sql-formatter'
import { useThemeStore } from '@/core/theme'

export interface SqlCompletionSchema {
  tables: Array<{ label: string; detail?: string }>
  columnsByTable: Record<string, Array<{ label: string; detail?: string; refTarget?: string }>>
}

const props = withDefaults(
  defineProps<{
    value: string
    dialect?: string
    placeholder?: string
    readonly?: boolean
    height?: string
    schema?: SqlCompletionSchema
  }>(),
  {
    dialect: 'MYSQL',
    placeholder: '请输入只读 SELECT / WITH 查询语句（Ctrl+Enter 执行）...',
    readonly: false,
    height: '280px',
    schema: () => ({ tables: [], columnsByTable: {} }),
  },
)

const emit = defineEmits<{
  'update:value': [val: string]
  execute: []
}>()

const themeStore = useThemeStore()
const hostRef = ref<HTMLElement | null>(null)
let view: EditorView | null = null
const themeCompartment = new Compartment()
const dialectCompartment = new Compartment()
const readonlyCompartment = new Compartment()

const CACHE_KEYWORDS = [
  { label: 'SELECT TOP', type: 'keyword', detail: 'Caché 前N条' },
  { label: '%ID', type: 'variable', detail: 'Caché 系统主键列' },
  { label: '%SQLUPPER', type: 'function', detail: 'Caché 大写排序函数' },
  { label: '%EXACT', type: 'function', detail: 'Caché 精确匹配' },
  { label: '%STARTSWITH', type: 'keyword', detail: 'Caché 前缀匹配算子' },
  { label: '%EXTERNAL', type: 'function', detail: 'Caché 逻辑值转显示值' },
  { label: '%INTERNAL', type: 'function', detail: 'Caché 显示值转内部值' },
]

function customSqlCompletion(context: CompletionContext): CompletionResult | null {
  const arrowMatch = context.matchBefore(/[A-Za-z_][A-Za-z0-9_]*->[A-Za-z0-9_]*$/)
  if (arrowMatch) {
    const [prefixCol, partial = ''] = arrowMatch.text.split('->')
    const opts: Array<{ label: string; type: string; detail?: string }> = []
    for (const cols of Object.values(props.schema?.columnsByTable || {})) {
      const refCol = cols.find((c) => c.label.toLowerCase() === prefixCol.toLowerCase() && c.refTarget)
      if (refCol?.refTarget) {
        const targetCols = props.schema?.columnsByTable[refCol.refTarget] || []
        for (const tc of targetCols) {
          opts.push({ label: tc.label, type: 'property', detail: `${refCol.refTarget} · ${tc.detail || ''}` })
        }
      }
    }
    if (opts.length > 0) {
      return {
        from: arrowMatch.to - partial.length,
        options: opts,
      }
    }
  }

  const word = context.matchBefore(/[%A-Za-z_][A-Za-z0-9_.]*$/)
  if (!word || (word.from === word.to && !context.explicit)) return null

  const options: Array<{ label: string; type: string; detail?: string }> = []
  if (props.dialect?.toUpperCase() === 'CACHE') {
    options.push(...CACHE_KEYWORDS)
  }
  for (const t of props.schema?.tables || []) {
    options.push({ label: t.label, type: 'class', detail: t.detail || '表/视图' })
  }
  const seenCols = new Set<string>()
  for (const [tbl, cols] of Object.entries(props.schema?.columnsByTable || {})) {
    for (const c of cols) {
      if (seenCols.has(`${tbl}.${c.label}`)) continue
      seenCols.add(`${tbl}.${c.label}`)
      options.push({
        label: c.label,
        type: 'property',
        detail: `${tbl}${c.detail ? ' · ' + c.detail : ''}${c.refTarget ? ' -> ' + c.refTarget : ''}`,
      })
    }
  }
  return options.length > 0 ? { from: word.from, options } : null
}

function buildThemeExt(isDark: boolean) {
  return EditorView.theme(
    {
      '&': {
        height: props.height,
        fontSize: '13px',
        backgroundColor: 'var(--bg-surface)',
        color: 'var(--text-primary)',
      },
      '.cm-scroller': {
        overflow: 'auto',
        fontFamily: 'ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace',
      },
      '.cm-gutters': {
        backgroundColor: 'var(--bg-surface-subtle)',
        color: 'var(--text-muted)',
        borderRight: '1px solid var(--border-subtle)',
      },
      '.cm-activeLine': {
        backgroundColor: isDark ? 'rgba(59, 130, 246, 0.12)' : 'rgba(59, 130, 246, 0.06)',
      },
      '.cm-cursor': {
        borderLeftColor: 'var(--color-primary)',
      },
    },
    { dark: isDark },
  )
}

function buildDialectExt(dialect?: string) {
  const upper = (dialect || 'MYSQL').toUpperCase()
  const d = upper === 'MYSQL' ? MySQL : upper === 'POSTGRESQL' ? PostgreSQL : StandardSQL
  return sql({ dialect: d })
}

/**
 * 保护 InterSystems Caché 2016.2 的 -> 箭头语法与 %ID/%SQLUPPER 系统标识符后再格式化
 */
function formatSql() {
  const raw = view ? view.state.doc.toString() : props.value
  if (!raw.trim()) return
  const placeholders: Array<[string, string]> = []
  let safe = raw.replace(/\b[A-Za-z_][A-Za-z0-9_]*(?:\s*->\s*[A-Za-z_][A-Za-z0-9_]*)+/g, (m) => {
    const token = `__ED_ARROW_${placeholders.length}__`
    placeholders.push([token, m.replace(/\s*->\s*/g, '->')])
    return token
  })
  safe = safe.replace(/%[A-Za-z][A-Za-z0-9_]*/g, (m) => {
    const token = `__ED_PCT_${placeholders.length}__`
    placeholders.push([token, m])
    return token
  })

  try {
    const lang = props.dialect?.toUpperCase() === 'POSTGRESQL'
      ? 'postgresql'
      : props.dialect?.toUpperCase() === 'MYSQL'
        ? 'mysql'
        : 'sql'
    let formatted = formatSqlRaw(safe, { language: lang, keywordCase: 'upper', tabWidth: 2 })
    for (const [token, orig] of placeholders) {
      formatted = formatted.split(token).join(orig)
    }
    if (view) {
      view.dispatch({ changes: { from: 0, to: view.state.doc.length, insert: formatted } })
    }
    emit('update:value', formatted)
  } catch {
    // 若局部方言暂不被 formatter 识别，保持原文本不破坏
  }
}

function insertText(snippet: string) {
  if (!view) return
  const pos = view.state.selection.main.head
  view.dispatch({
    changes: { from: pos, to: pos, insert: snippet },
    selection: { anchor: pos + snippet.length },
  })
  view.focus()
}

defineExpose({ formatSql, insertText })

onMounted(() => {
  if (!hostRef.value) return
  const state = EditorState.create({
    doc: props.value || '',
    extensions: [
      lineNumbers(),
      highlightActiveLine(),
      history(),
      bracketMatching(),
      syntaxHighlighting(defaultHighlightStyle, { fallback: true }),
      cmPlaceholder(props.placeholder),
      dialectCompartment.of(buildDialectExt(props.dialect)),
      themeCompartment.of(buildThemeExt(themeStore.isDark)),
      readonlyCompartment.of(EditorState.readOnly.of(props.readonly)),
      autocompletion({ override: [customSqlCompletion] }),
      keymap.of([
        {
          key: 'Mod-Enter',
          run: () => {
            emit('execute')
            return true
          },
        },
        ...completionKeymap,
        ...defaultKeymap,
        ...historyKeymap,
      ]),
      EditorView.updateListener.of((update) => {
        if (update.docChanged) {
          emit('update:value', update.state.doc.toString())
        }
      }),
    ],
  })
  view = new EditorView({ state, parent: hostRef.value })
})

watch(
  () => props.value,
  (val) => {
    if (!view) return
    const curr = view.state.doc.toString()
    if (val !== curr) {
      view.dispatch({ changes: { from: 0, to: curr.length, insert: val || '' } })
    }
  },
)

watch(
  () => themeStore.isDark,
  (isDark) => {
    view?.dispatch({ effects: themeCompartment.reconfigure(buildThemeExt(isDark)) })
  },
)

watch(
  () => props.dialect,
  (d) => {
    view?.dispatch({ effects: dialectCompartment.reconfigure(buildDialectExt(d)) })
  },
)

watch(
  () => props.readonly,
  (ro) => {
    view?.dispatch({ effects: readonlyCompartment.reconfigure(EditorState.readOnly.of(ro)) })
  },
)

onBeforeUnmount(() => {
  view?.destroy()
  view = null
})
</script>

<template>
  <div ref="hostRef" class="w-full overflow-hidden rounded-lg border border-border bg-surface" />
</template>
