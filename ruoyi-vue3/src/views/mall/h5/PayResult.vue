<template>
  <div class="result-page">
    <div class="result-icon" :class="{ success: result.success, fail: !result.success }">
      <el-icon :size="46"><component :is="result.success ? CircleCheckFilled : CircleCloseFilled" /></el-icon>
    </div>
    <div class="result-title">{{ result.success ? '支付成功' : '支付失败' }}</div>
    <div class="result-msg">{{ result.msg }}</div>
    <div v-if="!result.success && isStockShort" class="stock-alert">库存不足，订单已回滚，库存无变动，可重新支付。</div>
    <div class="result-status">订单状态：{{ statusMeta.label }}</div>

    <div class="result-actions">
      <el-button type="primary" @click="$router.push('/m/order/' + orderId)">查看订单</el-button>
      <el-button v-if="!result.success" @click="$router.push('/m/pay/' + orderId)">重新支付</el-button>
      <el-button @click="$router.push('/m/home')">返回首页</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { CircleCheckFilled, CircleCloseFilled } from '@element-plus/icons-vue'
import { getMyOrder } from '@/api/mall/order'
import { ORDER_STATUS } from './mall-constants'

const route = useRoute()
const orderId = route.params.orderId
const result = ref({ success: false, status: '6', msg: '支付失败' })
const order = ref({})

const isStockShort = computed(() => (result.value.msg || '').includes('库存'))
const statusMeta = computed(() => ORDER_STATUS[result.value.status ?? order.value.status] || { label: String(result.value.status ?? order.value.status ?? '') })

onMounted(() => {
  let fromSession = false
  try {
    const raw = sessionStorage.getItem('mall-pay-result')
    if (raw) {
      result.value = JSON.parse(raw)
      fromSession = true
    }
    sessionStorage.removeItem('mall-pay-result')
  } catch (e) { /* ignore */ }
  // 无会话结果时按订单状态兜底
  if (!fromSession) {
    getMyOrder(orderId).then(res => {
      order.value = res || {}
      const st = String(order.value.status)
      result.value = { success: st === '1' || st === '2', status: st, msg: st === '1' ? '支付成功' : '订单当前状态：' + (ORDER_STATUS[st]?.label || st) }
    }).catch(() => {})
  }
})
</script>

<style scoped>
.result-page { text-align: center; padding: 50px 10px; }
.result-icon { margin-bottom: 12px; }
.result-icon.success { color: #67c23a; }
.result-icon.fail { color: #f56c6c; }
.result-title { font-size: 20px; font-weight: 600; }
.result-msg { color: #666; font-size: 14px; margin-top: 8px; }
.stock-alert { color: #f56c6c; background: #fef0f0; padding: 10px; border-radius: 6px; margin-top: 12px; font-size: 13px; }
.result-status { color: #999; font-size: 13px; margin-top: 12px; }
.result-actions { margin-top: 30px; display: flex; flex-direction: column; gap: 10px; max-width: 260px; margin-left: auto; margin-right: auto; }
</style>
