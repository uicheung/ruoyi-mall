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
          <div v-for="p in filteredProducts" :key="p.productId" class="goods-item" @click="goDetail(p)">
            <el-image class="goods-img" :src="p.image || defaultImg" fit="cover">
              <template #error><AquaImageEmpty text="暂无图片" /></template>
            </el-image>
            <div class="goods-info">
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
.cate-wrap { display: flex; height: 100%; background: var(--song-bg-paper); border-radius: var(--song-radius-md); overflow: hidden; }
.cate-left { width: 92px; flex-shrink: 0; background: var(--song-bg-warm-gray); overflow-y: auto; }
.cate-item { padding: 14px 6px; text-align: center; font-size: var(--song-fs-base); cursor: pointer; color: var(--song-ink-soft); border-left: 2px solid transparent; }
.cate-item.active { background: var(--song-bg-paper); color: var(--song-brand-celadon-deep); font-weight: 600; border-left-color: var(--song-brand-celadon-deep); }
.cate-right { flex: 1; padding: var(--song-space-3); overflow-y: auto; }
.goods-item { display: flex; gap: var(--song-space-3); padding: var(--song-space-3) 0; border-bottom: 1px solid var(--song-divider); cursor: pointer; }
.goods-img { width: 80px; height: 80px; border-radius: var(--song-radius-sm); flex-shrink: 0; }
.goods-info { flex: 1; min-width: 0; }
.goods-name { font-size: var(--song-fs-base); font-weight: 500; color: var(--song-ink); font-family: var(--song-font-serif); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.goods-desc { font-size: var(--song-fs-sm); color: var(--song-ink-muted); margin-top: 2px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.goods-bottom { display: flex; align-items: center; justify-content: space-between; margin-top: var(--song-space-2); }
.goods-price { color: var(--song-ink-dai); font-weight: 700; font-size: var(--song-fs-lg); font-family: var(--song-font-sans); font-variant-numeric: tabular-nums; }
</style>
