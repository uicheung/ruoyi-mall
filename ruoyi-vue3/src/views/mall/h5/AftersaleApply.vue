<template>
  <div class="as-page">
    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else-if="canApply">
      <div class="as-block">
        <div class="as-block-title">申请退货的订单</div>
        <div class="as-line">订单号：{{ order.orderNo }}</div>
        <div v-for="it in order.items || []" :key="it.productId" class="as-line">
          {{ it.productName }} × {{ it.quantity }}
        </div>
        <div class="as-line">订单金额：¥{{ order.totalAmount }}</div>
      </div>

      <div class="as-block">
        <div class="as-block-title">退货原因 <span class="req">*必填</span></div>
        <el-form ref="formRef" :model="form" :rules="rules" label-width="0">
          <el-form-item prop="reason">
            <el-input v-model="form.reason" type="textarea" :rows="5" maxlength="500" show-word-limit placeholder="请填写退货原因" />
          </el-form-item>
        </el-form>
      </div>

      <el-button type="primary" class="as-submit" :loading="submitting" @click="submit">提交申请</el-button>
      <div class="as-tip">售后仅支持退货退款，提交后由商家审核。</div>
    </template>
    <el-empty v-else :description="tip">
      <el-button type="primary" @click="$router.push('/m/order/' + orderId)">返回订单详情</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMyOrder } from '@/api/mall/order'
import { createAftersale } from '@/api/mall/aftersale'
import { isInReceiveWindow } from './mall-constants'

const route = useRoute()
const router = useRouter()
const orderId = route.params.orderId
const loading = ref(true)
const order = ref({})
const canApply = ref(false)
const tip = ref('该订单不可退货')
const submitting = ref(false)
const formRef = ref()
const form = ref({ reason: '' })

const rules = {
  reason: [
    { required: true, message: '请填写退货原因', trigger: 'blur' },
    { min: 1, max: 500, message: '退货原因长度 1~500', trigger: 'blur' }
  ]
}

function load() {
  loading.value = true
  getMyOrder(orderId).then(res => {
    order.value = res || {}
    if (isInReceiveWindow(order.value)) {
      canApply.value = true
    } else {
      tip.value = '该订单已超出收货窗口或状态不允许退货'
    }
  }).catch(() => { tip.value = '订单加载失败' })
    .finally(() => { loading.value = false })
}

function submit() {
  formRef.value.validate(valid => {
    if (!valid) return
    submitting.value = true
    createAftersale({ orderId: Number(orderId), reason: form.value.reason.trim() })
      .then(() => {
        ElMessage.success('退货申请已提交，等待商家审核')
        router.push('/m/order/' + orderId)
      })
      .catch(() => {})
      .finally(() => { submitting.value = false })
  })
}

onMounted(load)
</script>

<style scoped>
.as-page { padding: 4px; }
.as-block { background: #fff; padding: 14px; border-radius: 8px; margin-bottom: 10px; }
.as-block-title { font-size: 14px; font-weight: 600; margin-bottom: 10px; }
.req { color: #f56c6c; font-size: 12px; font-weight: normal; }
.as-line { font-size: 13px; color: #666; padding: 3px 0; }
.as-submit { width: 100%; }
.as-tip { text-align: center; font-size: 12px; color: #999; margin-top: 10px; }
</style>
