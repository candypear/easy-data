import type { AxiosResponse, Method } from 'axios'
import { http } from './index'

export interface DownloadOptions {
  method?: Method
  params?: Record<string, unknown>
  data?: unknown
  filename?: string
}

function parseFilenameFromHeader(disposition?: string): string | null {
  if (!disposition) return null
  const utf8Match = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  if (utf8Match?.[1]) {
    return decodeURIComponent(utf8Match[1])
  }
  const plainMatch = disposition.match(/filename="?([^";]+)"?/i)
  if (plainMatch?.[1]) {
    return decodeURIComponent(plainMatch[1])
  }
  return null
}

export function triggerBlobDownload(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

export async function downloadFile(url: string, options: DownloadOptions = {}): Promise<void> {
  const response = await http.request<AxiosResponse<Blob>>({
    url,
    method: options.method || 'GET',
    params: options.params,
    data: options.data,
    responseType: 'blob',
  })

  const headers = response.headers as Record<string, string | undefined> | undefined
  const disposition = headers?.['content-disposition']
  const parsedName = parseFilenameFromHeader(disposition)
  const finalName = options.filename || parsedName || `download_${Date.now()}`
  triggerBlobDownload(response.data, finalName)
}
