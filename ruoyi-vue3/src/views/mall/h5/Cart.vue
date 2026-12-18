<template>
  <div class="cart-page">
    <el-empty v-if="!cart.length" description="购物车是空的" />
    <template v-else>
      <div v-for="item in cart" :key="item.productId" class="cart-item">
        <el-checkbox v-model="item.selected" @change="persist" />
        <el-image class="cart-img" :src="item.image || defaultImg" fit="cover">
          <template #error><div class="img-err">暂无图</div></template>
        </el-image>
        <div class="cart-info">
          <div class="cart-name">{{ item.productName }}</div>
          <div class="cart-bottom">
            <span class="cart-price">¥{{ item.price }}</span>
            <el-input-number v-model="item.quantity" :min="1" size="small" @change="persist" />
            <el-button link type="danger" @click="remove(item)">删除</el-button>
          </div>
        </div>
      </div>

      <div class="cart-footer">
        <div>
          合计：<span class="total">¥{{ total.toFixed(2) }}</span>
          <div class="sub">已选 {{ selectedCount }} 件（下单时校验库存，不预先锁库）</div>
        </div>
        <el-button type="primary" :disabled="selectedCount === 0" @click="checkout">去结算</el-button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMemberToken } from '@/utils/memberAuth'
import { readCart, writeCart } from './cart-helper'

const router = useRouter()
const cart = ref([])
const defaultImg = 'data:image/svg+xml;charset=UTF-8,%3Csvg xmlns="http://www.w3.org/2000/svg" width="100" height="100"%3E%3Crect width="100%25" height="100%25" fill="%23f0f0f0"/%3E%3C/svg%3E'

const selectedItems = computed(() => cart.value.filter(i => i.selected))
const selectedCount = computed(() => selectedItems.value.reduce((s, i) => s + Number(i.quantity || 0), 0))
const total = computed(() => selectedItems.value.reduce((s, i) => s + Number(i.price || 0) * Number(i.quantity || 0), 0))

function persist() { writeCart(cart.value) }
function remove(item) { cart.value = cart.value.filter(i => i.productId !== item.productId); persist() }

function checkout() {
  if (!getMemberToken()) {
    router.push({ path: '/m/login', query: { redirect: '/m/checkout' } })
    return
  }
  // 选中项通过本地存储传递给 Checkout（Checkout 读取 cart 中的 selected 项）
  router.push('/m/checkout')
}

onMounted(() => { cart.value = readCart() })
</script>

<style scoped>
.cart-page { padding: 4px; }
.cart-item { display: flex; align-items: center; gap: 8px; background: #fff; padding: 10px; margin-bottom: 8px; border-radius: 8px; }
.cart-img { width: 70px; height: 70px; border-radius: 6px; flex-shrink: 0; }
.img-err { width: 70px; height: 70px; display: flex; align-items: center; justify-content: center; color: #bbb; background: #f7f7f7; font-size: 12px; }
.cart-info { flex: 1; min-width: 0; }
.cart-name { font-size: 13px; font-weight: 500; }
.cart-bottom { display: flex; align-items: center; justify-content: space-between; margin-top: 10px; }
.cart-price { color: #f56c6c; font-weight: 700; }
.cart-footer { display: flex; align-items: center; justify-content: space-between; background: #fff; padding: 14px; border-radius: 8px; margin-top: 10px; }
.total { color: #f56c6c; font-size: 20px; font-weight: 700; }
.sub { font-size: 11px; color: #999; margin-top: 4px; }
</style>
