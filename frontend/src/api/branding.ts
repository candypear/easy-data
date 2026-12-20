import { http } from '@/core/http'

export interface SystemBranding {
  appName: string
  logoText: string
  logoUrl: string
  copyright: string
  hasCustomLogo: boolean
}

export interface UpdateBrandingPayload {
  appName: string
  logoText?: string
  copyright?: string
}

export const brandingApi = {
  get: () => http.get<SystemBranding>('/api/system/branding', { _silent: true }),
  update: (payload: UpdateBrandingPayload) =>
    http.put<SystemBranding>('/api/system/branding', payload),
  uploadLogo: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return http.post<SystemBranding>('/api/system/branding/logo', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
  resetLogo: () => http.delete<SystemBranding>('/api/system/branding/logo'),
}
