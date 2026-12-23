<template>
  <div class="result-page">
    <div class="result-card glass-card">
      <div class="result-icon" :class="{ success: result.success, fail: !result.success }">
        <el-icon :size="46"><component :is="result.success ? CircleCheckFilled : CircleCloseFilled" /></el-icon>
      </div>
      <div class="result-title">{{ result.success ? '支付成功' : '支付失败' }}</div>
      <div class="result-msg">{{ result.msg }}</div>
      <div v-if="!result.success && isStockShort" class="stock-alert">库存不足，订单已回滚，库存无变动，可重新支付。</div>
      <div class="result-status">订单状态：{{ statusMeta.label }}</div>
    </div>

    <div class="result-actions">
      <el-button type="primary" class="glass-btn-primary" @click="$router.push('/m/order/' + orderId)">查看订单</el-button>
      <el-button v-if="!result.success" class="glass-btn-secondary" @click="$router.push('/m/pay/' + orderId)">重新支付</el-button>
      <el-button class="glass-btn-secondary" @click="$router.push('/m/home')">返回首页</el-button>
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
.result-page { text-align: center; padding: var(--glass-space-6) var(--glass-space-3); }
.result-card { padding: var(--glass-space-6) var(--glass-space-4); }
.result-icon {
  width: 80px;
  height: 80px;
  margin: 0 auto var(--glass-space-4);
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background-color: var(--glass-tinted-bg);
  background-image: var(--glass-specular);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-edge-highlight);
}
.result-icon.success { color: var(--glass-success); }
.result-icon.fail { color: var(--glass-danger); }
.result-title {
  font-family: var(--glass-font-display);
  font-size: var(--glass-fs-2xl);
  font-weight: 700;
  line-height: var(--glass-lh-tight);
  color: var(--glass-text);
  background: var(--glass-surface-solid-strong);
  border-radius: var(--glass-radius-sm);
  padding: var(--glass-space-2) var(--glass-space-4);
  display: inline-block;
}
.result-msg { color: var(--glass-text-secondary); font-size: var(--glass-fs-base); margin-top: var(--glass-space-3); }
.stock-alert {
  color: var(--glass-danger);
  background: var(--glass-danger-bg);
  border: 1px solid var(--glass-danger);
  padding: var(--glass-space-3);
  border-radius: var(--glass-radius-sm);
  margin-top: var(--glass-space-3);
  font-size: var(--glass-fs-base);
  font-weight: 600;
  line-height: var(--glass-lh-base);
}
.result-status { color: var(--glass-text-secondary); font-size: var(--glass-fs-base); margin-top: var(--glass-space-3); }
.result-actions { margin-top: var(--glass-space-6); display: flex; flex-direction: column; gap: var(--glass-space-3); max-width: 260px; margin-left: auto; margin-right: auto; }
.glass-btn-secondary {
  height: var(--glass-touch-min);
  min-height: var(--glass-touch-min);
  padding: 0 var(--glass-space-5);
  border-radius: var(--glass-radius-pill);
  background: var(--glass-surface-solid-strong);
  border: 1px solid var(--glass-border-strong);
  color: var(--glass-brand-deep);
  font-size: var(--glass-fs-md);
}
</style>
