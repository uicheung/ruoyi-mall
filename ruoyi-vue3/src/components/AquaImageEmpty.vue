<template>
  <!-- AQUA SUMMER 品牌化空图：浅冰蓝渐变 + 冰晶/水滴线性图标 + 文案 -->
  <div class="aqua-image-empty" :style="{ minHeight: minHeight }">
    <svg
      class="aqua-image-empty__icon"
      viewBox="0 0 64 64"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <!-- 水滴 -->
      <path
        d="M32 8C32 8 16 27 16 39a16 16 0 0 0 32 0C48 27 32 8 32 8Z"
        stroke="currentColor"
        stroke-width="2.2"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
      <!-- 冰晶 -->
      <path
        d="M32 30v18M24 34l16 10M40 34 24 44"
        stroke="currentColor"
        stroke-width="1.8"
        stroke-linecap="round"
        opacity="0.55"
      />
      <!-- 水波 -->
      <path
        d="M20 52c4 3 8 3 12 0s8-3 12 0"
        stroke="currentColor"
        stroke-width="1.8"
        stroke-linecap="round"
        opacity="0.4"
      />
    </svg>
    <span class="aqua-image-empty__text">{{ text }}</span>
  </div>
</template>

<script setup>
defineProps({
  text: { type: String, default: '暂无图片' },
  minHeight: { type: String, default: '80px' }
})
</script>

<style scoped lang="scss">
.aqua-image-empty {
  width: 100%;
  height: 100%;
  min-height: 80px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  background: linear-gradient(135deg, #EDF7F9 0%, #E2F4F7 100%);
  color: #68B8C8;
  box-sizing: border-box;
  padding: 8px;

  &__icon {
    width: 44px;
    height: 44px;
    opacity: 0.85;
  }

  &__text {
    font-size: 12px;
    color: #84969A;
    letter-spacing: 0.04em;
  }
}

html.dark .aqua-image-empty {
  background: linear-gradient(135deg, #1E3A42 0%, #24454E 100%);
  color: #4E9AA6;

  .aqua-image-empty__text {
    color: #8FA8AD;
  }
}
</style>
