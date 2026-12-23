<template>
  <div class="od-page">
    <el-skeleton v-if="loading" :rows="8" animated />
    <template v-else-if="order.orderId">
      <div class="od-head glass-card">
        <el-tag :type="statusMeta.type" size="small">{{ statusMeta.label }}</el-tag>
        <span class="od-no">{{ order.orderNo }}</span>
      </div>

      <div class="od-block glass-card">
        <div class="od-island glass-readability-island">
          <div v-for="it in order.items || []" :key="it.productId" class="od-item">
            <el-image class="od-item-img" :src="it.image || defaultImg" fit="cover">
              <template #error><AquaImageEmpty text="暂无图片" /></template>
            </el-image>
            <span class="item-name">{{ it.productName }}</span>
            <span class="item-price">¥{{ it.price }} × {{ it.quantity }}</span>
          </div>
          <div class="od-amount">
            实付：<span>¥{{ order.payAmount || order.totalAmount }}</span>
          </div>
        </div>
      </div>

      <div class="od-block glass-card">
        <div class="od-island glass-readability-island">
          <div class="od-block-title">收货信息</div>
          <div class="od-line">收货人：{{ order.receiverName }}</div>
          <div class="od-line">手机号：{{ order.receiverPhone }}</div>
          <div class="od-line">地址：{{ order.receiverAddress }}</div>
        </div>
      </div>

      <div class="od-block glass-card">
        <div class="od-island glass-readability-island">
          <div class="od-block-title">订单进度</div>
          <el-timeline class="od-timeline">
            <el-timeline-item :timestamp="order.createTime" placement="top" color="var(--glass-brand)">下单</el-timeline-item>
            <el-timeline-item v-if="order.payTime" :timestamp="order.payTime" placement="top" color="var(--glass-success)">支付成功</el-timeline-item>
            <el-timeline-item v-if="order.deliverTime" :timestamp="order.deliverTime" placement="top" color="var(--glass-brand)">商家发货</el-timeline-item>
            <el-timeline-item v-if="order.receiveTime" :timestamp="order.receiveTime" placement="top" color="var(--glass-text-muted)">确认收货</el-timeline-item>
          </el-timeline>
        </div>
      </div>

      <div v-if="aftersaleReason" class="od-reason">
        退款原因：{{ aftersaleReason }}
      </div>

      <div v-if="String(refundStatus ?? 0) === '1'" class="od-refund-result glass-readability-island">
        <el-tag type="success" size="small" class="od-refund-tag od-refund-tag--success">已退款</el-tag>
        <span>退款已原路返回</span>
      </div>
      <div v-else-if="String(refundStatus ?? 0) === '2'" class="od-refund-result glass-readability-island">
        <el-tag type="danger" size="small" class="od-refund-tag od-refund-tag--danger">退款失败</el-tag>
      </div>

      <div class="od-ops">
        <el-button v-if="String(order.status) === '0'" type="primary" class="glass-btn-primary" @click="$router.push('/m/pay/' + order.orderId)">去支付</el-button>
        <el-button v-if="isInReceiveWindow(order)" class="glass-btn-secondary" @click="handleReceive">确认收货</el-button>
        <template v-if="order.afterSaleEligible === true">
          <el-button type="warning" class="glass-btn-secondary" @click="$router.push('/m/aftersale/apply/' + order.orderId)">申请售后</el-button>
        </template>
        <template v-else-if="String(order.status) === '3'">
          <el-tooltip content="已超出收货后售后申请时限" placement="top">
            <span class="aftersale-disabled-wrap">
              <el-button class="glass-btn-secondary" disabled aria-disabled="true">申请售后</el-button>
            </span>
          </el-tooltip>
        </template>
        <el-button class="glass-btn-secondary" @click="$router.push('/m/orders')">返回订单列表</el-button>
      </div>
    </template>
    <el-empty v-else description="订单不存在">
      <el-button type="primary" class="glass-btn-primary" @click="$router.push('/m/orders')">返回订单列表</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { getMyOrder, confirmReceive } from '@/api/mall/order'
import { listMyAftersales } from '@/api/mall/aftersale'
import { ORDER_STATUS, isInReceiveWindow } from './mall-constants'
import AquaImageEmpty from '@/components/AquaImageEmpty.vue'

const route = useRoute()
const router = useRouter()
const orderId = route.params.id
const loading = ref(true)
const order = ref({})
const defaultImg = 'data:image/svg+xml;charset=UTF-8,%3Csvg xmlns="http://www.w3.org/2000/svg" width="100" height="100"%3E%3Crect width="100%25" height="100%25" fill="%23f0f0f0"/%3E%3C/svg%3E'
const aftersaleReason = ref('')
const refundStatus = ref(0)

const statusMeta = computed(() => ORDER_STATUS[order.value.status] || { label: String(order.value.status ?? ''), type: 'info' })

function load() {
  loading.value = true
  getMyOrder(orderId).then(res => {
    order.value = res || {}
    const s = String(order.value.status)
    if (s === '3' || s === '4' || s === '5') {
      listMyAftersales({ orderId, pageNum: 1, pageSize: 10 }).then(r => {
        const rows = r.rows || []
        if (rows.length) {
          aftersaleReason.value = rows[0].reason || ''
          refundStatus.value = rows[0].refundStatus ?? 0
        } else {
          aftersaleReason.value = ''
          refundStatus.value = 0
        }
      }).catch(() => {})
    }
  }).catch(() => {})
    .finally(() => { loading.value = false })
}

function handleReceive() {
  const hours = order.value.afterSaleWindowHours
  const windowTip = (hours != null && hours !== '') ? `收货后 ${hours} 小时内可申请售后` : '收货后可申请售后'
  ElMessageBox.confirm(`确认已收到货？确认后订单完成，${windowTip}。`, '提示', { type: 'warning' }).then(() => {
    confirmReceive(orderId).then(() => { ElMessage.success('确认收货成功'); load() }).catch(() => {})
  }).catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.od-page { padding: 0 0 4px; }
.od-head { display: flex; align-items: center; gap: var(--glass-space-3); padding: var(--glass-space-3) var(--glass-space-4); -webkit-backdrop-filter: none; backdrop-filter: none; }
.od-no { font-size: var(--glass-fs-sm); color: var(--glass-text-secondary); }
.od-block { padding: var(--glass-space-3); margin-top: var(--glass-space-3); -webkit-backdrop-filter: none; backdrop-filter: none; }
.od-island { padding: var(--glass-space-3); -webkit-backdrop-filter: none; backdrop-filter: none; }
.od-block-title { font-size: var(--glass-fs-base); font-weight: 600; margin-bottom: var(--glass-space-3); color: var(--glass-text); }
.od-item { display: flex; align-items: center; gap: var(--glass-space-2); font-size: var(--glass-fs-base); padding: var(--glass-space-1) 0; }
.od-item-img { flex: none; width: 44px; height: 44px; border-radius: var(--glass-radius-sm); background: var(--glass-product-bg); overflow: hidden; -webkit-backdrop-filter: none; backdrop-filter: none; }
.item-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: var(--glass-text); }
.item-price { flex: none; color: var(--glass-price); font-family: var(--glass-font-display); font-weight: 700; }
.od-amount { text-align: right; margin-top: var(--glass-space-3); font-size: var(--glass-fs-base); color: var(--glass-text-secondary); }
.od-amount span { color: var(--glass-price); font-size: var(--glass-fs-xl); font-weight: 700; font-family: var(--glass-font-display); }
.od-line { font-size: var(--glass-fs-base); color: var(--glass-text-secondary); padding: var(--glass-space-1) 0; }

/* §3.10 时间线节点：--glass-brand / --glass-success / --glass-text-muted + 2px 光环 */
.od-timeline :deep(.el-timeline-item__node) {
  border: 2px solid var(--glass-border);
  box-shadow: 0 0 0 3px var(--glass-tinted-bg);
}
.od-timeline :deep(.el-timeline-item__timestamp) { color: var(--glass-text-muted); font-size: var(--glass-fs-xs); }
.od-timeline :deep(.el-timeline-item__content) { color: var(--glass-text-secondary); font-size: var(--glass-fs-base); }

.od-reason { background: var(--glass-danger-bg); border: 1px solid var(--glass-border-strong); color: var(--glass-danger); padding: var(--glass-space-3); border-radius: var(--glass-radius-md); margin-top: var(--glass-space-3); font-size: var(--glass-fs-base); -webkit-backdrop-filter: none; backdrop-filter: none; }
.od-refund-result { display: flex; align-items: center; gap: var(--glass-space-2); padding: var(--glass-space-3); border-radius: var(--glass-radius-md); margin-top: var(--glass-space-3); font-size: var(--glass-fs-base); color: var(--glass-text-secondary); border: 1px solid var(--glass-border-strong); -webkit-backdrop-filter: none; backdrop-filter: none; }
.od-refund-tag { border-radius: var(--glass-radius-pill); border: 1px solid var(--glass-border); font-weight: 600; }
.od-refund-tag--success { background: var(--glass-tag-success-bg); color: var(--glass-success); }
.od-refund-tag--danger { background: var(--glass-danger-bg); color: var(--glass-danger); }

.od-ops { display: flex; flex-wrap: wrap; gap: var(--glass-space-2); margin-top: var(--glass-space-5); }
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
.aftersale-disabled-wrap :deep(.el-button.is-disabled) {
  background: var(--glass-surface-solid);
  border-color: var(--glass-border-strong);
  color: var(--glass-text-muted);
  opacity: 1;
}
</style>
