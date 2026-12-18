<template>
  <div class="profile-page">
    <div class="profile-head">
      <div class="avatar">{{ (info.nickName || memberStore.nickName || '会').slice(0, 1) }}</div>
      <div class="head-info">
        <div class="nick">{{ info.nickName || memberStore.nickName || '商城会员' }}</div>
        <div class="phone">{{ maskPhone(info.phone) }}</div>
      </div>
    </div>

    <div class="quick-row" @click="$router.push('/m/orders')">
      <span>我的订单</span><span class="arrow">›</span>
    </div>
    <div class="quick-row" @click="$router.push('/m/cart')">
      <span>购物车</span><span class="arrow">›</span>
    </div>
    <div class="quick-row" @click="$router.push('/m/address')">
      <span>地址管理</span><span class="arrow">›</span>
    </div>

    <el-button class="logout-btn" type="danger" plain @click="handleLogout">退出登录</el-button>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import useMemberStore from '@/store/modules/member'

const router = useRouter()
const memberStore = useMemberStore()
const info = ref({})

function maskPhone(p) {
  if (!p) return ''
  return String(p).replace(/(\d{3})\d{4}(\d{4})/, '$1****$2')
}

function load() {
  memberStore.getInfo().then(res => { info.value = res.data || res || {} }).catch(() => {})
}

function handleLogout() {
  ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' }).then(() => {
    memberStore.logout().then(() => {
      ElMessage.success('已退出登录')
      router.push('/m/home')
    })
  }).catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.profile-page { padding: 4px; }
.profile-head { display: flex; align-items: center; gap: 14px; background-color: var(--song-ink-dai); background-image: var(--song-tex-dai); padding: 20px; border-radius: var(--song-radius-md); color: var(--song-bg-paper); }
.avatar { width: 56px; height: 56px; border-radius: 50%; background: rgba(243,240,232,.25); box-shadow: var(--song-shadow-inset); display: flex; align-items: center; justify-content: center; font-size: 24px; }
.nick { font-family: var(--song-font-serif); font-size: 18px; font-weight: 600; }
.phone { font-size: 13px; opacity: .9; margin-top: 4px; }
.quick-row { display: flex; align-items: center; justify-content: space-between; background: var(--song-bg-paper); padding: 14px; margin-top: 10px; border-radius: var(--song-radius-md); font-size: 14px; cursor: pointer; }
.arrow { color: var(--song-ink-muted); font-size: 18px; }
.logout-btn { width: 100%; margin-top: 20px; color: var(--song-bg-paper) }
</style>
