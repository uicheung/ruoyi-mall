<template>
  <svg
    class="mall-tab-icon"
    :class="{ 'is-active': active }"
    viewBox="0 0 24 24"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    stroke="currentColor"
    :stroke-width="active ? 1.7 : 1.35"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <!-- 首页：水滴 + 水波 -->
    <template v-if="name === 'home'">
      <path d="M12 2.8c0 0-6 7.2-6 11.4a6 6 0 0 0 12 0C18 10 12 2.8 12 2.8Z" />
      <path d="M4.5 19.4c2 1.5 4 1.5 6 0s4-1.5 6 0 4 1.5 5 0.6" />
    </template>
    <!-- 分类：四宫格 -->
    <template v-else-if="name === 'category'">
      <rect x="3.6" y="3.6" width="7" height="7" rx="1.6" />
      <rect x="13.4" y="3.6" width="7" height="7" rx="1.6" />
      <rect x="3.6" y="13.4" width="7" height="7" rx="1.6" />
      <rect x="13.4" y="13.4" width="7" height="7" rx="1.6" />
    </template>
    <!-- 购物车：现代购物车 -->
    <template v-else-if="name === 'cart'">
      <path d="M3 4.5h2.2l2.1 10.2a1.6 1.6 0 0 0 1.57 1.28h8.3a1.6 1.6 0 0 0 1.57-1.28L20.6 7.8H6" />
      <circle cx="9.5" cy="19" r="1.5" />
      <circle cx="17" cy="19" r="1.5" />
    </template>
    <!-- 订单：清单文档 -->
    <template v-else-if="name === 'orders'">
      <rect x="4.5" y="3.2" width="15" height="17.6" rx="2" />
      <path d="M8 8.2h8M8 12h8M8 15.8h5" />
      <path d="m15 15 1.4 1.4L19 13.8" />
    </template>
    <!-- 我的：用户 -->
    <template v-else-if="name === 'user'">
      <circle cx="12" cy="8" r="3.4" />
      <path d="M5 20a7 7 0 0 1 14 0" />
    </template>
    <!-- 登录：锁 -->
    <template v-else-if="name === 'lock'">
      <rect x="4.8" y="10.2" width="14.4" height="10" rx="1.8" />
      <path d="M8.4 10.2V7.4a3.6 3.6 0 0 1 7.2 0v2.8" />
      <circle cx="12" cy="14.8" r="1.1" />
      <path d="M12 15.9v2" />
    </template>
  </svg>
</template>

<script setup>
defineProps({
  name: { type: String, required: true },
  active: { type: Boolean, default: false }
})
</script>

<style scoped>
.mall-tab-icon {
  display: block;
  width: 24px;
  height: 24px;
  transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1), stroke-width 0.3s ease;
}

.mall-tab-icon.is-active {
  transform: translateY(-2px);
}
</style>
