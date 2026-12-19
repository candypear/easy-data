export interface UserItem {
  id: string
  username: string
  name: string
  phone: string
  email: string
  avatar: string
  deptId: string
  deptName: string
  roleIds: string[]
  roleNames: string[]
  status: number
  createTime: string
  updateTime?: string
  remark?: string
}

export interface UserQuery {
  keyword?: string
  status?: number | null
  deptId?: string | null
  current?: number
  size?: number
}

export interface UserForm {
  id?: string
  username: string
  name: string
  phone: string
  email: string
  avatar: string
  deptId: string | null
  roleIds: string[]
  status: number
  remark?: string
}
