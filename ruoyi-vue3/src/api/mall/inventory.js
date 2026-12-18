import request from '@/utils/request'

// ============ 管理端 /mall/admin/inventory ============

// 库存列表（分页）
export function listInventory(query) {
  return request({ url: '/mall/admin/inventory/list', method: 'get', params: query })
}

// 单商品库存详情
export function getInventory(productId) {
  return request({ url: '/mall/admin/inventory/' + productId, method: 'get' })
}

// 手工调整库存 StockAdjustBody: { quantity, remark }
export function adjustInventory(productId, data) {
  return request({ url: '/mall/admin/inventory/' + productId + '/adjust', method: 'put', data })
}

// 库存流水（分页）
export function listStockLogs(query) {
  return request({ url: '/mall/admin/inventory/logs', method: 'get', params: query })
}
