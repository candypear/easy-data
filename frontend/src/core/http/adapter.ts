import type { AxiosRequestConfig, AxiosResponse } from 'axios'
import { apiConfig } from '@/config/api.config'

export type MockHandler = (config: AxiosRequestConfig) => Promise<AxiosResponse | null>

let registeredMockHandler: MockHandler | null = null

export function setMockHandler(handler: MockHandler | null): void {
  registeredMockHandler = handler
}

export function getMockHandler(): MockHandler | null {
  return registeredMockHandler
}

export class ApiError extends Error {
  code: number | string
  traceId?: string
  status?: number

  constructor(message: string, code: number | string = -1, traceId?: string, status?: number) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.traceId = traceId
    this.status = status
  }
}

export function unwrapApiResponse<T = unknown>(payload: unknown): T {
  if (payload === null || typeof payload !== 'object') {
    return payload as T
  }
  const { codeField, dataField, messageField, traceIdField, successCode } = apiConfig.responseAdapter
  const record = payload as Record<string, unknown>

  if (!(codeField in record)) {
    return payload as T
  }

  const code = record[codeField] as number | string
  const traceId = traceIdField ? (record[traceIdField] as string | undefined) : undefined
  if (code === successCode) {
    return record[dataField] as T
  }

  const msg = String(record[messageField] || '请求失败')
  throw new ApiError(msg, code, traceId)
}
