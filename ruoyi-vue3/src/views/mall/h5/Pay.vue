<template>
  <div class="pay-page">
    <div class="pay-card glass-card">
      <div class="pay-title">待支付订单</div>
      <div class="pay-body glass-readability-island">
        <div class="pay-row"><span>订单号</span><span>{{ order.orderNo }}</span></div>
        <div class="pay-row"><span>订单金额</span><span class="pay-amount">¥{{ order.totalAmount }}</span></div>
        <div class="pay-row"><span>当前状态</span>
          <el-tag :type="statusMeta.type" size="small">{{ statusMeta.label }}</el-tag>
        </div>
      </div>
    </div>

    <div class="pay-card switch-card glass-card">
      <div class="switch-body glass-readability-island">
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

    <el-button type="primary" class="pay-btn glass-btn-primary" :loading="loading" @click="doPay">确认支付</el-button>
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
.pay-page { padding: var(--glass-space-1); }
.pay-card { padding: var(--glass-space-4); margin-bottom: var(--glass-space-3); }
.pay-title { font-size: var(--glass-fs-md); font-weight: 600; margin-bottom: var(--glass-space-3); color: var(--glass-text); }
.pay-body { padding: var(--glass-space-2) var(--glass-space-3); }
.pay-row { display: flex; justify-content: space-between; align-items: center; gap: var(--glass-space-3); font-size: var(--glass-fs-base); color: var(--glass-text-secondary); padding: var(--glass-space-2) 0; }
.pay-amount { color: var(--glass-price); font-family: var(--glass-font-display); font-size: var(--glass-fs-xl); font-weight: 700; }
.switch-card { display: flex; align-items: center; justify-content: space-between; gap: var(--glass-space-3); }
.switch-body { flex: 1; min-width: 0; padding: var(--glass-space-2) var(--glass-space-3); }
.switch-title { font-size: var(--glass-fs-base); font-weight: 600; color: var(--glass-text); }
.switch-tip { font-size: var(--glass-fs-xs); color: var(--glass-text-secondary); margin-top: var(--glass-space-1); }
.pay-btn { width: 100%; background-image: var(--glass-specular), var(--glass-tex-sheen); background-size: 100% 100%, 220% 100%; background-position: 0 0, 120% 0; }
.pay-btn:active { background-position: 0 0, -120% 0; }
.pay-link {
  min-height: var(--glass-touch-min);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--glass-fs-base);
  color: var(--glass-brand-deep);
  margin-top: var(--glass-space-3);
  cursor: pointer;
}
</style>
