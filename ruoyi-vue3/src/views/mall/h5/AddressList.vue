<template>
  <div class="address-page">
    <div class="page-head">
      <span class="page-title">收货地址</span>
      <el-tooltip v-if="list.length >= MAX" content="已达地址数量上限（10 条）" placement="top">
        <span class="add-disabled-wrap" aria-disabled="true">
          <el-button class="add-btn song-btn-primary" size="small" disabled>新增地址</el-button>
        </span>
      </el-tooltip>
      <el-button v-else class="add-btn song-btn-primary" size="small" @click="goAdd">新增地址</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <el-empty v-else-if="loadFailed" description="地址加载失败">
      <el-button type="primary" @click="load">重新加载</el-button>
    </el-empty>
    <el-empty v-else-if="!list.length" description="暂无收货地址">
      <el-button type="primary" @click="goAdd">新增地址</el-button>
    </el-empty>
    <div v-else class="address-list">
      <div
        v-for="a in list"
        :key="a.addressId"
        class="address-card"
        :class="{ 'is-selected': mode === 'select' && selectedId === a.addressId }"
        :role="mode === 'select' ? 'button' : undefined"
        :tabindex="mode === 'select' ? 0 : undefined"
        @click="onCardClick(a)"
        @keyup.enter="mode === 'select' && onCardClick(a)"
      >
        <div class="addr-line">
          <span class="addr-name">{{ a.receiverName }}</span>
          <span class="addr-phone">{{ maskPhone(a.receiverPhone) }}</span>
          <el-tag v-if="isDefault(a)" size="small" type="success" class="addr-default">默认</el-tag>
        </div>
        <div class="addr-detail">{{ a.receiverAddress }}</div>
        <div class="address-ops" @click.stop>
          <el-button size="small" @click="goEdit(a)">编辑</el-button>
          <el-button v-if="!isDefault(a)" size="small" @click="handleDefault(a)">设为默认</el-button>
          <el-button size="small" type="danger" plain @click="handleDelete(a)">删除</el-button>
          <span v-if="mode === 'select' && selectedId === a.addressId" class="selected-mark">✓</span>
        </div>
      </div>
    </div>
    <div v-if="list.length >= MAX" class="limit-tip">最多可添加 {{ MAX }} 个收货地址</div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listMyAddresses, deleteAddress, setDefaultAddress } from '@/api/mall/address'

const MAX = 10

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const loadFailed = ref(false)
const list = ref([])
const selectedId = ref(null)

const mode = computed(() => route.query.mode === 'select' ? 'select' : 'normal')

function isDefault(a) {
  return a.isDefault === true || a.isDefault === 1
}

function maskPhone(p) {
  if (!p) return ''
  return String(p).replace(/(\d{3})\d{4}(\d{4})/, '$1****$2')
}

function load() {
  loading.value = true
  loadFailed.value = false
  listMyAddresses().then(res => {
    list.value = res.data || res.rows || []
  }).catch(() => {
    loadFailed.value = true
    ElMessage.error('地址加载失败')
  }).finally(() => { loading.value = false })
}

function goAdd() {
  router.push({ path: '/m/address/edit', query: mode.value === 'select' ? { mode: 'select' } : {} })
}

function goEdit(a) {
  router.push({ path: '/m/address/edit/' + a.addressId, query: mode.value === 'select' ? { mode: 'select' } : {} })
}

function onCardClick(a) {
  if (mode.value !== 'select') return
  selectedId.value = a.addressId
  router.replace({ path: '/m/checkout', query: { addressId: a.addressId } })
}

function handleDefault(a) {
  setDefaultAddress(a.addressId).then(() => {
    ElMessage.success('已设为默认地址')
    load()
  }).catch(() => { ElMessage.error('操作失败，请稍后重试') })
}

function handleDelete(a) {
  const extra = isDefault(a) ? '删除后系统将自动把其他地址设为默认。' : ''
  ElMessageBox.confirm(
    `确定删除「${a.receiverName} · ${maskPhone(a.receiverPhone)}」这个地址吗？${extra}`,
    '提示',
    { type: 'warning' }
  ).then(() => {
    return deleteAddress(a.addressId).then(() => {
      ElMessage.success('地址已删除')
      load()
    }).catch(() => { ElMessage.error('操作失败，请稍后重试') })
  }).catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.address-page { padding: 4px; }
.page-head { display: flex; align-items: center; justify-content: space-between; margin: 6px 2px 10px; }
.page-title { font-family: var(--song-font-serif); font-size: 18px; font-weight: 600; color: var(--song-ink-dai); }
.add-disabled-wrap { display: inline-block; }
.add-disabled-wrap :deep(.el-button.is-disabled) { color: var(--song-ink-muted); opacity: .7; }
.address-card { background: var(--song-bg-paper); background-image: var(--song-tex-paper); border-radius: var(--song-radius-md); padding: 12px; margin-bottom: 10px; }
.address-card.is-selected { border: 1px solid var(--song-brand-celadon-deep); background-color: var(--song-bg-glass); }
.addr-line { display: flex; align-items: center; gap: 8px; }
.addr-name { font-size: 14px; font-weight: 600; }
.addr-phone { font-size: 13px; color: var(--song-ink-soft); }
.addr-default { margin-left: auto; }
.addr-detail { font-size: 13px; color: var(--song-ink-soft); margin-top: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.address-ops { display: flex; align-items: center; gap: 8px; justify-content: flex-end; margin-top: 10px; border-top: 1px solid var(--song-divider); padding-top: 10px; }
.selected-mark { color: var(--song-brand-celadon-deep); font-weight: 700; margin-left: 4px; }
.limit-tip { font-size: 12px; color: var(--song-ink-muted); text-align: center; margin-top: 8px; }
</style>
