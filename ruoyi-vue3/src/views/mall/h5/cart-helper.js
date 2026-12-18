import { CART_STORAGE_KEY } from './mall-constants'

// 本地购物车：仅前端存储，不锁库存。条目 { productId, productName, image, price, quantity, selected }
export function readCart() {
  try {
    const raw = localStorage.getItem(CART_STORAGE_KEY)
    const list = raw ? JSON.parse(raw) : []
    return Array.isArray(list) ? list : []
  } catch (e) {
    return []
  }
}

export function writeCart(list) {
  localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(list))
}

export function addToCart(product, quantity = 1) {
  const list = readCart()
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
  writeCart(list)
  return list
}

export function clearSelected() {
  const list = readCart().filter(item => !item.selected)
  writeCart(list)
  return list
}
