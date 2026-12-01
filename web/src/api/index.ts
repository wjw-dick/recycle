import http from './request'

export const authApi = {
  captcha: () => http.get('/auth/captcha'),
  login: (data: any) => http.post('/auth/login', data),
  me: () => http.get('/auth/me')
}

export const publicApi = {
  tenant: (tenantCode: string) => http.get(`/public/tenant/${tenantCode}`)
}

export const platformApi = {
  dashboard: () => http.get('/platform/dashboard'),
  tenants: (params: any) => http.get('/platform/tenants', { params }),
  tenantDetail: (id: number) => http.get(`/platform/tenants/${id}`),
  createTenant: (data: any) => http.post('/platform/tenants', data),
  updateStatus: (id: number, data: any) => http.put(`/platform/tenants/${id}/status`, data),
  renew: (id: number, months: number) => http.put(`/platform/tenants/${id}/renew`, { months }),
  resetPwd: (id: number, newPassword: string) => http.put(`/platform/tenants/${id}/reset-password`, { newPassword }),
  plans: () => http.get('/platform/plans'),
  savePlan: (data: any) => http.post('/platform/plans', data),
  deletePlan: (id: number) => http.delete(`/platform/plans/${id}`),
  bills: (params: any) => http.get('/platform/bills', { params }),
  generateBills: (period?: string) => http.post('/platform/bills/generate', { period }),
  payBill: (id: number, payMethod = '对公转账') => http.put(`/platform/bills/${id}/pay`, { payMethod }),
  voidBill: (id: number) => http.put(`/platform/bills/${id}/void`),
  quotas: () => http.get('/platform/quotas'),
  announcements: (params: any) => http.get('/platform/announcements', { params }),
  saveAnnouncement: (data: any) => http.post('/platform/announcements', data),
  deleteAnnouncement: (id: number) => http.delete(`/platform/announcements/${id}`),
  audits: (params: any) => http.get('/platform/audits', { params })
}

export const tenantApi = {
  dashboard: () => http.get('/tenant/dashboard'),
  categories: () => http.get('/tenant/categories'),
  saveCategory: (data: any) => http.post('/tenant/categories', data),
  deleteCategory: (id: number) => http.delete(`/tenant/categories/${id}`),
  prices: (stationId?: number) => http.get('/tenant/prices', { params: { stationId } }),
  savePrices: (data: any) => http.post('/tenant/prices', data),
  priceVersions: () => http.get('/tenant/prices/versions'),
  stations: () => http.get('/tenant/stations'),
  saveStation: (data: any, id?: number) => (id ? http.put(`/tenant/stations/${id}`, data) : http.post('/tenant/stations', data)),
  members: (params: any) => http.get('/tenant/members', { params }),
  createMember: (data: any) => http.post('/tenant/members', data),
  updateMemberStatus: (id: number, status: string) => http.put(`/tenant/members/${id}/status`, { status }),
  collectors: () => http.get('/tenant/collectors'),
  createCollector: (data: any) => http.post('/tenant/collectors', data),
  updateCollector: (id: number, data: any) => http.put(`/tenant/collectors/${id}`, data),
  updateCollectorStatus: (id: number, status: number) => http.put(`/tenant/collectors/${id}/status`, { status }),
  options: () => http.get('/tenant/options'),

  orders: (params: any) => http.get('/tenant/orders', { params }),
  orderDetail: (id: number) => http.get(`/tenant/orders/${id}`),
  createOrder: (data: any) => http.post('/tenant/orders', data),
  assignOrder: (id: number, collectorId: number) => http.put(`/tenant/orders/${id}/assign`, { collectorId }),
  grabOrder: (id: number, collectorId: number) => http.put(`/tenant/orders/${id}/grab`, { collectorId }),
  orderAction: (id: number, action: string, reason?: string) => http.put(`/tenant/orders/${id}/status`, { action, reason }),
  weighOrder: (id: number, data: any) => http.post(`/tenant/orders/${id}/weigh`, data),
  pool: () => http.get('/tenant/orders/pool'),

  wallets: (params: any) => http.get('/tenant/wallets', { params }),
  transactions: (id: number, params: any) => http.get(`/tenant/wallets/${id}/transactions`, { params }),
  adjustWallet: (id: number, data: any) => http.post(`/tenant/wallets/${id}/adjust`, data),
  withdrawals: (params: any) => http.get('/tenant/withdrawals', { params }),
  approveWithdraw: (id: number) => http.put(`/tenant/withdrawals/${id}/approve`),
  rejectWithdraw: (id: number, reason: string) => http.put(`/tenant/withdrawals/${id}/reject`, { reason }),
  applyWithdraw: (data: any) => http.post('/tenant/withdrawals/apply', data),

  inventory: (stationId?: number) => http.get('/tenant/inventory', { params: { stationId } }),
  inbounds: (params: any) => http.get('/tenant/inbounds', { params }),
  batches: (params: any) => http.get('/tenant/batches', { params }),
  pack: (data: any) => http.post('/tenant/batches', data),
  sales: (params: any) => http.get('/tenant/sales', { params }),
  createSale: (data: any) => http.post('/tenant/sales', data),
  profit: () => http.get('/tenant/profit'),
  weighDiff: () => http.get('/tenant/weigh-diff'),
  customers: (type?: string) => http.get('/tenant/customers', { params: { type } }),
  saveCustomer: (data: any, id?: number) => (id ? http.put(`/tenant/customers/${id}`, data) : http.post('/tenant/customers', data)),

  reportDaily: (params: any) => http.get('/tenant/reports/daily', { params }),
  reportCollector: (params: any) => http.get('/tenant/reports/collector', { params }),
  reportCategory: (params: any) => http.get('/tenant/reports/category', { params }),

  configs: () => http.get('/tenant/system/configs'),
  saveConfigs: (data: any) => http.put('/tenant/system/configs', data),
  users: (params: any) => http.get('/tenant/system/users', { params }),
  createUser: (data: any) => http.post('/tenant/system/users', data),
  updateUserStatus: (id: number, status: number) => http.put(`/tenant/system/users/${id}/status`, { status }),
  audits: (params: any) => http.get('/tenant/system/audits', { params }),
  tenantInfo: () => http.get('/tenant/system/tenant'),
  updateTenant: (data: any) => http.put('/tenant/system/tenant', data)
}
