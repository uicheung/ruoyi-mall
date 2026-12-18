<template>
  <div class="detail-page">
    <el-skeleton v-if="loading" :rows="8" animated />
    <template v-else-if="product">
      <el-image class="detail-img" :src="product.image || defaultImg" fit="cover">
        <template #error><div class="img-err">暂无商品图片</div></template>
      </el-image>
      <div class="detail-name">{{ product.productName }}</div>
      <div v-if="product.subTitle" class="detail-sub">{{ product.subTitle }}</div>
      <div class="detail-price">¥{{ product.price }}</div>
      <div class="detail-stock">
        <el-tag v-if="stock > 0" type="success" size="small">剩余库存 {{ stock }}</el-tag>
        <el-tag v-else type="info" size="small">已售罄</el-tag>
      </div>
      <div class="detail-desc-title">商品描述</div>
      <div class="detail-desc">{{ product.description || '暂无描述' }}</div>

      <div class="detail-actions">
        <div class="qty-row">
          <span>数量</span>
          <el-input-number v-model="quantity" :min="1" :max="Math.max(stock, 1)" :disabled="stock === 0" size="small" />
        </div>
        <div class="btn-row">
          <el-button type="warning" :disabled="stock === 0" @click="addCart">加入购物车</el-button>
          <el-button type="primary" :disabled="stock === 0" @click="buyNow">立即购买</el-button>
        </div>
      </div>
    </template>
    <el-empty v-else description="商品不存在或已下架">
      <el-button type="primary" @click="$router.push('/m/home')">返回商城首页</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getAppProduct } from '@/api/mall/catalog'
import { addToCart } from './cart-helper'
import { getMemberToken } from '@/utils/memberAuth'

const route = useRoute()
const router = useRouter()
const product = ref(null)
const loading = ref(true)
const quantity = ref(1)
const defaultImg = 'data:image/svg+xml;charset=UTF-8,%3Csvg xmlns="http://www.w3.org/2000/svg" width="360" height="360"%3E%3Crect width="100%25" height="100%25" fill="%23f0f0f0"/%3E%3C/svg%3E'

const stock = computed(() => Number(product.value?.quantity || 0))

function load() {
  const id = route.params.id
  loading.value = true
  getAppProduct(id).then(res => {
    // 后端直接返回 ProductVO（非 AjaxResult 包装）
    product.value = res || null
  }).catch(() => { product.value = null })
    .finally(() => { loading.value = false })
}

function addCart() {
  if (!product.value) return
  addToCart(product.value, quantity.value)
  ElMessage.success('已加入购物车')
}

function buyNow() {
  if (!getMemberToken()) {
    router.push({ path: '/m/login', query: { redirect: '/m/checkout' } })
    return
  }
  addToCart(product.value, quantity.value)
  router.push('/m/checkout')
}

onMounted(load)
</script>

<style scoped>
.detail-page { padding: 4px; }
.detail-img { width: 100%; height: 260px; border-radius: 8px; }
.img-err { width: 100%; height: 260px; display: flex; align-items: center; justify-content: center; background: #f7f7f7; color: #bbb; }
.detail-name { font-size: 18px; font-weight: 600; margin-top: 12px; }
.detail-sub { font-size: 13px; color: #999; margin-top: 4px; }
.detail-price { color: #f56c6c; font-size: 24px; font-weight: 700; margin-top: 8px; }
.detail-stock { margin-top: 6px; }
.detail-desc-title { font-size: 14px; font-weight: 600; margin: 16px 0 6px; }
.detail-desc { font-size: 13px; color: #666; line-height: 1.6; background: #fff; padding: 10px; border-radius: 6px; }
.detail-actions { margin-top: 20px; background: #fff; padding: 12px; border-radius: 8px; }
.qty-row { display: flex; align-items: center; justify-content: space-between; }
.btn-row { display: flex; gap: 10px; margin-top: 14px; }
.btn-row .el-button { flex: 1; }
</style>
