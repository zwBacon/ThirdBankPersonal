/**
 * 带鉴权的文件下载：用于后端以流回传的导出与下载接口（CSV、附件原件）。
 * 统一请求封装只处理 JSON 响应体，因此文件流在此单独处理。
 */
import { GATEWAY_BASE_URL } from '@/common/api/service'
import { TOKEN_KEY } from '@/common/utils/constants'

/** 拼接查询串：空值不参与 */
function toSearch(params?: Record<string, unknown>): string {
  if (!params) return ''
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') return
    search.append(key, String(value))
  })
  const text = search.toString()
  return text ? `?${text}` : ''
}

/**
 * 下载文件流并触发浏览器保存。
 * @param path 网关路径，如 `/product/ledger/export`
 * @param params 查询条件
 * @param fileName 保存文件名
 */
export async function downloadWithAuth(
  path: string,
  params: Record<string, unknown> | undefined,
  fileName: string,
): Promise<void> {
  const token = localStorage.getItem(TOKEN_KEY)
  const response = await fetch(`${GATEWAY_BASE_URL}${path}${toSearch(params)}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  })
  if (!response.ok) {
    throw new Error(`下载失败（HTTP ${response.status}）`)
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.click()
  URL.revokeObjectURL(url)
}

/** 以预签名地址预览或下载：新窗口打开 */
export function openPresigned(url: string): void {
  window.open(url, '_blank', 'noopener')
}
