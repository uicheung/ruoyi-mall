import request from '@/utils/request'

// ============ 管理端 /mall/admin/pay 模拟支付开关 ============

// 查询当前支付开关
export function getMockSwitch() {
  return request({ url: '/mall/admin/pay/mock-switch', method: 'get' })
}

// 设置支付开关 { mode: 'SUCCESS' | 'FAIL' }
export function setMockSwitch(mode) {
  return request({ url: '/mall/admin/pay/mock-switch', method: 'put', data: { mode } })
}
