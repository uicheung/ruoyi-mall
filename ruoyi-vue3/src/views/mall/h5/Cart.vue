<template>
  <div class="cart-page">
    <el-empty v-if="!cart.length" description="购物车是空的" />
    <template v-else>
      <div v-for="item in cart" :key="item.productId" class="cart-item glass-card">
        <el-checkbox v-model="item.selected" class="cart-check" @change="changeSelected(item)" />
        <el-image class="cart-img" :src="item.image || defaultImg" fit="cover">
          <template #error><AquaImageEmpty text="暂无图片" /></template>
        </el-image>
        <div class="cart-info glass-readability-island">
          <div class="cart-name">{{ item.productName }}</div>
          <div class="cart-bottom">
            <span class="cart-price">¥{{ item.price }}</span>
            <el-input-number v-model="item.quantity" :min="1" class="cart-stepper" @change="changeQuantity(item)" />
            <el-button link type="danger" class="cart-remove" @click="remove(item)"><svg t="1797571494059" class="icon" viewBox="0 0 1024 1024" version="1.1" xmlns="http://www.w3.org/2000/svg" p-id="6246" width="20" height="20"><path d="M178.15 928.18c-20.51 0-41.01-7.83-56.66-23.48-31.31-31.31-31.31-82.02 0-113.33L791.2 121.7c31.31-31.31 82.02-31.31 113.33 0s31.31 82.02 0 113.33L234.81 904.7c-15.65 15.65-36.16 23.48-56.66 23.48z" fill="#F3939C" p-id="6247"></path><path d="M847.85 928.18c-20.51 0-41.01-7.83-56.66-23.48L121.48 235.03c-31.31-31.31-31.31-82.02 0-113.33s82.02-31.31 113.33 0l669.71 669.67c31.31 31.31 31.31 82.02 0 113.33-15.66 15.65-36.16 23.48-56.67 23.48z" fill="#E31837" p-id="6248"></path></svg></el-button>
          </div>
        </div>
      </div>

      <div class="cart-footer">
        <div class="cart-summary glass-readability-island">
          <div class="cart-total-line">
            合计：<span class="total">¥{{ total.toFixed(2) }}</span>
          </div>
          <div class="sub">已选 {{ selectedCount }} 件（价格实时同步，下单时校验库存）</div>
        </div>
        <el-button type="primary" class="glass-btn-primary cart-checkout-btn" :disabled="selectedCount === 0" @click="checkout">去结算</el-button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMemberToken } from '@/utils/memberAuth'
import { readCart, saveCartQuantity, saveCartSelected, deleteCartItem } from './cart-helper'
import AquaImageEmpty from '@/components/AquaImageEmpty.vue'

const router = useRouter()
const cart = ref([])
const defaultImg = 'data:image/svg+xml;charset=UTF-8,%3Csvg xmlns="http://www.w3.org/2000/svg" width="100" height="100"%3E%3Crect width="100%25" height="100%25" fill="%23f0f0f0"/%3E%3C/svg%3E'

const selectedItems = computed(() => cart.value.filter(i => i.selected))
const selectedCount = computed(() => selectedItems.value.reduce((s, i) => s + Number(i.quantity || 0), 0))
const total = computed(() => selectedItems.value.reduce((s, i) => s + Number(i.price || 0) * Number(i.quantity || 0), 0))

function load() {
  readCart().then(list => { cart.value = list })
    .catch(() => ElMessage.error('购物车加载失败'))
}

function changeSelected(item) {
  saveCartSelected(item.productId, !!item.selected)
    .catch(() => { item.selected = !item.selected; ElMessage.error('操作失败') })
}

function changeQuantity(item) {
  if (item.quantity < 1) item.quantity = 1
  saveCartQuantity(item.productId, Number(item.quantity))
    .catch(() => { ElMessage.error('数量更新失败'); load() })
}

function remove(item) {
  deleteCartItem(item.productId).then(() => {
    cart.value = cart.value.filter(i => i.productId !== item.productId)
  }).catch(() => ElMessage.error('删除失败'))
}

function checkout() {
  if (!getMemberToken()) {
    router.push({ path: '/m/login', query: { redirect: '/m/checkout' } })
    return
  }
  router.push('/m/checkout')
}

onMounted(load)
</script>

<style scoped>
.cart-page { padding: var(--glass-space-1); }
.cart-item { display: flex; align-items: center; gap: var(--glass-space-2); padding: var(--glass-space-3); margin-bottom: var(--glass-space-2); }
.cart-check { flex-shrink: 0; }
.cart-check :deep(.el-checkbox__inner) {
  width: var(--glass-touch-min);
  height: var(--glass-touch-min);
  border-radius: var(--glass-radius-sm);
  border-color: var(--glass-border-strong);
  background: var(--glass-surface-solid-strong);
}
.cart-check :deep(.el-checkbox__inner::after) {
  left: 15px;
  top: 8px;
  width: 6px;
  height: 12px;
  border-width: 2px;
  border-color: var(--glass-text-on-brand);
}
.cart-check :deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
  background-color: var(--glass-brand);
  border-color: var(--glass-brand);
}
.cart-check :deep(.el-checkbox__label) { display: none; }
.cart-img {
  width: 70px;
  height: 70px;
  border-radius: var(--glass-radius-sm);
  flex-shrink: 0;
  background: var(--glass-product-bg);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.cart-info { flex: 1; min-width: 0; padding: var(--glass-space-2) var(--glass-space-3); }
.cart-name { font-size: var(--glass-fs-base); font-weight: 500; color: var(--glass-text); line-height: var(--glass-lh-tight); }
.cart-bottom { display: flex; align-items: center; justify-content: space-between; gap: var(--glass-space-1); margin-top: var(--glass-space-2); }
.cart-price { color: var(--glass-price); font-family: var(--glass-font-display); font-size: var(--glass-fs-md); font-weight: 700; }
.cart-stepper { min-width: 0; }
.cart-stepper :deep(.el-input-number__decrease),
.cart-stepper :deep(.el-input-number__increase) {
  width: var(--glass-touch-min);
  height: var(--glass-touch-min);
  background: var(--glass-surface-solid-strong);
  color: var(--glass-text);
}
.cart-stepper :deep(.el-input__wrapper) {
  min-height: var(--glass-touch-min);
  padding: 0 var(--glass-space-4);
  background: var(--glass-surface-solid-strong);
  box-shadow: none;
}
.cart-remove {
  width: var(--glass-touch-min);
  height: var(--glass-touch-min);
  min-width: var(--glass-touch-min);
  min-height: var(--glass-touch-min);
  padding: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--glass-radius-pill);
  color: var(--glass-danger);
}
.cart-footer {
  position: fixed;
  left: 50%;
  transform: translateX(-50%);
  bottom: calc(94px + env(safe-area-inset-bottom));
  z-index: 90;
  width: calc(100% - 24px);
  max-width: 456px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--glass-space-3);
  padding: var(--glass-space-2) var(--glass-space-3);
  box-sizing: border-box;
  border-radius: var(--glass-radius-dock);
  background-color: var(--glass-regular-bg);
  background-image: var(--glass-specular), var(--glass-tex-lens);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow-dock), var(--glass-edge-highlight);
  -webkit-backdrop-filter: blur(var(--glass-blur-lg)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur-lg)) saturate(var(--glass-saturate));
}
.cart-summary { flex: 1; min-width: 0; padding: var(--glass-space-1) var(--glass-space-3); }
.cart-total-line { font-size: var(--glass-fs-base); color: var(--glass-text); }
.total { color: var(--glass-price); font-family: var(--glass-font-display); font-size: var(--glass-fs-lg); font-weight: 700; }
.sub { font-size: var(--glass-fs-xs); color: var(--glass-text-secondary); margin-top: var(--glass-space-1); }
.cart-checkout-btn { flex-shrink: 0; }
</style>
