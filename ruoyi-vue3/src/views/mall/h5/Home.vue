<template>
  <div class="mall-page song-page">
    <!-- 冰透陈列感 Hero：现代品牌大标题 + 一句话品牌语，纯 CSS 无外部图片 -->
    <section class="song-hero home-hero">
      <div class="hero-inner">
        <div class="song-eyebrow">AQUA SUMMER COLLECTION</div>
        <h1 class="song-title home-hero-title">A CLEARER WAY TO SUMMER</h1>
        <p class="home-hero-sub song-serif">让清凉，成为生活的一种方式。</p>
      </div>
    </section>

    <el-input v-model="keyword" placeholder="搜索商品" clearable @keyup.enter="goSearch" @clear="loadList">
      <template #append>
        <el-button @click="goSearch">搜索</el-button>
      </template>
    </el-input>

    <div class="section-title song-title">精选好物</div>
    <hr class="song-divider" />

    <el-skeleton v-if="loading" :rows="6" animated />
    <el-empty v-else-if="!products.length" description="暂无上架商品" />
    <div v-else class="goods-grid">
      <div v-for="p in products" :key="p.productId" class="goods-card song-goods-card" @click="goDetail(p)">
        <div class="song-goods-media">
          <el-image class="goods-img" :src="p.image || defaultImg" fit="cover">
            <template #error><AquaImageEmpty text="暂无图片" /></template>
          </el-image>
        </div>
        <div class="goods-name song-goods-name">{{ p.productName }}</div>
        <div class="goods-price song-price">¥{{ p.price }}</div>
        <div class="goods-stock">
          <el-tag v-if="p.quantity > 0" size="small" type="success">库存 {{ p.quantity }}</el-tag>
          <el-tag v-else size="small" type="info">已售罄</el-tag>
        </div>
      </div>
    </div>

    <!-- 品牌故事：轻巧标题 + 说明文字，静态文案不调接口 -->
    <section class="brand-story song-card">
      <div class="song-eyebrow">THE STORY</div>
      <h2 class="song-title brand-story-title">清澈之境 · 夏日之心</h2>
      <p class="brand-story-text">从一抹冰蓝到一片澄澈，我们把夏日的海洋、阳光与透明玻璃，收进每一件日常好物。自然光影穿过水面，留下轻盈通透的质感。我们相信，清凉不止是一种温度，更是生活本该有的模样。</p>
    </section>

    <!-- 冰蓝 Footer -->
    <footer class="home-footer song-material-wood">
      <div class="song-serif footer-brand">AQUA SUMMER</div>
      <div class="footer-copy">AQUA SUMMER COLLECTION · 夏日冰透美学</div>
    </footer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listAppProducts } from '@/api/mall/catalog'
import AquaImageEmpty from '@/components/AquaImageEmpty.vue'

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
.mall-page { padding: var(--song-space-1); }

/* Hero 陈列区：留白 + 浅冰蓝衬底，营造通透清澈的夏日感 */
.home-hero { min-height: 180px; margin-bottom: var(--song-space-4); }
.hero-inner { position: relative; z-index: 1; text-align: center; padding: var(--song-space-6) var(--song-space-4); }
.home-hero-title { font-size: var(--song-fs-2xl); margin: var(--song-space-2) 0; }
.home-hero-sub { font-size: var(--song-fs-sm); color: var(--song-ink-soft); line-height: var(--song-lh-loose); margin: 0; }

.section-title { font-size: var(--song-fs-lg); margin: var(--song-space-4) 0 0; }

/* 整齐 2 列网格：所有卡片等高、图片等高，任意商品数都不会错位 */
.goods-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: var(--song-space-3); align-items: stretch; }
.goods-card { display: flex; flex-direction: column; min-width: 0; }
.goods-img { width: 100%; height: 150px; border-radius: var(--song-radius-sm); display: block; }
.goods-name { font-size: var(--song-fs-base); margin-top: var(--song-space-2); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.goods-price { font-size: var(--song-fs-lg); margin-top: var(--song-space-1); }
.goods-stock { margin-top: var(--song-space-1); }

/* 品牌故事 */
.brand-story { margin: var(--song-space-6) 0 var(--song-space-5); }
.brand-story-title { font-size: var(--song-fs-xl); margin: var(--song-space-2) 0 var(--song-space-3); }
.brand-story-text { font-size: var(--song-fs-base); color: var(--song-ink-soft); line-height: var(--song-lh-loose); margin: 0; text-align: justify; }

/* 冰蓝 Footer */
.home-footer { text-align: center; padding: var(--song-space-6) var(--song-space-4); border-radius: var(--song-radius-md); }
.footer-brand { font-size: var(--song-fs-lg); }
.footer-copy { font-size: var(--song-fs-xs); letter-spacing: var(--song-ls-brand); margin-top: var(--song-space-2); opacity: .8; }
</style>
