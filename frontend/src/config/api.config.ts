export interface ResponseAdapterConfig {
  codeField: string
  dataField: string
  messageField: string
  traceIdField?: string
  successCode: number | string
}

export interface AuthEndpointConfig {
  login: string
  refresh: string
  logout: string
  profile: string
  menus: string
  accessTokenField: string
  refreshTokenField: string
}

export interface UploadRequestOptions {
  file: File
  onProgress?: (percent: number) => void
  signal?: AbortSignal
}

export interface UploadResult {
  url: string
  name: string
  size: number
}

export type UploadAdapter = (options: UploadRequestOptions) => Promise<UploadResult>

export interface ApiConfig {
  baseURL: string
  timeout: number
  responseAdapter: ResponseAdapterConfig
  authEndpoints: AuthEndpointConfig
  uploadMode: 'mock' | 'form' | 'presigned'
  uploadUrl: string
  presignUrl: string
  uploadAdapter: UploadAdapter
}

const fileToDataUrl = (file: File): Promise<string> =>
  new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result ?? ''))
    reader.onerror = () => reject(new Error('文件读取失败'))
    reader.readAsDataURL(file)
  })

/**
 * 可插拔上传适配器：默认在 Mock 模式下走本地 DataURL 模拟进度上传，
 * 对接真实后端时在 api.config.ts 将 uploadMode 切换为 'form' 或 'presigned'。
 */
export const defaultUploadAdapter: UploadAdapter = async ({ file, onProgress }) => {
  if (apiConfig.uploadMode === 'mock') {
    onProgress?.(25)
    await new Promise((r) => setTimeout(r, 140))
    onProgress?.(70)
    const dataUrl = await fileToDataUrl(file)
    await new Promise((r) => setTimeout(r, 120))
    onProgress?.(100)
    return {
      url: dataUrl,
      name: file.name,
      size: file.size,
    }
  }

  if (apiConfig.uploadMode === 'presigned') {
    const { http } = await import('@/core/http')
    const presign = await http.post<{ uploadUrl: string; fileUrl: string }>(apiConfig.presignUrl, {
      filename: file.name,
      contentType: file.type,
    })
    const xhr = new XMLHttpRequest()
    await new Promise<void>((resolve, reject) => {
      xhr.open('PUT', presign.uploadUrl)
      xhr.setRequestHeader('Content-Type', file.type || 'application/octet-stream')
      xhr.upload.onprogress = (e) => {
        if (e.lengthComputable) onProgress?.(Math.round((e.loaded / e.total) * 100))
      }
      xhr.onload = () => (xhr.status >= 200 && xhr.status < 300 ? resolve() : reject(new Error('OSS 上传失败')))
      xhr.onerror = () => reject(new Error('网络错误'))
      xhr.send(file)
    })
    return { url: presign.fileUrl, name: file.name, size: file.size }
  }

  // 'form' 表单直传
  const { http } = await import('@/core/http')
  const formData = new FormData()
  formData.append('file', file)
  const res = await http.post<{ url: string }>(apiConfig.uploadUrl, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (e) => {
      if (e.total) onProgress?.(Math.round((e.loaded / e.total) * 100))
    },
  })
  return { url: res.url, name: file.name, size: file.size }
}

export const apiConfig: ApiConfig = {
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 15000,
  responseAdapter: {
    codeField: 'code',
    dataField: 'data',
    messageField: 'message',
    successCode: 200,
  },
  authEndpoints: {
    login: '/api/auth/login',
    refresh: '/api/auth/refresh',
    logout: '/api/auth/logout',
    profile: '/api/auth/profile',
    menus: '/api/auth/menus',
    accessTokenField: 'accessToken',
    refreshTokenField: 'refreshToken',
  },
  uploadMode: 'mock',
  uploadUrl: '/api/files/upload',
  presignUrl: '/api/files/presign',
  uploadAdapter: defaultUploadAdapter,
}
