<template>
  <div class="mall-h5 glass-scope">
    <div class="mall-navbar" :class="{ 'is-scrolled': isScrolled }">
      <span v-if="showBack" class="mall-navbar-back" @click="goBack">
        <el-icon><ArrowLeft /></el-icon>
      </span>
      <span class="mall-navbar-title">{{ title }}</span>
    </div>

    <div class="mall-content" @scroll="onScroll">
      <router-view />
    </div>

    <div v-if="showTabbar" ref="tabbarRef" class="mall-tabbar" :class="{ 'is-scrolled': isScrolled }">
      <div class="mall-tab-dock-indicator" :style="{ '--glass-dock-x': dockIndicatorX + 'px' }" aria-hidden="true" />
      <div
        v-for="tab in tabs"
        :key="tab.path"
        class="mall-tabbar-item"
        :class="{ 'is-active': isActive(tab) }"
        @click="goTab(tab)"
      >
        <span class="mall-tab-icon-wrap" :class="{ 'is-active': isActive(tab) }">
          <MallTabIcon class="mall-tabbar-icon" :name="tab.icon" :active="isActive(tab)" />
        </span>
        <span>{{ tab.label }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { getMemberToken } from '@/utils/memberAuth'
import MallTabIcon from './MallTabIcon.vue'
import '@/assets/styles/mall-h5.scss'

const route = useRoute()
const router = useRouter()

const title = computed(() => route.meta?.title || '商城')
// 首页等根级页面不显示返回箭头
const showBack = computed(() => route.path !== '/m/home')
// 登录/注册页不显示底部 TabBar
const showTabbar = computed(() => route.path !== '/m/login' && route.path !== '/m/register')

const logged = computed(() => !!getMemberToken())

const tabs = computed(() => [
  { path: '/m/home', label: '首页', icon: 'home' },
  { path: '/m/category', label: '分类', icon: 'category' },
  { path: '/m/cart', label: '购物车', icon: 'cart' },
  { path: '/m/orders', label: '订单', icon: 'orders' },
  logged.value
    ? { path: '/m/profile', label: '我的', icon: 'user' }
    : { path: '/m/login', label: '登录', icon: 'lock' }
])

const isActive = (tab) => route.path === tab.path || (tab.path === '/m/orders' && route.path.startsWith('/m/order'))

const goTab = (tab) => {
  if (route.path !== tab.path) router.push(tab.path)
}

const goBack = () => {
  if (window.history.length > 1) router.back()
  else router.push('/m/home')
}

// 液态玻璃滚动激活态：滚动超过 12px 提升模糊与高光
const isScrolled = ref(false)
const onScroll = (e) => {
  isScrolled.value = (e?.target?.scrollTop ?? window.scrollY) > 12
}
const onWindowScroll = () => {
  isScrolled.value = window.scrollY > 12
}

// 浮动 Dock 选中胶囊弹性跟随
const tabbarRef = ref(null)
const dockIndicatorX = ref(0)
const updateDockIndicator = () => {
  const dock = tabbarRef.value
  if (!dock) return
  const active = dock.querySelector('.mall-tabbar-item.is-active')
  if (!active) return
  const dockRect = dock.getBoundingClientRect()
  const itemRect = active.getBoundingClientRect()
  const indicatorWidth = 58
  dockIndicatorX.value = Math.round(itemRect.left - dockRect.left + (itemRect.width - indicatorWidth) / 2)
}

onMounted(() => {
  // Element Plus 弹窗/Toast teleport 到 body，用 body 标记让 H5 玻璃样式生效，离开 H5 即移除
  document.body.classList.add('is-mall-h5')
  window.addEventListener('scroll', onWindowScroll, { passive: true })
  onWindowScroll()
  nextTick(updateDockIndicator)
  window.addEventListener('resize', updateDockIndicator, { passive: true })
})

watch(
  () => route.path,
  () => {
    isScrolled.value = false
    nextTick(updateDockIndicator)
  }
)

onBeforeUnmount(() => {
  document.body.classList.remove('is-mall-h5')
  window.removeEventListener('scroll', onWindowScroll)
  window.removeEventListener('resize', updateDockIndicator)
})
</script>
