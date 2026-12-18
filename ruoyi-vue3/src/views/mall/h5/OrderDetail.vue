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
          <span class="item-name">{{ it.productName }}</span>
          <span>¥{{ it.price }} × {{ it.quantity }}</span>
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
          <el-timeline-item v-if="order.payTime" :timestamp="order.payTime" placement="top" color="#67c23a">支付成功</el-timeline-item>
          <el-timeline-item v-if="order.deliverTime" :timestamp="order.deliverTime" placement="top" color="#409eff">商家发货</el-timeline-item>
          <el-timeline-item v-if="order.receiveTime" :timestamp="order.receiveTime" placement="top" color="#909399">确认收货</el-timeline-item>
        </el-timeline>
      </div>

      <div v-if="String(order.status) === '4' && aftersaleReason" class="od-reason">
        退货原因：{{ aftersaleReason }}
      </div>

      <div class="od-ops">
        <el-button v-if="String(order.status) === '0'" type="primary" @click="$router.push('/m/pay/' + order.orderId)">去支付</el-button>
        <el-button v-if="isInReceiveWindow(order)" @click="handleReceive">确认收货</el-button>
        <el-button v-if="isInReceiveWindow(order)" type="warning" @click="$router.push('/m/aftersale/apply/' + order.orderId)">申请退货</el-button>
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

const route = useRoute()
const router = useRouter()
const orderId = route.params.id
const loading = ref(true)
const order = ref({})
const aftersaleReason = ref('')

const statusMeta = computed(() => ORDER_STATUS[order.value.status] || { label: String(order.value.status ?? ''), type: 'info' })

function load() {
  loading.value = true
  getMyOrder(orderId).then(res => {
    order.value = res || {}
    if (String(order.value.status) === '4') {
      listMyAftersales({ orderId, pageNum: 1, pageSize: 10 }).then(r => {
        const rows = r.rows || []
        aftersaleReason.value = rows.length ? rows[0].reason : ''
      }).catch(() => {})
    }
  }).catch(() => {})
    .finally(() => { loading.value = false })
}

function handleReceive() {
  ElMessageBox.confirm('确认已收到货？确认后订单完成，不可再申请退货。', '提示', { type: 'warning' }).then(() => {
    confirmReceive(orderId).then(() => { ElMessage.success('确认收货成功'); load() }).catch(() => {})
  }).catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.od-page { padding: 4px; }
.od-head { display: flex; align-items: center; gap: 10px; background: #fff; padding: 14px; border-radius: 8px; }
.od-no { font-size: 12px; color: #999; }
.od-block { background: #fff; padding: 14px; border-radius: 8px; margin-top: 10px; }
.od-block-title { font-size: 14px; font-weight: 600; margin-bottom: 10px; }
.od-item { display: flex; justify-content: space-between; font-size: 13px; padding: 5px 0; }
.item-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.od-amount { text-align: right; margin-top: 10px; font-size: 13px; }
.od-amount span { color: #f56c6c; font-size: 18px; font-weight: 700; }
.od-line { font-size: 13px; color: #666; padding: 3px 0; }
.od-reason { background: #fef0f0; color: #f56c6c; padding: 10px; border-radius: 6px; margin-top: 10px; font-size: 13px; }
.od-ops { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 16px; }
</style>
