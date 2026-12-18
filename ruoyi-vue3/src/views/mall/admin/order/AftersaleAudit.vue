<template>
  <el-dialog title="售后审核" :model-value="modelValue" width="560px" append-to-body @update:model-value="v => emit('update:modelValue', v)">
    <div class="audit-info">
      <div class="audit-line">
        <span class="label">退款类型：</span>
        <el-tag :type="isReturnRefund ? 'primary' : 'warning'" size="small">
          {{ isReturnRefund ? '退货退款（退货+回库）' : '仅退款（不退货不回库）' }}
        </el-tag>
      </div>
      <div class="audit-line">
        <span class="label">退款状态：</span>
        <el-tag v-if="String(refundStatus ?? 0) === '1'" type="success" size="small">已退款</el-tag>
        <el-tag v-else-if="String(refundStatus ?? 0) === '2'" type="danger" size="small">退款失败</el-tag>
        <span v-else>未退款</span>
      </div>
      <div class="audit-line"><span class="label">售后单号：</span>{{ aftersale.aftersaleNo }}</div>
      <div class="audit-line"><span class="label">订单ID：</span>{{ aftersale.orderId }}</div>
      <div class="audit-line"><span class="label">会员ID：</span>{{ aftersale.memberId }}</div>
      <div class="audit-line"><span class="label">订单金额：</span>¥{{ order.totalAmount }}</div>
      <div v-for="it in order.items || []" :key="it.productId" class="audit-line">
        <span class="label">商品：</span>{{ it.productName }} × {{ it.quantity }}
      </div>
      <div v-if="isReturnRefund" class="audit-addr">
        <div class="addr-title">退货地址</div>
        <div class="audit-line"><span class="label">收货人：</span>{{ order.receiverName }}</div>
        <div class="audit-line"><span class="label">电话：</span>{{ order.receiverPhone }}</div>
        <div class="audit-line"><span class="label">地址：</span>{{ order.receiverAddress }}</div>
      </div>
      <div class="audit-reason">
        <div class="label">退款原因：</div>
        <div class="reason-box">{{ aftersale.reason }}</div>
      </div>
    </div>
    <template #footer>
      <el-button type="danger" :loading="acting === 'reject'" @click="doAudit('reject')">不同意</el-button>
      <el-button type="primary" :loading="acting === 'approve'" @click="doAudit('approve')">{{ isReturnRefund ? '同意退货退款' : '同意退款' }}</el-button>
      <el-button @click="emit('update:modelValue', false)">关 闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { approveAftersale, rejectAftersale } from '@/api/mall/aftersale'

const props = defineProps({
  modelValue: Boolean,
  aftersale: { type: Object, default: () => ({}) },
  order: { type: Object, default: () => ({}) }
})
const emit = defineEmits(['update:modelValue', 'done'])
const acting = ref('')

const isReturnRefund = computed(() => props.aftersale.type === 'RETURN_REFUND')
const refundStatus = computed(() => props.aftersale.refundStatus ?? '0')

function doAudit(action) {
  const approve = action === 'approve'
  let tip
  let title
  if (!approve) {
    tip = '确认不同意该售后申请？售后流程将结束，订单与库存不变。'
    title = '不同意售后'
  } else if (isReturnRefund.value) {
    tip = '确认同意退货退款？订单将转为已退货并回退库存，此操作不可撤销。'
    title = '同意退货退款'
  } else {
    tip = '确认同意仅退款？退款将原路返回，此操作不可撤销。'
    title = '同意退款'
  }
  ElMessageBox.confirm(tip, title, {
    type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消'
  }).then(() => {
    acting.value = action
    const req = approve ? approveAftersale(props.aftersale.aftersaleId) : rejectAftersale(props.aftersale.aftersaleId)
    req.then(() => {
      if (!approve) {
        ElMessage.success(isReturnRefund.value ? '订单已恢复为已完成' : '已不同意售后申请')
      } else {
        ElMessage.success(isReturnRefund.value ? '已同意退货，库存已回退' : '已同意仅退款，不涉及退货')
      }
      emit('update:modelValue', false)
      emit('done')
    }).catch(() => {})
      .finally(() => { acting.value = '' })
  }).catch(() => {})
}
</script>

<style scoped>
.audit-line { font-size: 13px; padding: 4px 0; }
.label { color: #909399; }
.audit-reason { margin-top: 12px; }
.reason-box { margin-top: 6px; padding: 10px; background: #f5f9f8; border-radius: 6px; font-size: 13px; line-height: 1.6; }
.audit-addr { margin-top: 12px; padding: 10px; background: #f5f9f8; border-radius: 6px; }
.addr-title { font-size: 13px; font-weight: 600; margin-bottom: 4px; }
</style>
