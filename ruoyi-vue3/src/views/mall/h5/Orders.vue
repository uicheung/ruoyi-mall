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
      <div v-for="o in orders" :key="o.orderId" class="order-card glass-card" @click="goDetail(o)">
        <div class="order-head glass-readability-island">
          <span class="order-no">{{ o.orderNo }}</span>
          <el-tag :type="statusMeta(o.status).type" size="small">{{ statusMeta(o.status).label }}</el-tag>
        </div>
        <div v-for="it in o.items" :key="it.productId" class="order-item glass-readability-island">
          <el-image class="item-img" :src="it.image || defaultImg" fit="cover">
            <template #error><AquaImageEmpty text="暂无图片" /></template>
          </el-image>
          <span class="item-name">{{ it.productName }}</span>
          <span class="item-price">¥{{ it.price }} × {{ it.quantity }}</span>
        </div>
        <div class="order-foot glass-readability-island">
          <span class="order-amount">合计 ¥{{ o.totalAmount }}</span>
          <span v-if="o.createTime" class="order-time">{{ o.createTime }}</span>
        </div>
        <div class="order-ops" @click.stop>
          <el-button v-if="String(o.status) === '0'" type="primary" class="glass-btn-primary" @click="goPay(o)">去支付</el-button>
          <el-button v-if="isInReceiveWindow(o)" class="glass-btn-secondary" @click="handleReceive(o)">确认收货</el-button>
          <template v-if="o.afterSaleEligible === true">
            <el-button type="warning" class="glass-btn-secondary" @click="applyAftersale(o)">申请售后</el-button>
          </template>
          <template v-else-if="String(o.status) === '3'">
            <el-tooltip content="已超出收货后售后申请时限" placement="top">
              <span class="aftersale-disabled-wrap">
                <el-button class="glass-btn-secondary" disabled aria-disabled="true">申请售后</el-button>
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
.orders-page { padding: 0 0 4px; }

/* §3.7 Regular Glass 悬浮筛选胶囊条，top: 68px 避开浮动 Navbar */
.tabs {
  position: sticky;
  top: 68px;
  z-index: 20;
  display: flex;
  gap: var(--glass-space-2);
  overflow-x: auto;
  padding: var(--glass-space-2) var(--glass-space-3);
  margin: 0 calc(var(--glass-space-4) * -1) var(--glass-space-3);
  border-radius: var(--glass-radius-pill);
  background-color: var(--glass-regular-bg);
  background-image: var(--glass-specular), var(--glass-tex-lens);
  -webkit-backdrop-filter: blur(var(--glass-blur-lg)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur-lg)) saturate(var(--glass-saturate));
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow-md), var(--glass-edge-highlight);
  scrollbar-width: none;
  -webkit-mask-image: linear-gradient(90deg, transparent, #000 8px, #000 calc(100% - 8px), transparent);
  mask-image: linear-gradient(90deg, transparent, #000 8px, #000 calc(100% - 8px), transparent);
}
.tabs::-webkit-scrollbar { display: none; }
.tab {
  position: relative;
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
  font-size: var(--glass-fs-sm);
  height: 36px;
  padding: 0 var(--glass-space-4);
  border-radius: var(--glass-radius-pill);
  background: var(--glass-surface-solid);
  border: 1px solid var(--glass-border);
  color: var(--glass-text-secondary);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
  cursor: pointer;
  transition: transform var(--glass-duration-press) var(--glass-motion-spring),
              background-color var(--glass-duration-fast) var(--glass-ease),
              color var(--glass-duration-fast) var(--glass-ease);
}
/* 触控热区外扩至 ≥44px */
.tab::before { content: ''; position: absolute; inset: -4px -2px; }
.tab:active { transform: scale(0.96); }
.tab.active {
  background: var(--glass-tinted-deep-bg);
  background-image: var(--glass-specular);
  color: var(--glass-text-on-brand);
  border-color: var(--glass-border);
  box-shadow: var(--glass-edge-highlight);
}

.order-card {
  padding: var(--glass-space-3);
  margin-bottom: var(--glass-space-3);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.order-head,
.order-item,
.order-foot {
  padding: var(--glass-space-2) var(--glass-space-3);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.order-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: var(--glass-space-2); }
.order-no { font-size: var(--glass-fs-sm); color: var(--glass-text-muted); }
.order-item { display: flex; align-items: center; gap: var(--glass-space-2); font-size: var(--glass-fs-base); margin-bottom: var(--glass-space-1); }
.item-img { flex: none; width: 40px; height: 40px; border-radius: var(--glass-radius-sm); background: var(--glass-product-bg); overflow: hidden; -webkit-backdrop-filter: none; backdrop-filter: none; }
.item-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: var(--glass-text); }
.item-price { flex: none; color: var(--glass-price); font-family: var(--glass-font-display); font-weight: 700; }
.order-foot { display: flex; justify-content: space-between; align-items: center; margin-top: var(--glass-space-2); }
.order-amount { color: var(--glass-price); font-family: var(--glass-font-display); font-weight: 700; }
.order-time { font-size: var(--glass-fs-xs); color: var(--glass-text-muted); }
.order-ops { display: flex; flex-wrap: wrap; gap: var(--glass-space-2); justify-content: flex-end; margin-top: var(--glass-space-3); border-top: 1px solid var(--glass-border-strong); padding-top: var(--glass-space-3); }

.glass-btn-secondary {
  height: var(--glass-touch-min);
  min-height: var(--glass-touch-min);
  padding: 0 var(--glass-space-4);
  border-radius: var(--glass-radius-pill);
  background: var(--glass-surface-solid);
  border: 1px solid var(--glass-border-strong);
  color: var(--glass-brand-deep);
  font-size: var(--glass-fs-sm);
  font-weight: 600;
  box-shadow: var(--glass-edge-highlight);
}
.aftersale-disabled-wrap { display: inline-block; }
/* 禁用态实底高对比，文字不低于 4.5:1 */
.aftersale-disabled-wrap :deep(.el-button.is-disabled) {
  background: var(--glass-surface-solid);
  border-color: var(--glass-border-strong);
  color: var(--glass-text-muted);
  opacity: 1;
}
</style>
