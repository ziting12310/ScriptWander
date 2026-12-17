/**
 * 统一的时间 / 状态展示工具，后端返回 ISO 字符串（例如 2026-12-17T10:06:02）
 */
export function fmtTime(value?: string | null): string {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}

export function fmtDate(value?: string | null): string {
  if (!value) return '-'
  return value.slice(0, 10)
}

export const submissionStatusText: Record<number, string> = {
  0: '待审核',
  1: '已通过',
  2: '已拒绝',
  3: '已撤回'
}

export const routeStatusText: Record<number, string> = {
  0: '草稿',
  1: '待审核',
  2: '已发布',
  3: '审核拒绝',
  4: '已撤回',
  5: '已下架'
}

export function submissionStatusType(status: number): string {
  if (status === 1) return 'success'
  if (status === 2) return 'danger'
  if (status === 3) return 'info'
  return 'warning'
}

export function routeStatusType(status: number): string {
  if (status === 2) return 'success'
  if (status === 1) return 'warning'
  if (status === 3) return 'danger'
  if (status === 5) return 'info'
  return 'info'
}

export function sourceTypeText(sourceType: number): string {
  return sourceType === 1 ? '官方' : '用户投稿'
}

export function routeSourceText(sourceType: number): string {
  return sourceType === 1 ? '官方路线' : '书友自建'
}
