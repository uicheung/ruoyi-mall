<template>
  <div class="detail-page">
    <el-skeleton v-if="loading" :rows="8" animated />
    <template v-else-if="product">
      <!-- 主图容器 L3 实底，禁任何模糊与半透明遮罩 -->
      <div class="detail-hero">
        <el-image class="detail-img" :src="product.image || defaultImg" fit="contain">
          <template #error><AquaImageEmpty text="暂无图片" /></template>
        </el-image>
      </div>
      <div class="detail-info glass-readability-island">
        <div class="detail-name">{{ product.productName }}</div>
        <div v-if="product.subTitle" class="detail-sub">{{ product.subTitle }}</div>
        <div class="detail-price">¥{{ product.price }}</div>
        <div class="detail-stock">
          <el-tag v-if="stock > 0" type="success" size="small">剩余库存 {{ stock }}</el-tag>
          <el-tag v-else type="info" size="small">已售罄</el-tag>
        </div>
      </div>

      <!-- 商品参数：沿用现有 subTitle / description 字段承载，不新增后端字段 -->
      <div class="detail-desc-title">商品参数</div>
      <div class="spec-list glass-card">
        <div class="spec-list-inner glass-readability-island">
          <div class="spec-row">
            <span class="spec-label">颜色 / 材质</span>
            <span class="spec-value">{{ product.subTitle || '—' }}</span>
          </div>
          <div class="spec-row">
            <span class="spec-label">规格 / 产地</span>
            <span class="spec-value">{{ product.description || '—' }}</span>
          </div>
        </div>
      </div>

      <div class="detail-actions glass-card">
        <div class="qty-row glass-readability-island">
          <span>数量</span>
          <el-input-number v-model="quantity" :min="1" :max="Math.max(stock, 1)" :disabled="stock === 0" size="small" />
        </div>
        <div class="btn-row">
          <el-button class="btn-cart" type="warning" :disabled="stock === 0" @click="addCart">加入购物车</el-button>
          <el-button class="btn-buy" type="primary" :disabled="stock === 0" @click="buyNow">立即购买</el-button>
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
  addToCart(product.value, quantity.value).then(() => ElMessage.success('已加入购物车'))
    .catch(() => ElMessage.error('加入购物车失败'))
}

function buyNow() {
  if (!getMemberToken()) {
    router.push({ path: '/m/login', query: { redirect: '/m/checkout' } })
    return
  }
  addToCart(product.value, quantity.value)
    .then(() => router.push('/m/checkout'))
    .catch(() => ElMessage.error('加入购物车失败'))
}

onMounted(load)
</script>

<style scoped>
.detail-page { padding: var(--glass-space-1); }

/* 主图：Tinted Glass 边框 + L3 实底，完全无 backdrop-filter / 半透明遮罩 */
.detail-hero {
  padding: var(--glass-space-3);
  border-radius: var(--glass-radius-lg);
  background-color: var(--glass-tinted-bg);
  background-image: var(--glass-specular), var(--glass-tex-lens);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow-sm), var(--glass-edge-highlight);
}
.detail-img {
  width: 100%;
  height: 240px;
  object-fit: contain;
  border-radius: var(--glass-radius-sm);
  background-color: var(--glass-product-bg);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}

/* 商品标题/价格：L3 实底可读性岛 */
.detail-info { margin-top: var(--glass-space-3); padding: var(--glass-space-3); }
.detail-name {
  font-family: var(--glass-font-display);
  font-size: var(--glass-fs-xl);
  letter-spacing: var(--glass-ls-wide);
  color: var(--glass-brand-deep);
  font-weight: 600;
}
.detail-sub { font-size: var(--glass-fs-base); color: var(--glass-text-secondary); margin-top: var(--glass-space-1); }
.detail-price {
  font-family: var(--glass-font-display);
  font-size: var(--glass-fs-2xl);
  font-weight: 700;
  color: var(--glass-price);
  margin-top: var(--glass-space-2);
}
.detail-stock { margin-top: var(--glass-space-1); }

.detail-desc-title {
  font-family: var(--glass-font-display);
  font-size: var(--glass-fs-lg);
  letter-spacing: var(--glass-ls-wide);
  color: var(--glass-brand-deep);
  margin: var(--glass-space-4) 0 var(--glass-space-2);
}

/* 商品参数：弱玻璃外框 + 实底行 */
.spec-list { padding: var(--glass-space-2); }
.spec-list-inner { padding: var(--glass-space-1) var(--glass-space-3); }
.spec-row { display: flex; align-items: baseline; gap: var(--glass-space-3); padding: var(--glass-space-2) 0; }
.spec-row + .spec-row { border-top: 1px solid var(--glass-border-strong); }
.spec-label { flex: 0 0 96px; font-size: var(--glass-fs-base); color: var(--glass-brand-deep); }
.spec-value { flex: 1; font-family: var(--glass-font-sans); font-size: var(--glass-fs-base); color: var(--glass-text-secondary); line-height: var(--glass-lh-base); word-break: break-all; }

/* 数量与操作区：弱玻璃卡 + 实底步进器行 + 双胶囊主按钮 */
.detail-actions { margin-top: var(--glass-space-5); padding: var(--glass-space-3); }
.qty-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: var(--glass-touch-min);
  padding: var(--glass-space-1) var(--glass-space-3);
  color: var(--glass-text);
}
.qty-row :deep(.el-input-number) { min-height: var(--glass-touch-min); }
.qty-row :deep(.el-input-number__decrease),
.qty-row :deep(.el-input-number__increase) {
  width: var(--glass-touch-min);
  height: var(--glass-touch-min);
  background: var(--glass-surface-solid-strong);
  color: var(--glass-text);
}
.btn-row { display: flex; gap: var(--glass-space-3); margin-top: var(--glass-space-4); }
.btn-row :deep(.el-button) {
  flex: 1;
  min-height: var(--glass-touch-min);
  border-radius: var(--glass-radius-pill);
  background-image: var(--glass-specular), var(--glass-tex-sheen);
  background-size: 100% 100%, 220% 100%;
  background-position: 0 0, 120% 0;
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow-sm), var(--glass-edge-highlight);
  font-weight: 600;
  transition: transform var(--glass-duration-press) var(--glass-motion-spring),
              background-position var(--glass-motion-sheen) var(--glass-ease);
}
.btn-row :deep(.el-button:active:not(.is-disabled)) {
  transform: scale(0.96);
  background-position: 0 0, -120% 0;
}
.btn-row :deep(.btn-cart.el-button) {
  background-color: var(--glass-tinted-bg);
  color: var(--glass-brand-deep);
}
.btn-row :deep(.btn-buy.el-button) {
  background-color: var(--glass-tinted-deep-bg);
  color: var(--glass-text-on-brand);
}
.btn-row :deep(.el-button.is-disabled) {
  opacity: 0.45;
  filter: grayscale(0.2);
  box-shadow: none;
  transform: none;
}
</style>
