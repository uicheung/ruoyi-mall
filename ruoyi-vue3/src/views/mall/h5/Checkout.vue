<template>
  <div class="checkout-page">
    <div class="block address-block" @click="goAddress">
      <div class="block-title">收货地址 <span class="tip">点击选择或管理</span></div>
      <template v-if="selectedAddress">
        <div class="ck-line name-line">
          <span class="ck-name">{{ selectedAddress.receiverName }}</span>
          <span class="ck-phone">{{ maskPhone(selectedAddress.receiverPhone) }}</span>
          <el-tag v-if="isDefault(selectedAddress)" size="small" type="success">默认</el-tag>
        </div>
        <div class="ck-line ck-addr">{{ selectedAddress.receiverAddress }}</div>
      </template>
      <el-empty v-else description="暂无收货地址，请先新增" :image-size="60">
        <el-button type="primary" @click.stop="goAddAddress">新增地址</el-button>
      </el-empty>
      <div class="ck-ops" @click.stop>
        <el-button size="small" @click="goAddress">选择地址</el-button>
        <el-button size="small" @click="goAddAddress">管理/新增地址</el-button>
      </div>
    </div>

    <div class="block">
      <div class="block-title">商品清单 <span class="tip">下单不扣库存，支付成功才扣减</span></div>
      <el-empty v-if="!items.length" description="购物车中没有选中商品" :image-size="60" />
      <div v-for="item in items" :key="item.productId" class="item-row">
        <span class="item-name">{{ item.productName }}</span>
        <span>¥{{ item.price }} × {{ item.quantity }}</span>
      </div>
      <div class="amount">合计：<span>¥{{ total.toFixed(2) }}</span></div>
    </div>

    <el-button type="primary" class="submit-btn song-btn-primary" :loading="loading" :disabled="!items.length || !selectedAddress" @click="submit">提交订单</el-button>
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
    clearSelected()
    router.push('/m/pay/' + orderId)
  }).catch(() => {})
    .finally(() => { loading.value = false })
}

onMounted(() => {
  items.value = readCart().filter(i => i.selected)
  loadAddresses()
})
</script>

<style scoped>
.checkout-page { padding: 4px; }
.block { background: var(--song-bg-paper); background-image: var(--song-tex-paper); padding: 12px; border-radius: var(--song-radius-md); margin-bottom: 10px; }
.address-block { cursor: pointer; }
.block-title { font-size: 14px; font-weight: 600; margin-bottom: 10px; }
.tip { font-size: 11px; color: var(--song-warning); font-weight: normal; margin-left: 6px; }
.name-line { display: flex; align-items: center; gap: 8px; }
.ck-name { font-size: 14px; font-weight: 600; }
.ck-phone { font-size: 13px; color: var(--song-ink-soft); }
.ck-addr { font-size: 13px; color: var(--song-ink-soft); margin-top: 6px; }
.ck-ops { display: flex; gap: 8px; margin-top: 10px; border-top: 1px solid var(--song-divider); padding-top: 10px; }
.item-row { display: flex; justify-content: space-between; font-size: 13px; padding: 6px 0; }
.item-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.amount { text-align: right; margin-top: 10px; font-size: 14px; }
.amount span { color: var(--song-ink-dai); font-size: 18px; font-weight: 700; }
.submit-btn { width: 100%; margin-top: 6px; }
</style>
