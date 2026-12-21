export type FormFieldType =
  | 'input'
  | 'textarea'
  | 'number'
  | 'select'
  | 'radio'
  | 'checkbox'
  | 'date'
  | 'daterange'
  | 'switch'

export interface FormFieldOption {
  label: string
  value: string
}

export interface FormFieldDef {
  key: string
  label: string
  type: FormFieldType
  required?: boolean
  placeholder?: string
  tip?: string
  span?: 1 | 2
  defaultValue?: string | number | boolean | string[] | null
  options?: FormFieldOption[]
}

export interface FormControlMeta {
  type: FormFieldType
  label: string
  icon: string
  group: 'basic' | 'choice' | 'date'
  defaultSpan: 1 | 2
  defaultPlaceholder?: string
  hasOptions?: boolean
}

export const FORM_CONTROLS: FormControlMeta[] = [
  { type: 'input', label: '单行文本', icon: 'Type', group: 'basic', defaultSpan: 1, defaultPlaceholder: '请输入内容' },
  { type: 'textarea', label: '多行文本', icon: 'AlignLeft', group: 'basic', defaultSpan: 2, defaultPlaceholder: '请输入详细说明' },
  { type: 'number', label: '数字输入', icon: 'Hash', group: 'basic', defaultSpan: 1, defaultPlaceholder: '请输入数字' },
  { type: 'select', label: '下拉选择', icon: 'ChevronDownSquare', group: 'choice', defaultSpan: 1, defaultPlaceholder: '请选择', hasOptions: true },
  { type: 'radio', label: '单选框组', icon: 'CircleDot', group: 'choice', defaultSpan: 2, hasOptions: true },
  { type: 'checkbox', label: '多选框组', icon: 'CheckSquare', group: 'choice', defaultSpan: 2, hasOptions: true },
  { type: 'switch', label: '开关切换', icon: 'ToggleLeft', group: 'choice', defaultSpan: 1 },
  { type: 'date', label: '日期选择', icon: 'Calendar', group: 'date', defaultSpan: 1, defaultPlaceholder: '请选择日期' },
  { type: 'daterange', label: '日期区间', icon: 'CalendarRange', group: 'date', defaultSpan: 2 },
]

export const QUICK_FIELD_PRESETS: Array<Omit<FormFieldDef, 'key'> & { keyPrefix: string }> = [
  {
    keyPrefix: 'ethicsNo',
    label: '伦理批件号',
    type: 'input',
    required: true,
    span: 1,
    placeholder: '如：EC-2026-018',
    tip: '涉及敏感明文科研提数时需提供伦理审批编号',
  },
  {
    keyPrefix: 'projectCode',
    label: '课题 / 项目编号',
    type: 'input',
    required: false,
    span: 1,
    placeholder: '请输入立项编号',
  },
  {
    keyPrefix: 'dataScopeNote',
    label: '纳排标准补充',
    type: 'textarea',
    required: false,
    span: 2,
    placeholder: '请补充患者年龄、诊断编码、就诊类型等筛选条件',
  },
  {
    keyPrefix: 'securityConfirm',
    label: '数据安全承诺',
    type: 'radio',
    required: true,
    span: 2,
    options: [
      { label: '仅限院内受控环境使用', value: 'INTERNAL_ONLY' },
      { label: '脱敏后用于课题发表', value: 'RESEARCH_MASKED' },
    ],
  },
]

export function hasFieldOptions(type: string): boolean {
  return type === 'select' || type === 'radio' || type === 'checkbox'
}
