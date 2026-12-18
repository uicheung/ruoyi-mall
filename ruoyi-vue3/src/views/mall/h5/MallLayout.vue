<template>
  <div class="mall-h5">
    <div class="mall-navbar">
      <span v-if="showBack" class="mall-navbar-back" @click="goBack">
        <el-icon><ArrowLeft /></el-icon>
      </span>
      <span class="mall-navbar-title">{{ title }}</span>
    </div>

    <div class="mall-content">
      <router-view />
    </div>

    <div v-if="showTabbar" class="mall-tabbar">
      <div
        v-for="tab in tabs"
        :key="tab.path"
        class="mall-tabbar-item"
        :class="{ 'is-active': isActive(tab) }"
        @click="goTab(tab)"
      >
        <el-icon class="mall-tabbar-icon"><component :is="tab.icon" /></el-icon>
        <span>{{ tab.label }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, House, Grid, ShoppingCart, List, User, Lock } from '@element-plus/icons-vue'
import { getMemberToken } from '@/utils/memberAuth'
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
  { path: '/m/home', label: '首页', icon: House },
  { path: '/m/category', label: '分类', icon: Grid },
  { path: '/m/cart', label: '购物车', icon: ShoppingCart },
  { path: '/m/orders', label: '订单', icon: List },
  logged.value
    ? { path: '/m/profile', label: '我的', icon: User }
    : { path: '/m/login', label: '登录', icon: Lock }
])

const isActive = (tab) => route.path === tab.path || (tab.path === '/m/orders' && route.path.startsWith('/m/order'))

const goTab = (tab) => {
  if (route.path !== tab.path) router.push(tab.path)
}

const goBack = () => {
  if (window.history.length > 1) router.back()
  else router.push('/m/home')
}
</script>
