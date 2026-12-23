<template>
  <div class="address-page">
    <div class="page-head">
      <span class="page-title">收货地址</span>
      <el-tooltip v-if="list.length >= MAX" content="已达地址数量上限（10 条）" placement="top">
        <span class="add-disabled-wrap" aria-disabled="true">
          <el-button class="add-btn glass-btn-primary" disabled>新增地址</el-button>
        </span>
      </el-tooltip>
      <el-button v-else class="add-btn glass-btn-primary" @click="goAdd">新增地址</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <div v-else-if="loadFailed" class="load-error glass-readability-island">
      <span class="load-error-text">地址加载失败，请稍后重试</span>
      <el-button type="primary" class="glass-btn-primary" @click="load">重新加载</el-button>
    </div>
    <el-empty v-else-if="!list.length" description="暂无收货地址">
      <el-button type="primary" class="glass-btn-primary" @click="goAdd">新增地址</el-button>
    </el-empty>
    <div v-else class="address-list">
      <div
        v-for="a in list"
        :key="a.addressId"
        class="address-card glass-card"
        :class="{ 'is-selected': mode === 'select' && selectedId === a.addressId }"
        :role="mode === 'select' ? 'button' : undefined"
        :tabindex="mode === 'select' ? 0 : undefined"
        @click="onCardClick(a)"
        @keyup.enter="mode === 'select' && onCardClick(a)"
      >
        <div class="addr-island glass-readability-island">
          <div class="addr-line">
            <span class="addr-name">{{ a.receiverName }}</span>
            <span class="addr-phone">{{ maskPhone(a.receiverPhone) }}</span>
            <el-tag v-if="isDefault(a)" size="small" type="success" class="addr-default">默认</el-tag>
          </div>
          <div class="addr-detail">{{ a.receiverAddress }}</div>
        </div>
        <div class="address-ops" @click.stop>
          <el-button class="glass-btn-secondary" @click="goEdit(a)">编辑</el-button>
          <el-button v-if="!isDefault(a)" class="glass-btn-secondary" @click="handleDefault(a)">设为默认</el-button>
          <el-button class="glass-btn-secondary glass-btn-danger" @click="handleDelete(a)">删除</el-button>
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
.address-page { padding: 0 0 4px; }
.page-head { display: flex; align-items: center; justify-content: space-between; gap: var(--glass-space-2); margin: var(--glass-space-2) var(--glass-space-1) var(--glass-space-3); }
.page-title { font-family: var(--glass-font-display); font-size: var(--glass-fs-lg); font-weight: 600; color: var(--glass-brand-deep); letter-spacing: var(--glass-ls-wide); }
.add-disabled-wrap { display: inline-block; }
.add-disabled-wrap :deep(.el-button.is-disabled) {
  background: var(--glass-surface-solid);
  border-color: var(--glass-border-strong);
  color: var(--glass-text-muted);
  opacity: 1;
}

/* 加载失败态：实底错误提示 + 胶囊重试 */
.load-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--glass-space-3);
  padding: var(--glass-space-6) var(--glass-space-4);
  background: var(--glass-danger-bg);
  border: 1px solid var(--glass-border-strong);
  border-radius: var(--glass-radius-md);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.load-error-text { font-size: var(--glass-fs-base); color: var(--glass-danger); font-weight: 600; text-align: center; }

.address-card { padding: var(--glass-space-3); margin-bottom: var(--glass-space-3); -webkit-backdrop-filter: none; backdrop-filter: none; }
/* 选中态 Tinted Glass 折射边 */
.address-card.is-selected {
  background: var(--glass-tinted-bg);
  background-image: var(--glass-specular), var(--glass-tex-lens);
  border: 2px solid var(--glass-brand);
  box-shadow: var(--glass-shadow-sm), var(--glass-edge-highlight), 0 0 0 2px var(--glass-tinted-bg);
}
.addr-island { padding: var(--glass-space-3); -webkit-backdrop-filter: none; backdrop-filter: none; }
.addr-line { display: flex; align-items: center; gap: var(--glass-space-2); }
.addr-name { font-size: var(--glass-fs-md); font-weight: 600; color: var(--glass-text); }
.addr-phone { font-size: var(--glass-fs-base); color: var(--glass-text-secondary); }
.addr-default { margin-left: auto; border-radius: var(--glass-radius-pill); background: var(--glass-tag-success-bg); border: 1px solid var(--glass-border); color: var(--glass-success); }
.addr-detail { font-size: var(--glass-fs-base); color: var(--glass-text-secondary); margin-top: var(--glass-space-2); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.address-ops { display: flex; flex-wrap: wrap; align-items: center; gap: var(--glass-space-2); justify-content: flex-end; margin-top: var(--glass-space-3); border-top: 1px solid var(--glass-border-strong); padding-top: var(--glass-space-3); }
.glass-btn-secondary {
  height: var(--glass-touch-min);
  min-height: var(--glass-touch-min);
  padding: 0 var(--glass-space-4);
  border-radius: var(--glass-radius-pill);
  background: var(--glass-surface-solid);
  border: 1px solid var(--glass-border-strong);
  color: var(--glass-brand-deep);
  font-size: var(--glass-fs-sm);
  font-weight: 600;
  box-shadow: var(--glass-edge-highlight);
}
.glass-btn-danger { color: var(--glass-danger); }
.selected-mark { color: var(--glass-brand-deep); font-weight: 700; margin-left: var(--glass-space-1); }
.limit-tip {
  font-size: var(--glass-fs-sm);
  color: var(--glass-text-secondary);
  background: var(--glass-surface-solid);
  border-radius: var(--glass-radius-sm);
  text-align: center;
  margin-top: var(--glass-space-2);
  padding: var(--glass-space-2);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
</style>
