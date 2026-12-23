<template>
  <div class="cate-page">
    <div class="cate-wrap">
      <div class="cate-left">
        <div
          v-for="c in categories"
          :key="c.categoryId"
          class="cate-item"
          :class="{ active: currentCate === c.categoryId }"
          @click="selectCate(c.categoryId)"
        >{{ c.categoryName }}</div>
      </div>
      <div class="cate-right">
        <el-input v-model="keyword" placeholder="关键字过滤" size="small" clearable @input="loadProducts" />
        <el-skeleton v-if="loading" :rows="5" animated />
        <el-empty v-else-if="!products.length" description="暂无上架商品" :image-size="70" />
        <div v-else class="goods-list">
          <div v-for="p in filteredProducts" :key="p.productId" class="goods-item glass-card" @click="goDetail(p)">
            <div class="goods-media glass-readability-island">
              <el-image class="goods-img" :src="p.image || defaultImg" fit="cover">
                <template #error><AquaImageEmpty text="暂无图片" /></template>
              </el-image>
            </div>
            <div class="goods-info glass-readability-island">
              <div class="goods-name">{{ p.productName }}</div>
              <div class="goods-desc">{{ p.subTitle }}</div>
              <div class="goods-bottom">
                <span class="goods-price">¥{{ p.price }}</span>
                <el-tag v-if="p.quantity > 0" size="small" type="success">库存{{ p.quantity }}</el-tag>
                <el-tag v-else size="small" type="info">售罄</el-tag>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listAppCategories, listAppProducts } from '@/api/mall/catalog'
import AquaImageEmpty from '@/components/AquaImageEmpty.vue'

const route = useRoute()
const router = useRouter()
const categories = ref([])
const products = ref([])
const currentCate = ref('')
const keyword = ref(route.query.keyword || '')
const loading = ref(false)
const defaultImg = 'data:image/svg+xml;charset=UTF-8,%3Csvg xmlns="http://www.w3.org/2000/svg" width="120" height="120"%3E%3Crect width="100%25" height="100%25" fill="%23f0f0f0"/%3E%3C/svg%3E'

const filteredProducts = computed(() => {
  if (!keyword.value) return products.value
  const k = keyword.value.toLowerCase()
  return products.value.filter(p => (p.productName || '').toLowerCase().includes(k) || (p.subTitle || '').toLowerCase().includes(k))
})

function loadCategories() {
  listAppCategories().then(res => {
    const data = res.data || res.rows || res || []
    categories.value = Array.isArray(data) ? data : []
  }).catch(() => ElMessage.error('类目加载失败'))
}

function loadProducts() {
  loading.value = true
  const params = { pageNum: 1, pageSize: 50 }
  if (currentCate.value) params.categoryId = currentCate.value
  listAppProducts(params).then(res => { products.value = res.rows || [] })
    .catch(() => ElMessage.error('商品加载失败'))
    .finally(() => { loading.value = false })
}

function selectCate(id) {
  currentCate.value = id
  loadProducts()
}

function goDetail(p) {
  router.push('/m/goods/' + p.productId)
}

onMounted(() => { loadCategories(); loadProducts() })
</script>

<style scoped>
.cate-page { height: calc(100vh - 160px); }
.cate-wrap {
  display: flex;
  height: 100%;
  background-color: var(--glass-regular-bg);
  background-image: var(--glass-specular);
  border: 1px solid var(--glass-border);
  border-radius: var(--glass-radius-md);
  box-shadow: var(--glass-shadow-sm), var(--glass-edge-highlight);
  overflow: hidden;
}

/* 左类目列：≤96px，项热区 ≥44px，选中态 Tinted Glass 胶囊 */
.cate-left {
  width: 92px;
  flex-shrink: 0;
  background-color: var(--glass-canvas-alt);
  overflow-y: auto;
  padding: var(--glass-space-1);
  box-sizing: border-box;
}
.cate-item {
  min-height: var(--glass-touch-min);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--glass-space-2) var(--glass-space-1);
  text-align: center;
  font-size: var(--glass-fs-base);
  color: var(--glass-text-secondary);
  border-radius: var(--glass-radius-pill);
  cursor: pointer;
  box-sizing: border-box;
  transition: transform var(--glass-duration-press) var(--glass-motion-spring),
              background-color var(--glass-duration-fast) var(--glass-ease);
}
.cate-item:active { transform: scale(0.96); }
.cate-item.active {
  background-color: var(--glass-tinted-deep-bg);
  background-image: var(--glass-specular);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-edge-highlight);
  color: var(--glass-text-on-brand);
  font-weight: 600;
}

.cate-right { flex: 1; min-width: 0; padding: var(--glass-space-3); overflow-y: auto; }
.cate-right :deep(.el-input__wrapper) {
  background-color: var(--glass-surface-solid-strong);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.goods-list { display: flex; flex-direction: column; gap: var(--glass-space-3); margin-top: var(--glass-space-3); }
.goods-item {
  display: flex;
  gap: var(--glass-space-3);
  padding: var(--glass-space-2);
  cursor: pointer;
  transition: transform var(--glass-duration-press) var(--glass-motion-spring);
}
.goods-item:active { transform: scale(0.98); }
.goods-media {
  background-color: var(--glass-product-bg);
  flex-shrink: 0;
  overflow: hidden;
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.goods-img { width: 80px; height: 80px; border-radius: var(--glass-radius-sm); display: block; }
.goods-info { flex: 1; min-width: 0; padding: var(--glass-space-1) var(--glass-space-2); }
.goods-name {
  font-size: var(--glass-fs-base);
  font-weight: 500;
  color: var(--glass-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.goods-desc {
  font-size: var(--glass-fs-sm);
  color: var(--glass-text-secondary);
  margin-top: var(--glass-space-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.goods-bottom { display: flex; align-items: center; justify-content: space-between; gap: var(--glass-space-1); margin-top: var(--glass-space-2); }
.goods-price {
  color: var(--glass-price);
  font-family: var(--glass-font-display);
  font-weight: 700;
  font-size: var(--glass-fs-lg);
  font-variant-numeric: tabular-nums;
}
</style>
