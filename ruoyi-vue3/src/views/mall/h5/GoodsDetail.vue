<template>
  <div class="detail-page">
    <el-skeleton v-if="loading" :rows="8" animated />
    <template v-else-if="product">
      <!-- 冰透大图：浅冰蓝衬底 + 留白，突出商品本身 -->
      <div class="song-hero detail-hero">
        <el-image class="detail-img" :src="product.image || defaultImg" fit="contain">
          <template #error><AquaImageEmpty text="暂无图片" /></template>
        </el-image>
      </div>
      <div class="detail-name song-serif">{{ product.productName }}</div>
      <div v-if="product.subTitle" class="detail-sub">{{ product.subTitle }}</div>
      <div class="detail-price song-price">¥{{ product.price }}</div>
      <div class="detail-stock">
        <el-tag v-if="stock > 0" type="success" size="small">剩余库存 {{ stock }}</el-tag>
        <el-tag v-else type="info" size="small">已售罄</el-tag>
      </div>

      <!-- 商品参数：沿用现有 subTitle / description 字段承载，不新增后端字段 -->
      <div class="detail-desc-title song-title">商品参数</div>
      <div class="spec-list song-card">
        <div class="spec-row">
          <span class="spec-label song-serif">颜色 / 材质</span>
          <span class="spec-value">{{ product.subTitle || '—' }}</span>
        </div>
        <div class="spec-row">
          <span class="spec-label song-serif">规格 / 产地</span>
          <span class="spec-value">{{ product.description || '—' }}</span>
        </div>
      </div>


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
import AquaImageEmpty from '@/components/AquaImageEmpty.vue'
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
.detail-page { padding: var(--song-space-1); }
.detail-hero { padding: var(--song-space-4); }
.detail-img { width: 100%; height: 240px; object-fit: s; border-radius: var(--song-radius-sm); }
.detail-name { font-size: var(--song-fs-xl); color: var(--song-ink-dai); font-weight: 600; margin-top: var(--song-space-3); }
.detail-sub { font-size: var(--song-fs-base); color: var(--song-ink-muted); margin-top: var(--song-space-1); }
.detail-price { font-size: var(--song-fs-2xl); margin-top: var(--song-space-2); }
.detail-stock { margin-top: var(--song-space-1); }
.detail-desc-title { font-size: var(--song-fs-lg); margin: var(--song-space-4) 0 var(--song-space-2); }

/* 商品参数：标题标签 + 无衬线值，细线分隔 */
.spec-list { padding: var(--song-space-2) var(--song-space-4); }
.spec-row { display: flex; align-items: baseline; gap: var(--song-space-3); padding: var(--song-space-2) 0; }
.spec-row + .spec-row { border-top: 1px solid var(--song-divider); }
.spec-label { flex: 0 0 96px; font-size: var(--song-fs-base); color: var(--song-ink-dai); }
.spec-value { flex: 1; font-family: var(--song-font-sans); font-size: var(--song-fs-base); color: var(--song-ink-soft); line-height: var(--song-lh-base); word-break: break-all }

.detail-desc { font-size: var(--song-fs-base); color: var(--song-ink-soft); line-height: var(--song-lh-base); padding: var(--song-space-3); border-radius: var(--song-radius-md); }
.detail-actions { margin-top: var(--song-space-5); background: var(--song-bg-paper); padding: var(--song-space-3); border-radius: var(--song-radius-md); }
.qty-row { display: flex; align-items: center; justify-content: space-between; }
.btn-row { display: flex; gap: var(--song-space-3); margin-top: var(--song-space-4); }
.btn-row .el-button { flex: 1; }
</style>
