import request from '@/utils/request'

// ============ 用户端 /mall/app/address ============

// 地址列表（当前会员）
export function listMyAddresses() {
  return request({ url: '/mall/app/address/list', method: 'get' })
}

// 地址详情（编辑页回填，后端按 memberId 校验归属）
export function getAddress(id) {
  return request({ url: '/mall/app/address/' + id, method: 'get' })
}

// 新增地址：{ receiverName, receiverPhone, receiverAddress, isDefault }
export function createAddress(data) {
  return request({ url: '/mall/app/address', method: 'post', data })
}

// 编辑地址（RESTful，path 带 id）
export function updateAddress(id, data) {
  return request({ url: '/mall/app/address/' + id, method: 'put', data })
}

// 删除地址（删默认后由后端自动补位）
export function deleteAddress(id) {
  return request({ url: '/mall/app/address/' + id, method: 'delete' })
}

// 设为默认（后端将该会员其他地址 is_default 置 0）
export function setDefaultAddress(id) {
  return request({ url: '/mall/app/address/' + id + '/default', method: 'post' })
}
