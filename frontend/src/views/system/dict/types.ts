import type { DictTone } from '@/core/dict'

export interface DictTypeItem {
  id: string
  name: string
  code: string
  isBuiltIn: boolean
  status: number
  remark?: string
}

export interface DictTypeForm {
  id?: string
  name: string
  code: string
  status: number
  remark?: string
}

export interface DictItemForm {
  id?: string
  dictCode: string
  label: string
  value: string | number
  tone: DictTone
  sort: number
  status: number
  remark?: string
}
