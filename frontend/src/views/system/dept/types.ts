export interface DeptItem {
  id: string
  parentId: string | null
  name: string
  code: string
  leaderId?: string | number | null
  leaderName: string | null
  phone: string
  sort: number
  status: number
  deptType: string
  memberCount: number
  remark?: string
  createTime: string
  updateTime?: string
  children?: DeptItem[]
}

export interface DeptForm {
  id?: string
  parentId: string | null
  name: string
  code: string
  leaderId?: string | number | null
  leaderName: string | null
  phone: string
  sort: number
  status: number
  deptType: string
  remark?: string
}
