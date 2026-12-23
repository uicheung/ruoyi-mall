<template>
  <div class="mall-page glass-page">
    <!-- 冰透陈列感 Hero：L4 光晕 + L2 玻璃浮层 + L3 实底大字，纯 CSS 无外部图片 -->
    <section class="home-hero">
      <div class="hero-inner glass-readability-island">
        <div class="hero-eyebrow">AQUA SUMMER COLLECTION</div>
        <h1 class="home-hero-title">A CLEARER WAY TO SUMMER</h1>
        <p class="home-hero-sub">让清凉，成为生活的一种方式。</p>
      </div>
    </section>

    <!-- Regular Glass 悬浮胶囊搜索条，输入区 L3 实底 -->
    <div class="search-capsule">
      <el-input v-model="keyword" placeholder="搜索商品" clearable @keyup.enter="goSearch" @clear="loadList">
        <template #append>
          <el-button class="search-btn" @click="goSearch">搜索</el-button>
        </template>
      </el-input>
    </div>

    <div class="section-title">精选好物</div>

    <el-skeleton v-if="loading" :rows="6" animated />
    <el-empty v-else-if="!products.length" description="暂无上架商品" />
    <div v-else class="goods-grid">
      <div v-for="p in products" :key="p.productId" class="goods-card glass-card" @click="goDetail(p)">
        <div class="goods-media glass-readability-island">
          <el-image class="goods-img" :src="p.image || defaultImg" fit="cover">
            <template #error><AquaImageEmpty text="暂无图片" /></template>
          </el-image>
        </div>
        <div class="goods-body glass-readability-island">
          <div class="goods-name">{{ p.productName }}</div>
          <div class="goods-price">¥{{ p.price }}</div>
          <div class="goods-stock">
            <el-tag v-if="p.quantity > 0" size="small" type="success">库存 {{ p.quantity }}</el-tag>
            <el-tag v-else size="small" type="info">已售罄</el-tag>
          </div>
        </div>
      </div>
    </div>

    <!-- 品牌故事：弱玻璃 + 实底正文，静态文案不调接口 -->
    <section class="brand-story glass-card">
      <div class="hero-eyebrow">THE STORY</div>
      <div class="brand-story-inner glass-readability-island">
        <h2 class="brand-story-title">清澈之境 · 夏日之心</h2>
        <p class="brand-story-text">从一抹冰蓝到一片澄澈，我们把夏日的海洋、阳光与透明玻璃，收进每一件日常好物。自然光影穿过水面，留下轻盈通透的质感。我们相信，清凉不止是一种温度，更是生活本该有的模样。</p>
      </div>
    </section>

    <!-- 深色 Tinted Glass Footer -->
    <footer class="home-footer">
      <div class="footer-brand">AQUA SUMMER</div>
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
.mall-page { padding: var(--glass-space-1); }

/* Hero：L4 光晕 + L2 玻璃浮层包边，文字落 L3 实底保证 ≥7:1 */
.home-hero {
  min-height: 180px;
  margin-bottom: var(--glass-space-4);
  padding: var(--glass-space-2);
  border-radius: var(--glass-radius-lg);
  background-color: var(--glass-regular-bg);
  background-image: var(--glass-specular), var(--glass-tex-lens);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow-sm), var(--glass-edge-highlight);
  box-sizing: border-box;
}
.hero-inner { text-align: center; padding: var(--glass-space-6) var(--glass-space-4); }
.hero-eyebrow {
  font-size: var(--glass-fs-xs);
  letter-spacing: var(--glass-ls-brand);
  color: var(--glass-brand-deep);
  font-weight: 600;
}
.home-hero-title {
  font-family: var(--glass-font-display);
  font-size: var(--glass-fs-2xl);
  line-height: var(--glass-lh-tight);
  letter-spacing: var(--glass-ls-wide);
  color: var(--glass-text);
  margin: var(--glass-space-2) 0;
}
.home-hero-sub {
  font-size: var(--glass-fs-sm);
  color: var(--glass-text-secondary);
  line-height: var(--glass-lh-loose);
  margin: 0;
}

/* 搜索条：Regular Glass 悬浮胶囊 + 实底输入 */
.search-capsule {
  margin-bottom: var(--glass-space-4);
  padding: var(--glass-space-2);
  border-radius: var(--glass-radius-pill);
  background-color: var(--glass-regular-bg);
  background-image: var(--glass-specular), var(--glass-tex-lens);
  -webkit-backdrop-filter: blur(var(--glass-blur-lg)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur-lg)) saturate(var(--glass-saturate));
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow-md), var(--glass-edge-highlight);
}
.search-capsule :deep(.el-input__wrapper) {
  border-radius: var(--glass-radius-pill);
  background-color: var(--glass-surface-solid-strong);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.search-capsule :deep(.el-input-group__append) {
  background: var(--glass-surface-solid-strong);
  border: none;
  padding: 0 var(--glass-space-1) 0 0;
  box-shadow: none;
}
.search-capsule :deep(.search-btn.el-button) {
  height: var(--glass-touch-min);
  min-width: var(--glass-touch-min);
  border-radius: var(--glass-radius-pill);
  background-color: var(--glass-tinted-deep-bg);
  background-image: var(--glass-specular), var(--glass-tex-sheen);
  background-size: 100% 100%, 220% 100%;
  background-position: 0 0, 120% 0;
  border: 1px solid var(--glass-border);
  color: var(--glass-text-on-brand);
  font-weight: 600;
  transition: transform var(--glass-duration-press) var(--glass-motion-spring),
              background-position var(--glass-motion-sheen) var(--glass-ease);
}
.search-capsule :deep(.search-btn.el-button:active) {
  transform: scale(0.96);
  background-position: 0 0, -120% 0;
}

.section-title {
  font-family: var(--glass-font-display);
  font-size: var(--glass-fs-lg);
  letter-spacing: var(--glass-ls-wide);
  color: var(--glass-brand-deep);
  margin: var(--glass-space-4) 0 var(--glass-space-3);
}

/* 整齐 2 列网格：外框 L2 弱玻璃，图与价格 L3 实底 */
.goods-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: var(--glass-space-3); align-items: stretch; }
.goods-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  padding: var(--glass-space-2);
  gap: var(--glass-space-2);
  cursor: pointer;
  transition: transform var(--glass-duration-press) var(--glass-motion-spring);
}
.goods-card:active { transform: scale(0.98); }
.goods-media {
  background-color: var(--glass-product-bg);
  overflow: hidden;
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.goods-img { width: 100%; height: 150px; border-radius: var(--glass-radius-sm); display: block; }
.goods-body { flex: 1; padding: var(--glass-space-2); display: flex; flex-direction: column; }
.goods-name {
  font-size: var(--glass-fs-base);
  color: var(--glass-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.goods-price {
  font-family: var(--glass-font-display);
  font-size: var(--glass-fs-lg);
  font-weight: 700;
  color: var(--glass-price);
  margin-top: var(--glass-space-1);
}
.goods-stock { margin-top: var(--glass-space-1); }

/* 品牌故事 */
.brand-story { margin: var(--glass-space-6) 0 var(--glass-space-5); }
.brand-story-inner { padding: var(--glass-space-3); }
.brand-story-title {
  font-family: var(--glass-font-display);
  font-size: var(--glass-fs-xl);
  letter-spacing: var(--glass-ls-wide);
  color: var(--glass-brand-deep);
  margin: var(--glass-space-2) 0 var(--glass-space-3);
}
.brand-story-text {
  font-size: var(--glass-fs-base);
  color: var(--glass-text-secondary);
  line-height: var(--glass-lh-loose);
  margin: 0;
  text-align: justify;
}

/* 深色 Tinted Glass Footer */
.home-footer {
  text-align: center;
  padding: var(--glass-space-6) var(--glass-space-4);
  border-radius: var(--glass-radius-lg);
  background-color: var(--glass-tinted-deep-bg);
  background-image: var(--glass-specular), var(--glass-tex-lens);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow-sm), var(--glass-edge-highlight);
  color: var(--glass-text-on-brand);
}
.footer-brand {
  font-family: var(--glass-font-display);
  font-size: var(--glass-fs-lg);
  letter-spacing: var(--glass-ls-brand);
  color: var(--glass-text-on-brand);
}
.footer-copy {
  font-size: var(--glass-fs-xs);
  letter-spacing: var(--glass-ls-brand);
  color: var(--glass-text-on-brand);
  margin-top: var(--glass-space-2);
}
</style>
