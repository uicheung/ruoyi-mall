<template>
  <div class="pay-page">
    <div class="pay-card song-card">
      <div class="pay-title">待支付订单</div>
      <div class="pay-row"><span>订单号</span><span>{{ order.orderNo }}</span></div>
      <div class="pay-row"><span>订单金额</span><span class="pay-amount">¥{{ order.totalAmount }}</span></div>
      <div class="pay-row"><span>当前状态</span>
        <el-tag :type="statusMeta.type" size="small">{{ statusMeta.label }}</el-tag>
      </div>
    </div>

    <div class="pay-card switch-card song-card">
      <div>
        <div class="switch-title">模拟支付结果</div>
        <div class="switch-tip">切换开关设置本次支付结果，仅用于测试</div>
      </div>
      <el-switch
        v-model="successMode"
        active-text="成功"
        inactive-text="失败"
        :width="50"
      />
    </div>

    <el-button type="primary" class="pay-btn song-btn-primary" :loading="loading" @click="doPay">确认支付</el-button>
    <div class="pay-link" @click="$router.push('/m/order/' + orderId)">返回订单详情</div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMyOrder, payOrder } from '@/api/mall/order'
import { ORDER_STATUS } from './mall-constants'

const route = useRoute()
const router = useRouter()
const orderId = route.params.orderId
const order = ref({})
const successMode = ref(true)
const loading = ref(false)

const statusMeta = computed(() => ORDER_STATUS[order.value.status] || { label: String(order.value.status ?? ''), type: 'info' })

function load() {
  getMyOrder(orderId).then(res => { order.value = res || {} }).catch(() => {})
}

function doPay() {
  loading.value = true
  const mode = successMode.value ? 'SUCCESS' : 'FAIL'
  payOrder(orderId, mode).then(res => {
    const data = res.data || {}
    // 结果通过 sessionStorage 传递给结果页（含 success/status/msg）
    sessionStorage.setItem('mall-pay-result', JSON.stringify({
      success: !!data.success,
      status: data.status,
      msg: data.msg || (data.success ? '支付成功' : '支付失败')
    }))
    router.push('/m/pay-result/' + orderId)
  }).catch(() => { ElMessage.error('支付请求失败') })
    .finally(() => { loading.value = false })
}

onMounted(load)
</script>

<style scoped>
.pay-page { padding: 4px; }
.pay-card { background: var(--song-bg-paper); padding: 16px; border-radius: var(--song-radius-md); margin-bottom: 10px; }
.pay-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }
.pay-row { display: flex; justify-content: space-between; align-items: center; font-size: 13px; padding: 6px 0; }
.pay-amount { color: var(--song-ink-dai); font-size: 20px; font-weight: 700; }
.switch-card { display: flex; align-items: center; justify-content: space-between; }
.switch-title { font-size: 14px; font-weight: 600; }
.switch-tip { font-size: 11px; color: var(--song-ink-muted); margin-top: 4px; }
.pay-btn { width: 100%; }
.pay-link { text-align: center; font-size: 13px; color: var(--song-brand-celadon-deep); margin-top: 14px; cursor: pointer; }
</style>
