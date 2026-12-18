<template>
  <div class="mall-page">
    <el-input v-model="keyword" placeholder="搜索商品" clearable @keyup.enter="goSearch" @clear="loadList">
      <template #append>
        <el-button @click="goSearch">搜索</el-button>
      </template>
    </el-input>

    <div class="section-title">推荐商品</div>

    <el-skeleton v-if="loading" :rows="6" animated />
    <el-empty v-else-if="!products.length" description="暂无上架商品" />
    <div v-else class="goods-grid">
      <div v-for="p in products" :key="p.productId" class="goods-card" @click="goDetail(p)">
        <el-image class="goods-img" :src="p.image || defaultImg" fit="cover">
          <template #error><div class="img-err">暂无图</div></template>
        </el-image>
        <div class="goods-name">{{ p.productName }}</div>
        <div class="goods-price">¥{{ p.price }}</div>
        <div class="goods-stock">
          <el-tag v-if="p.quantity > 0" size="small" type="success">库存 {{ p.quantity }}</el-tag>
          <el-tag v-else size="small" type="info">已售罄</el-tag>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listAppProducts } from '@/api/mall/catalog'

const router = useRouter()
const keyword = ref('')
const loading = ref(false)
const products = ref([])
const defaultImg = 'data:image/svg+xml;charset=UTF-8,%3Csvg xmlns="http://www.w3.org/2000/svg" width="160" height="160"%3E%3Crect width="100%25" height="100%25" fill="%23f0f0f0"/%3E%3C/svg%3E'

function loadList() {
  loading.value = true
  listAppProducts({ pageNum: 1, pageSize: 30 })
    .then(res => { products.value = res.rows || [] })
    .catch(() => ElMessage.error('商品加载失败'))
    .finally(() => { loading.value = false })
}

function goSearch() {
  router.push({ path: '/m/category', query: keyword.value ? { keyword: keyword.value } : {} })
}

function goDetail(p) {
  router.push('/m/goods/' + p.productId)
}

onMounted(loadList)
</script>

<style scoped>
.mall-page { padding: 4px; }
.section-title { font-size: 15px; font-weight: 600; margin: 16px 0 10px; }
.goods-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.goods-card { background: #fff; border-radius: 8px; padding: 8px; cursor: pointer; box-shadow: 0 1px 4px rgba(0,0,0,.05); }
.goods-img { width: 100%; height: 130px; border-radius: 6px; }
.img-err { width: 100%; height: 130px; display: flex; align-items: center; justify-content: center; color: #bbb; background: #f7f7f7; }
.goods-name { font-size: 13px; margin-top: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.goods-price { color: #f56c6c; font-weight: 700; font-size: 16px; margin-top: 4px; }
.goods-stock { margin-top: 4px; }
</style>
