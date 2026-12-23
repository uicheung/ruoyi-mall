<template>
  <div class="checkout-page">
    <div class="block address-block glass-card" @click="goAddress">
      <div class="block-title">收货地址 <span class="tip">点击选择或管理</span></div>
      <div class="ck-body glass-readability-island">
        <template v-if="selectedAddress">
          <div class="ck-line name-line">
            <span class="ck-name">{{ selectedAddress.receiverName }}</span>
            <span class="ck-phone">{{ maskPhone(selectedAddress.receiverPhone) }}</span>
            <el-tag v-if="isDefault(selectedAddress)" size="small" type="success">默认</el-tag>
          </div>
          <div class="ck-line ck-addr">{{ selectedAddress.receiverAddress }}</div>
        </template>
        <el-empty v-else description="暂无收货地址，请先新增" :image-size="60">
          <el-button type="primary" class="glass-btn-primary" @click.stop="goAddAddress">新增地址</el-button>
        </el-empty>
        <div class="ck-ops" @click.stop>
          <el-button class="glass-btn-secondary" @click="goAddress">选择地址</el-button>
          <el-button class="glass-btn-secondary" @click="goAddAddress">管理/新增地址</el-button>
        </div>
      </div>
    </div>

    <div class="block glass-card">
      <div class="block-title">商品清单 <span class="tip">下单不扣库存，支付成功才扣减</span></div>
      <div class="ck-body glass-readability-island">
        <el-empty v-if="!items.length" description="购物车中没有选中商品" :image-size="60" />
        <div v-for="item in items" :key="item.productId" class="item-row">
          <span class="item-name">{{ item.productName }}</span>
          <span>¥{{ item.price }} × {{ item.quantity }}</span>
        </div>
        <div class="amount">合计：<span>¥{{ total.toFixed(2) }}</span></div>
      </div>
    </div>

    <el-button type="primary" class="submit-btn glass-btn-primary" :loading="loading" :disabled="!items.length || !selectedAddress" @click="submit">提交订单</el-button>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createOrder } from '@/api/mall/order'
import { listMyAddresses } from '@/api/mall/address'
import { readCart, clearSelected } from './cart-helper'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const items = ref([])
const addresses = ref([])
const selectedAddress = ref(null)

const total = computed(() => items.value.reduce((s, i) => s + Number(i.price || 0) * Number(i.quantity || 0), 0))

function isDefault(a) {
  return a.isDefault === true || a.isDefault === 1
}

function maskPhone(p) {
  if (!p) return ''
  return String(p).replace(/(\d{3})\d{4}(\d{4})/, '$1****$2')
}

function loadAddresses() {
  listMyAddresses().then(res => {
    addresses.value = res.data || res.rows || []
    // 优先选中结算页返回的 addressId；否则默认选中 isDefault 那条
    const fromQuery = Number(route.query.addressId)
    const picked = addresses.value.find(a => Number(a.addressId) === fromQuery)
      || addresses.value.find(a => isDefault(a))
    selectedAddress.value = picked || null
  }).catch(() => ElMessage.error('地址加载失败'))
}

function goAddress() {
  router.push({ path: '/m/address', query: { mode: 'select' } })
}

function goAddAddress() {
  router.push({ path: '/m/address/edit', query: { mode: 'select' } })
}

function submit() {
  if (!selectedAddress.value) {
    ElMessage.warning('请先选择收货地址')
    return
  }
  loading.value = true
  createOrder({
    items: items.value.map(i => ({ productId: i.productId, quantity: Number(i.quantity) })),
    addressId: Number(selectedAddress.value.addressId)
  }).then(res => {
    ElMessage.success('下单成功，请完成支付')
    const orderId = (res.data && res.data.orderId) || res.orderId
    return clearSelected().then(() => router.push('/m/pay/' + orderId))
  }).catch(() => {})
    .finally(() => { loading.value = false })
}

onMounted(() => {
  readCart().then(list => {
    items.value = list.filter(i => i.selected)
    loadAddresses()
  }).catch(() => {
    ElMessage.error('购物车加载失败')
    loadAddresses()
  })
})
</script>

<style scoped>
.checkout-page { padding: var(--glass-space-1); }
.block { padding: var(--glass-space-3); margin-bottom: var(--glass-space-3); }
.address-block { cursor: pointer; }
.ck-body { padding: var(--glass-space-3); }
.block-title { font-size: var(--glass-fs-base); font-weight: 600; margin-bottom: var(--glass-space-2); color: var(--glass-text); }
.tip { font-size: var(--glass-fs-xs); color: var(--glass-warning); font-weight: normal; margin-left: var(--glass-space-2); }
.name-line { display: flex; align-items: center; gap: var(--glass-space-2); }
.ck-name { font-size: var(--glass-fs-base); font-weight: 600; color: var(--glass-text); }
.ck-phone { font-size: var(--glass-fs-base); color: var(--glass-text-secondary); }
.ck-addr { font-size: var(--glass-fs-base); color: var(--glass-text-secondary); margin-top: var(--glass-space-2); line-height: var(--glass-lh-base); }
.ck-ops { display: flex; gap: var(--glass-space-2); margin-top: var(--glass-space-3); border-top: 1px solid var(--glass-border-strong); padding-top: var(--glass-space-3); }
.glass-btn-secondary {
  height: var(--glass-touch-min);
  min-height: var(--glass-touch-min);
  padding: 0 var(--glass-space-4);
  border-radius: var(--glass-radius-pill);
  background: var(--glass-surface-solid-strong);
  border: 1px solid var(--glass-border-strong);
  color: var(--glass-brand-deep);
  font-size: var(--glass-fs-base);
}
.item-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--glass-space-3);
  font-size: var(--glass-fs-base);
  color: var(--glass-text);
  padding: var(--glass-space-2) 0;
  border-bottom: 1px solid var(--glass-border-strong);
}
.item-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.amount { text-align: right; margin-top: var(--glass-space-3); font-size: var(--glass-fs-base); color: var(--glass-text); }
.amount span { color: var(--glass-price); font-family: var(--glass-font-display); font-size: var(--glass-fs-lg); font-weight: 700; }
.submit-btn { width: 100%; margin-top: var(--glass-space-2); background-image: var(--glass-specular), var(--glass-tex-sheen); background-size: 100% 100%, 220% 100%; background-position: 0 0, 120% 0; }
.submit-btn:active { background-position: 0 0, -120% 0; }
.submit-btn.is-disabled { opacity: 0.45; filter: grayscale(0.2); box-shadow: none; }
</style>
