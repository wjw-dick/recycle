import dayjs from 'dayjs'

export const money = (v: any, symbol = '¥') => {
  const n = Number(v ?? 0)
  if (Number.isNaN(n)) return `${symbol}0.00`
  return `${symbol}${n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
}

export const num = (v: any, digits = 2) => {
  const n = Number(v ?? 0)
  if (Number.isNaN(n)) return (0).toFixed(digits)
  return n.toLocaleString('zh-CN', { minimumFractionDigits: digits, maximumFractionDigits: digits })
}

export const weight = (v: any) => `${num(v, 2)} kg`

export const dateTime = (v: any) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm') : '-')

export const dateOnly = (v: any) => (v ? dayjs(v).format('YYYY-MM-DD') : '-')

export const orderStatus: Record<string, { label: string; type: string }> = {
  PENDING_ASSIGN: { label: '待接单', type: 'warning' },
  ACCEPTED: { label: '已接单', type: 'primary' },
  DEPARTED: { label: '已出发', type: 'primary' },
  ARRIVED: { label: '已到达', type: 'primary' },
  WEIGHING: { label: '称重中', type: 'primary' },
  PENDING_CONFIRM: { label: '待确认', type: 'warning' },
  COMPLETED: { label: '已完成', type: 'success' },
  CANCELLED: { label: '已取消', type: 'info' }
}

export const tenantStatus: Record<string, { label: string; type: string }> = {
  TRIAL: { label: '试用中', type: 'warning' },
  ACTIVE: { label: '正常', type: 'success' },
  ARREARS: { label: '欠费', type: 'danger' },
  SUSPENDED: { label: '已停用', type: 'info' },
  EXPIRED: { label: '已到期', type: 'info' }
}

export const withdrawStatus: Record<string, { label: string; type: string }> = {
  PENDING: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已打款', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  PAID: { label: '已打款', type: 'success' }
}

export const billStatus: Record<string, { label: string; type: string }> = {
  UNPAID: { label: '未支付', type: 'warning' },
  PAID: { label: '已支付', type: 'success' },
  VOID: { label: '已作废', type: 'info' }
}

export const batchStatus: Record<string, { label: string; type: string }> = {
  OPEN: { label: '待出货', type: 'primary' },
  PARTIAL: { label: '部分出货', type: 'warning' },
  SOLD: { label: '已售罄', type: 'success' }
}

export const orderType: Record<string, string> = {
  HOME: '上门回收',
  STATION: '站点交投',
  ENTERPRISE: '企业清运'
}

export const roleText: Record<string, string> = {
  TENANT_ADMIN: '租户管理员',
  DISPATCHER: '调度员',
  FINANCE: '财务',
  COLLECTOR: '回收员'
}

export const trendText = (v: number) => (v > 0 ? `+${v}%` : `${v}%`)
