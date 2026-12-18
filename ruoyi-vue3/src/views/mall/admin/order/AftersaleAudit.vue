<template>
  <el-dialog title="退货审核" :model-value="modelValue" width="560px" append-to-body @update:model-value="v => emit('update:modelValue', v)">
    <div class="audit-info">
      <div class="audit-line"><span class="label">退货单号：</span>{{ aftersale.aftersaleNo }}</div>
      <div class="audit-line"><span class="label">订单ID：</span>{{ aftersale.orderId }}</div>
      <div class="audit-line"><span class="label">会员ID：</span>{{ aftersale.memberId }}</div>
      <div class="audit-line"><span class="label">订单金额：</span>¥{{ order.totalAmount }}</div>
      <div v-for="it in order.items || []" :key="it.productId" class="audit-line">
        <span class="label">商品：</span>{{ it.productName }} × {{ it.quantity }}
      </div>
      <div class="audit-reason">
        <div class="label">退货原因：</div>
        <div class="reason-box">{{ aftersale.reason }}</div>
      </div>
    </div>
    <template #footer>
      <el-button type="danger" :loading="acting === 'reject'" @click="doAudit('reject')">不同意</el-button>
      <el-button type="primary" :loading="acting === 'approve'" @click="doAudit('approve')">同意退货</el-button>
      <el-button @click="emit('update:modelValue', false)">关 闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { approveAftersale, rejectAftersale } from '@/api/mall/aftersale'

const props = defineProps({
  modelValue: Boolean,
  aftersale: { type: Object, default: () => ({}) },
  order: { type: Object, default: () => ({}) }
})
const emit = defineEmits(['update:modelValue', 'done'])
const acting = ref('')

function doAudit(action) {
  const approve = action === 'approve'
  const tip = approve
    ? '确认同意退货？订单将转为已退货并回退库存，此操作不可撤销。'
    : '确认不同意退货？售后流程将结束，订单与库存不变。'
  ElMessageBox.confirm(tip, approve ? '同意退货' : '不同意退货', {
    type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消'
  }).then(() => {
    acting.value = action
    const req = approve ? approveAftersale(props.aftersale.aftersaleId) : rejectAftersale(props.aftersale.aftersaleId)
    req.then(() => {
      ElMessage.success(approve ? '已同意退货，库存已回退' : '已不同意退货')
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
.reason-box { margin-top: 6px; padding: 10px; background: #f5f5f5; border-radius: 6px; font-size: 13px; line-height: 1.6; }
</style>
