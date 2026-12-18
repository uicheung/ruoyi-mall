import request from '@/utils/request'

// ============ 管理端 /mall/admin/catalog ============

// 类目列表（分页）
export function listCategory(query) {
  return request({ url: '/mall/admin/catalog/category/list', method: 'get', params: query })
}

// 新增类目
export function addCategory(data) {
  return request({ url: '/mall/admin/catalog/category', method: 'post', data })
}

// 编辑类目
export function updateCategory(data) {
  return request({ url: '/mall/admin/catalog/category', method: 'put', data })
}

// 删除类目
export function delCategory(categoryId) {
  return request({ url: '/mall/admin/catalog/category/' + categoryId, method: 'delete' })
}

// 商品列表（分页，可按类目/状态筛选）
export function listProduct(query) {
  return request({ url: '/mall/admin/catalog/product/list', method: 'get', params: query })
}

// 商品详情
export function getProduct(productId) {
  return request({ url: '/mall/admin/catalog/product/' + productId, method: 'get' })
}

// 新增商品（初始下架）
export function addProduct(data) {
  return request({ url: '/mall/admin/catalog/product', method: 'post', data })
}

// 编辑商品
export function updateProduct(data) {
  return request({ url: '/mall/admin/catalog/product', method: 'put', data })
}

// 商品上下架 status: 0上架/1下架
export function changeProductStatus(productId, status) {
  return request({ url: '/mall/admin/catalog/product/' + productId + '/status', method: 'put', params: { status } })
}

// ============ 用户端 /mall/app/catalog ============

// 类目树（正常状态，匿名）
export function listAppCategories() {
  return request({ url: '/mall/app/catalog/categories', method: 'get' })
}

// 上架商品列表（按类目过滤，匿名）
export function listAppProducts(query) {
  return request({ url: '/mall/app/catalog/products', method: 'get', params: query })
}

// 商品详情（仅上架，匿名）
export function getAppProduct(productId) {
  return request({ url: '/mall/app/catalog/products/' + productId, method: 'get' })
}
