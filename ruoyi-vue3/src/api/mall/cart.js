import request from '@/utils/request'

// ============ 用户端 /mall/app/cart ============

// 购物车列表（当前会员，商品信息实时投影）
export function listCart() {
  return request({ url: '/mall/app/cart/list', method: 'get' })
}

// 加购：{ productId, quantity }
export function addCart(data) {
  return request({ url: '/mall/app/cart', method: 'post', data })
}

// 合并本地未登录购物车：{ items: [{ productId, quantity }] }
export function mergeLocalCart(items) {
  return request({ url: '/mall/app/cart/merge', method: 'post', data: { items } })
}

// 改数量
export function updateCartQuantity(productId, quantity) {
  return request({ url: '/mall/app/cart/' + productId, method: 'put', data: { quantity } })
}

// 勾选 / 取消勾选
export function updateCartSelected(productId, selected) {
  return request({ url: '/mall/app/cart/' + productId + '/selected', method: 'put', data: { selected } })
}

// 全选 / 全不选
export function updateCartSelectedAll(selected) {
  return request({ url: '/mall/app/cart/selected-all', method: 'put', data: { selected } })
}

// 删除单条
export function removeCartItem(productId) {
  return request({ url: '/mall/app/cart/' + productId, method: 'delete' })
}

// 清空已勾选条目（下单成功后）
export function clearSelectedCart() {
  return request({ url: '/mall/app/cart/selected', method: 'delete' })
}

// 清空全部
export function clearCart() {
  return request({ url: '/mall/app/cart', method: 'delete' })
}
