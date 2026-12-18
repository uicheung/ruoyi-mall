<template>
  <div class="checkout-page">
    <div class="block">
      <div class="block-title">收货信息</div>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="70px">
        <el-form-item label="收货人" prop="receiverName">
          <el-input v-model="form.receiverName" placeholder="请输入收货人" />
        </el-form-item>
        <el-form-item label="手机号" prop="receiverPhone">
          <el-input v-model="form.receiverPhone" placeholder="请输入收货手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="地址" prop="receiverAddress">
          <el-input v-model="form.receiverAddress" type="textarea" :rows="2" placeholder="请输入详细收货地址" />
        </el-form-item>
      </el-form>
    </div>

    <div class="block">
      <div class="block-title">商品清单 <span class="tip">下单不扣库存，支付成功才扣减</span></div>
      <el-empty v-if="!items.length" description="购物车中没有选中商品" :image-size="60" />
      <div v-for="item in items" :key="item.productId" class="item-row">
        <span class="item-name">{{ item.productName }}</span>
        <span>¥{{ item.price }} × {{ item.quantity }}</span>
      </div>
      <div class="amount">合计：<span>¥{{ total.toFixed(2) }}</span></div>
    </div>

    <el-button type="primary" class="submit-btn" :loading="loading" :disabled="!items.length" @click="submit">提交订单</el-button>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createOrder } from '@/api/mall/order'
import { readCart, clearSelected } from './cart-helper'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = ref({ receiverName: '', receiverPhone: '', receiverAddress: '' })
const items = ref([])

const rules = {
  receiverName: [{ required: true, message: '请输入收货人', trigger: 'blur' }],
  receiverPhone: [
    { required: true, message: '请输入收货手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  receiverAddress: [{ required: true, message: '请输入收货地址', trigger: 'blur' }]
}

const total = computed(() => items.value.reduce((s, i) => s + Number(i.price || 0) * Number(i.quantity || 0), 0))

function submit() {
  formRef.value.validate(valid => {
    if (!valid) return
    loading.value = true
    createOrder({
      items: items.value.map(i => ({ productId: i.productId, quantity: Number(i.quantity) })),
      receiverName: form.value.receiverName,
      receiverPhone: form.value.receiverPhone,
      receiverAddress: form.value.receiverAddress
    }).then(res => {
      ElMessage.success('下单成功，请完成支付')
      const orderId = (res.data && res.data.orderId) || res.orderId
      clearSelected()
      router.push('/m/pay/' + orderId)
    }).catch(() => {})
      .finally(() => { loading.value = false })
  })
}

onMounted(() => { items.value = readCart().filter(i => i.selected) })
</script>

<style scoped>
.checkout-page { padding: 4px; }
.block { background: #fff; padding: 12px; border-radius: 8px; margin-bottom: 10px; }
.block-title { font-size: 14px; font-weight: 600; margin-bottom: 10px; }
.tip { font-size: 11px; color: #e6a23c; font-weight: normal; margin-left: 6px; }
.item-row { display: flex; justify-content: space-between; font-size: 13px; padding: 6px 0; }
.item-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.amount { text-align: right; margin-top: 10px; font-size: 14px; }
.amount span { color: #f56c6c; font-size: 18px; font-weight: 700; }
.submit-btn { width: 100%; margin-top: 6px; }
</style>
