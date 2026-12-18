import request from '@/utils/request'

// ============ 用户端 /mall/app/order ============

// 创建订单（不扣库存）OrderCreateBody: { items, receiverName, receiverPhone, receiverAddress }
export function createOrder(data) {
  return request({ url: '/mall/app/order', method: 'post', data })
}

// 模拟支付（mode 可选：SUCCESS/FAIL，覆盖本次）；未传则回退管理端全局开关
export function payOrder(orderId, mode) {
  const data = mode ? { mode } : {}
  return request({ url: '/mall/app/order/' + orderId + '/pay', method: 'post', data })
}

// 我的订单列表（按状态筛选，分页）
export function listMyOrders(query) {
  return request({ url: '/mall/app/order/list', method: 'get', params: query })
}

// 我的订单详情（含明细）
export function getMyOrder(orderId) {
  return request({ url: '/mall/app/order/' + orderId, method: 'get' })
}

// 手动确认收货
export function confirmReceive(orderId) {
  return request({ url: '/mall/app/order/' + orderId + '/confirm-receive', method: 'post' })
}

// ============ 管理端 /mall/admin/order ============

// 全部订单（筛选）
export function listOrders(query) {
  return request({ url: '/mall/admin/order/list', method: 'get', params: query })
}

// 订单详情（含明细）
export function getOrder(orderId) {
  return request({ url: '/mall/admin/order/' + orderId, method: 'get' })
}

// 发货（启动 1h 计时）
export function deliverOrder(orderId) {
  return request({ url: '/mall/admin/order/' + orderId + '/deliver', method: 'post' })
}
