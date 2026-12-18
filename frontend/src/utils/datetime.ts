/**
 * 时间展示：后端统一 `yyyy-MM-dd HH:mm:ss`，兼容 ISO 形式
 */
export function formatDateTime(value?: string | null): string {
  if (!value) return ''
  return value.replace('T', ' ').slice(0, 16)
}

export function formatDate(value?: string | null): string {
  if (!value) return ''
  return value.replace('T', ' ').slice(0, 10)
}
