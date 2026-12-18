import request from '@/utils/request'

// ============ 用户端 /mall/app/aftersale ============

// 提交退货申请（必填原因）AftersaleCreateBody: { orderId, reason }
export function createAftersale(data) {
  return request({ url: '/mall/app/aftersale', method: 'post', data })
}

// 我的退货申请列表（分页）
export function listMyAftersales(query) {
  return request({ url: '/mall/app/aftersale/my', method: 'get', params: query })
}

// 退货申请详情
export function getMyAftersale(aftersaleId) {
  return request({ url: '/mall/app/aftersale/' + aftersaleId, method: 'get' })
}

// ============ 管理端 /mall/admin/aftersale ============

// 退货申请列表（分页）
export function listAftersales(query) {
  return request({ url: '/mall/admin/aftersale/list', method: 'get', params: query })
}

// 退货申请详情
export function getAftersale(aftersaleId) {
  return request({ url: '/mall/admin/aftersale/' + aftersaleId, method: 'get' })
}

// 同意退货（回退库存）
export function approveAftersale(aftersaleId) {
  return request({ url: '/mall/admin/aftersale/' + aftersaleId + '/approve', method: 'post' })
}

// 不同意退货（流程结束）
export function rejectAftersale(aftersaleId) {
  return request({ url: '/mall/admin/aftersale/' + aftersaleId + '/reject', method: 'post' })
}
