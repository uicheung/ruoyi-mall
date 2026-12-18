<template>
  <div class="orders-page">
    <div class="tabs">
      <span
        v-for="t in statusTabs"
        :key="t.value"
        class="tab"
        :class="{ active: activeTab === t.value }"
        @click="switchTab(t.value)"
      >{{ t.label }}</span>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <el-empty v-else-if="!orders.length" description="暂无订单" />
    <div v-else class="order-list">
      <div v-for="o in orders" :key="o.orderId" class="order-card" @click="goDetail(o)">
        <div class="order-head">
          <span class="order-no">{{ o.orderNo }}</span>
          <el-tag :type="statusMeta(o.status).type" size="small">{{ statusMeta(o.status).label }}</el-tag>
        </div>
        <div v-for="it in o.items" :key="it.productId" class="order-item">
          <el-image class="item-img" :src="it.image || defaultImg" fit="cover">
            <template #error><AquaImageEmpty text="暂无图片" /></template>
          </el-image>
          <span class="item-name">{{ it.productName }}</span>
          <span class="item-price">¥{{ it.price }} × {{ it.quantity }}</span>
        </div>
        <div class="order-foot">
          <span class="order-amount">合计 ¥{{ o.totalAmount }}</span>
          <span v-if="o.createTime" class="order-time">{{ o.createTime }}</span>
        </div>
        <div class="order-ops" @click.stop>
          <el-button v-if="String(o.status) === '0'" type="primary" size="small" @click="goPay(o)">去支付</el-button>
          <el-button v-if="isInReceiveWindow(o)" size="small" @click="handleReceive(o)">确认收货</el-button>
          <template v-if="o.afterSaleEligible === true">
            <el-button type="warning" size="small" @click="applyAftersale(o)">申请售后</el-button>
          </template>
          <template v-else-if="String(o.status) === '3'">
            <el-tooltip content="已超出收货后售后申请时限" placement="top">
              <span class="aftersale-disabled-wrap">
                <el-button size="small" disabled aria-disabled="true">申请售后</el-button>
              </span>
            </el-tooltip>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { listMyOrders, confirmReceive } from '@/api/mall/order'
import { ORDER_STATUS, ORDER_STATUS_TABS, isInReceiveWindow } from './mall-constants'
import AquaImageEmpty from '@/components/AquaImageEmpty.vue'

const router = useRouter()
const loading = ref(false)
const activeTab = ref('')
const orders = ref([])
const statusTabs = ORDER_STATUS_TABS
const defaultImg = 'data:image/svg+xml;charset=UTF-8,%3Csvg xmlns="http://www.w3.org/2000/svg" width="100" height="100"%3E%3Crect width="100%25" height="100%25" fill="%23f0f0f0"/%3E%3C/svg%3E'

const statusMeta = (s) => ORDER_STATUS[s] || { label: String(s), type: 'info' }

function load() {
  loading.value = true
  const params = { pageNum: 1, pageSize: 50 }
  if (activeTab.value !== '') params.status = activeTab.value
  listMyOrders(params).then(res => { orders.value = res.rows || [] })
    .catch(() => ElMessage.error('订单加载失败'))
    .finally(() => { loading.value = false })
}

function switchTab(v) { activeTab.value = v; load() }
function goDetail(o) { router.push('/m/order/' + o.orderId) }
function goPay(o) { router.push('/m/pay/' + o.orderId) }
function applyAftersale(o) { router.push('/m/aftersale/apply/' + o.orderId) }

function handleReceive(o) {
  const hours = o.afterSaleWindowHours
  const windowTip = (hours != null && hours !== '') ? `收货后 ${hours} 小时内可申请售后` : '收货后可申请售后'
  ElMessageBox.confirm(`确认已收到货？确认后订单完成，${windowTip}。`, '提示', { type: 'warning' }).then(() => {
    confirmReceive(o.orderId).then(() => {
      ElMessage.success('确认收货成功')
      load()
    }).catch(() => {})
  }).catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.orders-page { padding: 4px; }
.tabs { display: flex; gap: 6px; overflow-x: auto; padding-bottom: 8px; }
.tab { white-space: nowrap; font-size: 13px; padding: 4px 10px; border-radius: var(--song-radius-sm); background: var(--song-bg-paper); color: var(--song-ink-soft); cursor: pointer; }
.tab.active { background: var(--song-ink-dai); color: var(--song-bg-paper); }
.order-card { background: var(--song-bg-paper); border-radius: var(--song-radius-md); padding: 12px; margin-bottom: 10px; }
.order-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.order-no { font-size: 12px; color: var(--song-ink-muted); }
.order-item { display: flex; align-items: center; gap: 8px; font-size: 13px; padding: 4px 0; }
.item-img { flex: none; width: 40px; height: 40px; border-radius: var(--song-radius-sm); background: var(--song-bg-paper); overflow: hidden; }
.item-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.item-price { flex: none; color: var(--song-ink-soft); }
.order-foot { display: flex; justify-content: space-between; align-items: center; margin-top: 8px; }
.order-amount { color: var(--song-ink-dai); font-weight: 700; }
.order-time { font-size: 11px; color: var(--song-ink-muted); }
.order-ops { display: flex; gap: 8px; justify-content: flex-end; margin-top: 10px; border-top: 1px solid var(--song-divider); padding-top: 10px; }
.aftersale-disabled-wrap { display: inline-block; }
.aftersale-disabled-wrap :deep(.el-button.is-disabled) { color: var(--song-ink-muted); opacity: 0.7; }
</style>
