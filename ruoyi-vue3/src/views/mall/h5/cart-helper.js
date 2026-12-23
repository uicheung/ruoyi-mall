import { CART_STORAGE_KEY } from './mall-constants'
import { getMemberToken } from '@/utils/memberAuth'
import {
  listCart,
  addCart,
  mergeLocalCart,
  updateCartQuantity,
  updateCartSelected,
  removeCartItem,
  clearSelectedCart
} from '@/api/mall/cart'

// 购物车：登录态以数据库为准（实时查 mall_product 投影）；未登录暂存 localStorage，登录后合并入库。
// 条目结构 { productId, productName, image, price, quantity, selected }

function readLocalCart() {
  try {
    const raw = localStorage.getItem(CART_STORAGE_KEY)
    const list = raw ? JSON.parse(raw) : []
    return Array.isArray(list) ? list : []
  } catch (e) {
    return []
  }
}

function writeLocalCart(list) {
  localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(list))
}

function clearLocalCart() {
  localStorage.removeItem(CART_STORAGE_KEY)
}

/** 读取购物车：已登录走后端，未登录读本地暂存 */
export function readCart() {
  if (getMemberToken()) {
    return listCart().then(res => res.data || res.rows || [])
  }
  return Promise.resolve(readLocalCart())
}

/** 加购：已登录写数据库，未登录暂存本地 */
export function addToCart(product, quantity = 1) {
  if (getMemberToken()) {
    return addCart({ productId: product.productId, quantity }).then(() => true)
  }
  const list = readLocalCart()
  const exist = list.find(item => item.productId === product.productId)
  if (exist) {
    exist.quantity = Math.min((exist.quantity || 0) + quantity, product.quantity || 999999)
    exist.price = product.price
    exist.productName = product.productName
    exist.image = product.image
  } else {
    list.push({
      productId: product.productId,
      productName: product.productName,
      image: product.image,
      price: product.price,
      quantity,
      selected: true
    })
  }
  writeLocalCart(list)
  return Promise.resolve(true)
}

/** 登录后合并本地暂存购物车到数据库 */
export function mergeLocalCartOnLogin() {
  const local = readLocalCart()
  if (!local.length) return Promise.resolve()
  const items = local.map(i => ({ productId: i.productId, quantity: Number(i.quantity || 1) }))
  // 合并失败时保留本地暂存，下次登录可重试
  return mergeLocalCart(items).then(() => clearLocalCart()).catch(() => {})
}

/** 改数量 */
export function saveCartQuantity(productId, quantity) {
  if (!getMemberToken()) {
    const list = readLocalCart()
    const item = list.find(i => i.productId === productId)
    if (item) item.quantity = quantity
    writeLocalCart(list)
    return Promise.resolve()
  }
  return updateCartQuantity(productId, quantity)
}

/** 勾选 / 取消勾选 */
export function saveCartSelected(productId, selected) {
  if (!getMemberToken()) {
    const list = readLocalCart()
    const item = list.find(i => i.productId === productId)
    if (item) item.selected = selected
    writeLocalCart(list)
    return Promise.resolve()
  }
  return updateCartSelected(productId, selected)
}

/** 删除单条 */
export function deleteCartItem(productId) {
  if (!getMemberToken()) {
    writeLocalCart(readLocalCart().filter(i => i.productId !== productId))
    return Promise.resolve()
  }
  return removeCartItem(productId)
}

/** 下单成功后清空已勾选条目 */
export function clearSelected() {
  if (!getMemberToken()) {
    writeLocalCart(readLocalCart().filter(item => !item.selected))
    return Promise.resolve()
  }
  return clearSelectedCart()
}
