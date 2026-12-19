import axios, {
  AxiosError,
  type AxiosInstance,
  type AxiosRequestConfig,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import { apiConfig } from '@/config/api.config'
import { discrete } from '@/core/theme/discrete'
import { ApiError, getMockHandler, unwrapApiResponse } from './adapter'

export interface TokenStorageBridge {
  getAccessToken: () => string
  getRefreshToken: () => string
  setTokens: (accessToken: string, refreshToken: string) => void
  onAuthExpired: () => void
}

let tokenBridge: TokenStorageBridge | null = null

export function bindHttpTokenBridge(bridge: TokenStorageBridge): void {
  tokenBridge = bridge
}

let isRefreshing = false
let pendingQueue: Array<{
  resolve: (token: string) => void
  reject: (err: unknown) => void
}> = []

let lastExpiredNoticeAt = 0

function notifySessionExpiredOnce(message = '登录已过期，请重新登录') {
  const now = Date.now()
  if (now - lastExpiredNoticeAt > 2500) {
    lastExpiredNoticeAt = now
    discrete.message.warning(message)
  }
}

function processQueue(error: unknown, newToken: string | null) {
  const queue = [...pendingQueue]
  pendingQueue = []
  for (const item of queue) {
    if (error || !newToken) {
      item.reject(error)
    } else {
      item.resolve(newToken)
    }
  }
}

async function performRefreshToken(): Promise<string> {
  if (!tokenBridge) throw new Error('Token bridge not bound')
  const refreshToken = tokenBridge.getRefreshToken()
  if (!refreshToken) throw new Error('Missing refresh token')

  const refreshUrl = apiConfig.authEndpoints.refresh
  const reqConfig: AxiosRequestConfig = {
    url: refreshUrl,
    method: 'POST',
    data: { [apiConfig.authEndpoints.refreshTokenField]: refreshToken },
    headers: { 'Content-Type': 'application/json' },
  }

  const mockHandler = getMockHandler()
  let rawData: unknown
  if (mockHandler) {
    const mockRes = await mockHandler(reqConfig)
    if (mockRes) {
      rawData = unwrapApiResponse(mockRes.data)
    } else {
      const res = await axios.request({ ...reqConfig, baseURL: apiConfig.baseURL, timeout: apiConfig.timeout })
      rawData = unwrapApiResponse(res.data)
    }
  } else {
    const res = await axios.request({ ...reqConfig, baseURL: apiConfig.baseURL, timeout: apiConfig.timeout })
    rawData = unwrapApiResponse(res.data)
  }

  const record = rawData as Record<string, string>
  const newAccess = record[apiConfig.authEndpoints.accessTokenField]
  const newRefresh = record[apiConfig.authEndpoints.refreshTokenField] || refreshToken
  if (!newAccess) throw new Error('Invalid refresh response')

  tokenBridge.setTokens(newAccess, newRefresh)
  return newAccess
}

const axiosInstance: AxiosInstance = axios.create({
  baseURL: apiConfig.baseURL,
  timeout: apiConfig.timeout,
})

// 注入可插拔 Mock Adapter（仅当 Mock 命中该模块时拦截，未命中透传真实 HTTP）
const defaultAdapter = axios.defaults.adapter
axiosInstance.defaults.adapter = async (config) => {
  const mockHandler = getMockHandler()
  if (mockHandler) {
    const mockRes = await mockHandler(config)
    if (mockRes) {
      if (mockRes.status >= 400) {
        throw new AxiosError(
          `Request failed with status code ${mockRes.status}`,
          String(mockRes.status),
          config,
          null,
          mockRes,
        )
      }
      return mockRes
    }
  }
  const resolved = axios.getAdapter(defaultAdapter)
  return resolved(config)
}

axiosInstance.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = tokenBridge?.getAccessToken()
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

interface RetryableConfig extends InternalAxiosRequestConfig {
  _retry?: boolean
  _silent?: boolean
}

async function handleUnauthorizedRetry(originalConfig: RetryableConfig): Promise<unknown> {
  originalConfig._retry = true

  if (isRefreshing) {
    return new Promise((resolve, reject) => {
      pendingQueue.push({
        resolve: (newToken: string) => {
          originalConfig.headers = originalConfig.headers || {}
          originalConfig.headers.Authorization = `Bearer ${newToken}`
          resolve(axiosInstance.request(originalConfig))
        },
        reject,
      })
    })
  }

  isRefreshing = true
  try {
    const newToken = await performRefreshToken()
    processQueue(null, newToken)
    originalConfig.headers = originalConfig.headers || {}
    originalConfig.headers.Authorization = `Bearer ${newToken}`
    return axiosInstance.request(originalConfig)
  } catch (refreshErr) {
    processQueue(refreshErr, null)
    tokenBridge?.onAuthExpired()
    notifySessionExpiredOnce()
    return Promise.reject(refreshErr)
  } finally {
    isRefreshing = false
  }
}

async function handleApiFailure(
  err: unknown,
  originalConfig?: RetryableConfig,
  httpStatus?: number,
): Promise<never> {
  if (err instanceof ApiError) {
    if (
      (err.code === 401 || httpStatus === 401) &&
      originalConfig &&
      !originalConfig._retry &&
      !originalConfig.url?.includes(apiConfig.authEndpoints.refresh)
    ) {
      return (await handleUnauthorizedRetry(originalConfig)) as never
    }
    if (!originalConfig?._silent) {
      const displayMsg = err.traceId ? `${err.message} (Trace: ${err.traceId})` : err.message
      discrete.message.error(displayMsg)
    }
    return Promise.reject(err)
  }

  const axiosErr = err as AxiosError
  const status = httpStatus ?? axiosErr?.response?.status

  let message = axiosErr?.message || '网络请求异常'
  let traceId: string | undefined
  let code: number | string = status ?? -1

  const resData = axiosErr?.response?.data as Record<string, unknown> | undefined
  if (resData && typeof resData === 'object') {
    const { messageField, traceIdField, codeField } = apiConfig.responseAdapter
    if (resData[messageField]) message = String(resData[messageField])
    if (traceIdField && resData[traceIdField]) traceId = String(resData[traceIdField])
    if (resData[codeField] !== undefined) code = resData[codeField] as number | string
  }

  if (
    (status === 401 || code === 401) &&
    originalConfig &&
    !originalConfig._retry &&
    !originalConfig.url?.includes(apiConfig.authEndpoints.refresh)
  ) {
    return (await handleUnauthorizedRetry(originalConfig)) as never
  }

  if (!originalConfig?._silent) {
    const displayMsg = traceId ? `${message} (Trace: ${traceId})` : message
    discrete.message.error(displayMsg)
  }

  return Promise.reject(new ApiError(message, code, traceId, status))
}

axiosInstance.interceptors.response.use(
  async (response: AxiosResponse) => {
    const config = response.config as RetryableConfig
    const rt = config.responseType
    if (rt === 'blob' || rt === 'arraybuffer') {
      // 若后端在 blob 下载中返回 JSON 错误体，尝试解析并走统一业务码处理（含 code=401 刷新）
      if (
        response.data instanceof Blob &&
        response.data.type &&
        response.data.type.includes('application/json')
      ) {
        const text = await response.data.text()
        const json = JSON.parse(text)
        try {
          return unwrapApiResponse(json)
        } catch (err) {
          return handleApiFailure(err, config, response.status)
        }
      }
      return response
    }
    try {
      return unwrapApiResponse(response.data) as AxiosResponse
    } catch (err) {
      return handleApiFailure(err, config, response.status)
    }
  },
  async (error: AxiosError) => {
    const originalConfig = error.config as RetryableConfig | undefined
    return handleApiFailure(error, originalConfig, error.response?.status)
  },
)

export interface RequestConfig extends AxiosRequestConfig {
  _silent?: boolean
}

export const http = {
  get<T = unknown>(url: string, config?: RequestConfig): Promise<T> {
    return axiosInstance.get<unknown, T>(url, config)
  },
  post<T = unknown>(url: string, data?: unknown, config?: RequestConfig): Promise<T> {
    return axiosInstance.post<unknown, T>(url, data, config)
  },
  put<T = unknown>(url: string, data?: unknown, config?: RequestConfig): Promise<T> {
    return axiosInstance.put<unknown, T>(url, data, config)
  },
  patch<T = unknown>(url: string, data?: unknown, config?: RequestConfig): Promise<T> {
    return axiosInstance.patch<unknown, T>(url, data, config)
  },
  delete<T = unknown>(url: string, config?: RequestConfig): Promise<T> {
    return axiosInstance.delete<unknown, T>(url, config)
  },
  request<T = unknown>(config: RequestConfig): Promise<T> {
    return axiosInstance.request<unknown, T>(config)
  },
}

export { axiosInstance }
export { ApiError, setMockHandler } from './adapter'
export { createCrudApi } from './crud'
export type { PageResult, CrudApi, EntityId } from './crud'
export { downloadFile } from './download'
