<template>
  <div class="as-page">
    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else-if="canApply">
      <div class="as-block glass-card">
        <div class="as-island glass-readability-island">
          <div class="as-block-title">申请售后的订单</div>
          <div class="as-line">订单号：{{ order.orderNo }}</div>
          <div v-for="it in order.items || []" :key="it.productId" class="as-line">
            {{ it.productName }} × {{ it.quantity }}
          </div>
          <div class="as-line">订单金额：¥{{ order.totalAmount }}</div>
        </div>
      </div>

      <div class="as-block glass-card">
        <div class="as-island glass-readability-island">
          <div class="as-block-title">退款类型 <span class="req">*必填</span></div>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="0">
            <el-form-item prop="type" label="退款类型" class="type-item">
              <el-radio-group v-model="form.type" class="glass-segmented">
                <el-radio value="ONLY_REFUND" class="glass-segment">仅退款</el-radio>
                <el-radio value="RETURN_REFUND" class="glass-segment">退货退款</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item prop="reason" class="reason-item">
              <div class="as-block-title reason-title">退款原因 <span class="req">*必填</span></div>
              <el-input v-model="form.reason" type="textarea" :rows="5" maxlength="500" show-word-limit placeholder="请填写退款原因" />
            </el-form-item>
          </el-form>
          <div v-if="form.type === 'RETURN_REFUND'" class="as-return-tip">审核通过后需将商品寄回，请保持商品完好。</div>
        </div>
      </div>

      <el-button type="primary" class="as-submit glass-btn-primary" :loading="submitting" :disabled="submitting" @click="submit">{{ submitText }}</el-button>
    </template>
    <el-empty v-else :description="tip">
      <el-button type="primary" class="glass-btn-primary" @click="$router.push('/m/order/' + orderId)">返回订单详情</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMyOrder } from '@/api/mall/order'
import { createAftersale } from '@/api/mall/aftersale'

const route = useRoute()
const router = useRouter()
const orderId = route.params.orderId
const loading = ref(true)
const order = ref({})
const canApply = ref(false)
const tip = ref('该订单当前状态不支持申请售后')
const submitting = ref(false)
const formRef = ref()
const form = ref({ type: '', reason: '' })

const rules = {
  type: [
    { required: true, message: '请选择退款类型', trigger: 'change' }
  ],
  reason: [
    { required: true, message: '请填写退款原因', trigger: 'blur' },
    { min: 1, max: 500, message: '退款原因长度 1~500', trigger: 'blur' }
  ]
}

const submitText = computed(() => {
  if (form.value.type === 'ONLY_REFUND') return '提交退款申请'
  if (form.value.type === 'RETURN_REFUND') return '提交退货退款申请'
  return '提交申请'
})

function load() {
  loading.value = true
  getMyOrder(orderId).then(res => {
    order.value = res || {}
    // 口径以 OrderVO.afterSaleEligible 为准，后端已综合 status=3、窗口内、无未删除售后单
    if (order.value.afterSaleEligible === true) {
      canApply.value = true
    } else {
      canApply.value = false
      tip.value = buildUnavailableTip(order.value)
    }
  }).catch(() => { tip.value = '订单加载失败' })
    .finally(() => { loading.value = false })
}

function buildUnavailableTip(o) {
  // 状态非已完成
  if (String(o.status) !== '3') return '该订单当前状态不支持申请售后'
  // 超窗：小时数取自后端下发，禁止硬编码
  const hours = o.afterSaleWindowHours
  if (o.receiveTime && hours != null && hours !== '') {
    return `已超出收货后 ${hours} 小时申请时限，无法发起售后`
  }
  return '已超出收货后售后申请时限，无法发起售后'
}

function submit() {
  formRef.value.validate(valid => {
    if (!valid) return
    submitting.value = true
    createAftersale({ orderId: Number(orderId), type: form.value.type, reason: form.value.reason.trim() })
      .then(() => {
        ElMessage.success(form.value.type === 'ONLY_REFUND'
          ? '退款申请已提交，等待商家审核'
          : '退货退款申请已提交，等待商家审核')
        router.push('/m/order/' + orderId)
      })
      .catch(() => {})
      .finally(() => { submitting.value = false })
  })
}

onMounted(load)
</script>

<style scoped>
.as-page { padding: 0 0 4px; }
.as-block { padding: var(--glass-space-3); margin-bottom: var(--glass-space-3); -webkit-backdrop-filter: none; backdrop-filter: none; }
.as-island { padding: var(--glass-space-4); -webkit-backdrop-filter: none; backdrop-filter: none; }
.as-block-title { font-size: var(--glass-fs-base); font-weight: 600; margin-bottom: var(--glass-space-3); color: var(--glass-text); font-family: var(--glass-font-display); }
.req { color: var(--glass-danger); font-size: var(--glass-fs-sm); font-weight: normal; }
.as-line { font-size: var(--glass-fs-base); color: var(--glass-text-secondary); padding: var(--glass-space-1) 0; }

.as-submit { width: 100%; margin-top: var(--glass-space-2); }
.type-item :deep(.el-form-item__label) { display: none; }

/* §3.7 玻璃分段胶囊，每项热区 ≥44px，枚举值 ONLY_REFUND / RETURN_REFUND 不变 */
.glass-segmented {
  display: flex;
  width: 100%;
  gap: var(--glass-space-2);
  padding: var(--glass-space-1);
  border-radius: var(--glass-radius-pill);
  background: var(--glass-regular-bg);
  background-image: var(--glass-specular);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-edge-highlight);
  box-sizing: border-box;
}
.glass-segment {
  flex: 1;
  margin: 0 !important;
  min-height: var(--glass-touch-min);
  height: var(--glass-touch-min);
  display: inline-flex !important;
  align-items: center;
  justify-content: center;
  padding: 0 var(--glass-space-3);
  border-radius: var(--glass-radius-pill);
  background: var(--glass-surface-solid);
  border: 1px solid var(--glass-border-strong);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
  transition: transform var(--glass-duration-press) var(--glass-motion-spring),
              background-color var(--glass-duration-fast) var(--glass-ease),
              color var(--glass-duration-fast) var(--glass-ease);
}
.glass-segment:active { transform: scale(0.96); }
.glass-segment :deep(.el-radio__input) { display: none; }
.glass-segment :deep(.el-radio__label) { padding-left: 0; color: var(--glass-text-secondary); font-size: var(--glass-fs-base); font-weight: 600; }
.glass-segment.is-checked {
  background: var(--glass-tinted-deep-bg);
  background-image: var(--glass-specular);
  border-color: var(--glass-border);
  box-shadow: var(--glass-edge-highlight);
}
.glass-segment.is-checked :deep(.el-radio__label) { color: var(--glass-text-on-brand); }

.reason-item { margin-bottom: 0; }
.reason-title { margin-bottom: var(--glass-space-2); }
.as-return-tip {
  font-size: var(--glass-fs-sm);
  color: var(--glass-text-secondary);
  background: var(--glass-tag-neutral-bg);
  border: 1px solid var(--glass-border-strong);
  padding: var(--glass-space-3);
  border-radius: var(--glass-radius-sm);
  margin-top: var(--glass-space-3);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
</style>
