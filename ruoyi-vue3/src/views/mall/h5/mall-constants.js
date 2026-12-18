// 商城状态映射（来源：architecture-review §2.2 / api.md）
// 订单状态 0~6
export const ORDER_STATUS = {
  0: { label: '待支付', type: 'warning' },
  1: { label: '待发货', type: 'primary' },
  2: { label: '待收货', type: 'success' },
  3: { label: '已完成', type: 'info' },
  4: { label: '售后中', type: 'danger' },
  5: { label: '已退货', type: 'info' },
  6: { label: '已取消', type: 'info' }
}

export const ORDER_STATUS_TABS = [
  { value: '', label: '全部' },
  { value: '0', label: '待支付' },
  { value: '1', label: '待发货' },
  { value: '2', label: '待收货' },
  { value: '4', label: '售后中' },
  { value: '3', label: '已完成' },
  { value: '6', label: '已取消' },
  { value: '5', label: '已退货' }
]

// 售后状态：0待审核 1同意 2不同意
export const AFTERSALE_STATUS = {
  0: { label: '待审核', type: 'warning' },
  1: { label: '已同意', type: 'success' },
  2: { label: '已不同意', type: 'info' }
}

// 库存流水变动类型
export const STOCK_CHANGE_TYPE = {
  D: { label: '支付扣减', type: 'danger' },
  R: { label: '退货回退', type: 'success' },
  M: { label: '手工调整', type: 'primary' }
}

// 本地购物车存储 key（购物车不锁库存）
export const CART_STORAGE_KEY = 'mall-cart'

// 发货后收货/退货窗口：1 小时（毫秒）
export const RECEIVE_WINDOW_MS = 60 * 60 * 1000

// 订单是否处于「待收货且发货后 1h 窗口内」（可确认收货/申请退货）
export function isInReceiveWindow(order) {
  if (!order || String(order.status) !== '2' || !order.deliverTime) return false
  const delivered = new Date(String(order.deliverTime).replace(/-/g, '/')).getTime()
  if (isNaN(delivered)) return false
  const elapsed = Date.now() - delivered
  return elapsed >= 0 && elapsed < RECEIVE_WINDOW_MS
}
