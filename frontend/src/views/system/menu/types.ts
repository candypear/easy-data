export interface MenuButtonPermission {
  id: string
  name: string
  code: string
  status: number
}

export interface MenuFormPayload {
  id?: string
  parentId: string | null
  type: 'catalog' | 'menu' | 'link'
  title: string
  icon: string
  path: string
  component?: string
  sort: number
  visible: boolean
  keepAlive: boolean
  status: number
  permissions?: MenuButtonPermission[]
}
