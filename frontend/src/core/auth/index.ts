import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { apiConfig } from '@/config/api.config'
import { bindHttpTokenBridge, http } from '@/core/http'

export interface UserProfile {
  id: string
  username: string
  name: string
  avatar: string
  phone: string
  email: string
  deptId: string
  deptName: string
  roleCodes: string[]
  roleNames: string[]
  lastLoginAt: string
}

export interface MenuNode {
  id: string
  parentId: string | null
  type: 'catalog' | 'menu' | 'link'
  title: string
  i18nKey?: string
  icon: string
  path: string
  component?: string
  sort: number
  visible: boolean
  keepAlive: boolean
  status: number
  permissions?: Array<{
    id: string
    name: string
    code: string
    status: number
  }>
  children?: MenuNode[]
}

export interface LoginPayload {
  username: string
  password: string
  remember?: boolean
}

export interface LoginResult {
  accessToken: string
  refreshToken: string
  user: UserProfile
  permissions: string[]
  menus: MenuNode[]
}

export const useAuthStore = defineStore(
  'admin-auth',
  () => {
    const accessToken = ref('')
    const refreshToken = ref('')
    const user = ref<UserProfile | null>(null)
    const permissions = ref<string[]>([])
    const menus = ref<MenuNode[]>([])
    const routesLoaded = ref(false)
    const onExpiredCallbacks: Array<() => void> = []

    const isAuthenticated = computed(() => Boolean(accessToken.value))

    function onSessionExpired(cb: () => void) {
      onExpiredCallbacks.push(cb)
    }

    bindHttpTokenBridge({
      getAccessToken: () => accessToken.value,
      getRefreshToken: () => refreshToken.value,
      setTokens: (access, refresh) => {
        accessToken.value = access
        refreshToken.value = refresh
      },
      onAuthExpired: () => {
        clearAuth()
        for (const cb of onExpiredCallbacks) cb()
      },
    })

    async function login(payload: LoginPayload): Promise<LoginResult> {
      const res = await http.post<LoginResult>(apiConfig.authEndpoints.login, payload)
      accessToken.value = res.accessToken
      refreshToken.value = res.refreshToken
      user.value = res.user
      permissions.value = res.permissions
      menus.value = res.menus
      routesLoaded.value = true
      return res
    }

    async function fetchProfileAndMenus(): Promise<void> {
      if (!accessToken.value) return
      const [profileRes, menusRes] = await Promise.all([
        http.get<{ user: UserProfile; permissions: string[] }>(apiConfig.authEndpoints.profile),
        http.get<MenuNode[]>(apiConfig.authEndpoints.menus),
      ])
      user.value = profileRes.user
      permissions.value = profileRes.permissions
      menus.value = menusRes
      routesLoaded.value = true
    }

    async function logout(): Promise<void> {
      try {
        if (accessToken.value) {
          await http.post(apiConfig.authEndpoints.logout, {}, { _silent: true })
        }
      } finally {
        clearAuth()
      }
    }

    function clearAuth() {
      accessToken.value = ''
      refreshToken.value = ''
      user.value = null
      permissions.value = []
      menus.value = []
      routesLoaded.value = false
    }

    function updateUserProfile(patch: Partial<UserProfile>) {
      if (user.value) {
        user.value = { ...user.value, ...patch }
      }
    }

    /** 演示并发 401 刷新时可手动将 accessToken 置为即将过期凭证 */
    function simulateAccessTokenExpired() {
      accessToken.value = 'expired_demo_token'
    }

    function hasPermission(required?: string | string[]): boolean {
      if (!required || (Array.isArray(required) && required.length === 0)) return true
      if (permissions.value.includes('*:*:*')) return true
      const list = Array.isArray(required) ? required : [required]
      return list.some((code) => permissions.value.includes(code))
    }

    return {
      accessToken,
      refreshToken,
      user,
      permissions,
      menus,
      routesLoaded,
      isAuthenticated,
      login,
      logout,
      clearAuth,
      fetchProfileAndMenus,
      updateUserProfile,
      simulateAccessTokenExpired,
      hasPermission,
      onSessionExpired,
    }
  },
  {
    persist: {
      key: 'adminpro-auth',
      pick: ['accessToken', 'refreshToken', 'user', 'permissions', 'menus'],
    },
  },
)

export function hasPermission(required?: string | string[]): boolean {
  return useAuthStore().hasPermission(required)
}
