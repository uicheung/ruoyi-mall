<template>
  <div class="od-page">
    <el-skeleton v-if="loading" :rows="8" animated />
    <template v-else-if="order.orderId">
      <div class="od-head">
        <el-tag :type="statusMeta.type" size="small">{{ statusMeta.label }}</el-tag>
        <span class="od-no">{{ order.orderNo }}</span>
      </div>

      <div class="od-block">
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

      <div class="od-block">
        <div class="od-block-title">收货信息</div>
        <div class="od-line">收货人：{{ order.receiverName }}</div>
        <div class="od-line">手机号：{{ order.receiverPhone }}</div>
        <div class="od-line">地址：{{ order.receiverAddress }}</div>
      </div>

      <div class="od-block">
        <div class="od-block-title">订单进度</div>
        <el-timeline>
          <el-timeline-item :timestamp="order.createTime" placement="top">下单</el-timeline-item>
          <el-timeline-item v-if="order.payTime" :timestamp="order.payTime" placement="top" color="var(--song-success)">支付成功</el-timeline-item>
          <el-timeline-item v-if="order.deliverTime" :timestamp="order.deliverTime" placement="top" color="var(--song-brand-celadon-deep)">商家发货</el-timeline-item>
          <el-timeline-item v-if="order.receiveTime" :timestamp="order.receiveTime" placement="top" color="var(--song-ink-muted)">确认收货</el-timeline-item>
        </el-timeline>
      </div>

      <div v-if="aftersaleReason" class="od-reason">
        退款原因：{{ aftersaleReason }}
      </div>

      <div v-if="String(refundStatus ?? 0) === '1'" class="od-refund-result">
        <el-tag type="success" size="small">已退款</el-tag>
        <span>退款已原路返回</span>
      </div>
      <div v-else-if="String(refundStatus ?? 0) === '2'" class="od-refund-result">
        <el-tag type="danger" size="small">退款失败</el-tag>
      </div>

      <div class="od-ops">
        <el-button v-if="String(order.status) === '0'" type="primary" @click="$router.push('/m/pay/' + order.orderId)">去支付</el-button>
        <el-button v-if="isInReceiveWindow(order)" @click="handleReceive">确认收货</el-button>
        <template v-if="order.afterSaleEligible === true">
          <el-button type="warning" @click="$router.push('/m/aftersale/apply/' + order.orderId)">申请售后</el-button>
        </template>
        <template v-else-if="String(order.status) === '3'">
          <el-tooltip content="已超出收货后售后申请时限" placement="top">
            <span class="aftersale-disabled-wrap">
              <el-button disabled aria-disabled="true">申请售后</el-button>
            </span>
          </el-tooltip>
        </template>
        <el-button @click="$router.push('/m/orders')">返回订单列表</el-button>
      </div>
    </template>
    <el-empty v-else description="订单不存在">
      <el-button type="primary" @click="$router.push('/m/orders')">返回订单列表</el-button>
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
.od-page { padding: 4px; }
.od-head { display: flex; align-items: center; gap: 10px; background: var(--song-bg-paper); padding: 14px; border-radius: var(--song-radius-md); }
.od-no { font-size: 12px; color: var(--song-ink-muted); }
.od-block { background: var(--song-bg-paper); padding: 14px; border-radius: var(--song-radius-md); margin-top: 10px; }
.od-block-title { font-size: 14px; font-weight: 600; margin-bottom: 10px; }
.od-item { display: flex; align-items: center; gap: 8px; font-size: 13px; padding: 5px 0; }
.od-item-img { flex: none; width: 44px; height: 44px; border-radius: var(--song-radius-sm); background: var(--song-bg-paper); overflow: hidden; }
.item-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.item-price { flex: none; color: var(--song-ink-soft); }
.od-amount { text-align: right; margin-top: 10px; font-size: 13px; }
.od-amount span { color: var(--song-ink-dai); font-size: 18px; font-weight: 700; }
.od-line { font-size: 13px; color: var(--song-ink-soft); padding: 3px 0; }
.od-reason { background: var(--song-danger-soft); color: var(--song-danger); padding: 10px; border-radius: var(--song-radius-md); margin-top: 10px; font-size: 13px; }
.od-refund-result { display: flex; align-items: center; gap: 8px; background: var(--song-bg-paper); padding: 10px; border-radius: var(--song-radius-md); margin-top: 10px; font-size: 13px; color: var(--song-ink-soft); }
.od-ops { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 16px; }
.aftersale-disabled-wrap { display: inline-block; }
.aftersale-disabled-wrap :deep(.el-button.is-disabled) { color: var(--song-ink-muted); opacity: 0.7; }
</style>
