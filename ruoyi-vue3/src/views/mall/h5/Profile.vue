<template>
  <div class="profile-page">
    <div class="profile-head">
      <div class="avatar">{{ (info.nickName || memberStore.nickName || '会').slice(0, 1) }}</div>
      <div class="head-info">
        <div class="nick">{{ info.nickName || memberStore.nickName || '商城会员' }}</div>
        <div class="phone">{{ maskPhone(info.phone) }}</div>
      </div>
    </div>

    <div class="quick-row glass-card" @click="$router.push('/m/orders')">
      <span class="quick-text glass-readability-island">我的订单</span><span class="arrow">›</span>
    </div>
    <div class="quick-row glass-card" @click="$router.push('/m/cart')">
      <span class="quick-text glass-readability-island">购物车</span><span class="arrow">›</span>
    </div>
    <div class="quick-row glass-card" @click="$router.push('/m/address')">
      <span class="quick-text glass-readability-island">地址管理</span><span class="arrow">›</span>
    </div>

    <el-button class="logout-btn glass-btn-secondary" @click="handleLogout">退出登录</el-button>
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
.profile-page { padding: 0 0 4px; }

/* §5.15 会员头卡：深色 Tinted Glass 替代旧木纹 */
.profile-head {
  display: flex;
  align-items: center;
  gap: var(--glass-space-4);
  background-color: var(--glass-tinted-deep-bg);
  background-image: var(--glass-specular), var(--glass-tex-lens);
  -webkit-backdrop-filter: blur(var(--glass-blur-md)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur-md)) saturate(var(--glass-saturate));
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow-md), var(--glass-edge-highlight);
  padding: var(--glass-space-5);
  border-radius: var(--glass-radius-lg);
  color: var(--glass-text-on-brand);
}
.avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: var(--glass-clear-bg);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-edge-highlight);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--glass-fs-xl);
  color: var(--glass-text-on-brand);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.head-info {
  background: var(--glass-surface-solid-strong);
  border-radius: var(--glass-radius-sm);
  padding: var(--glass-space-2) var(--glass-space-3);
  flex: 1;
  min-width: 0;
  color: var(--glass-text);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
/* 会员名/手机号在实底上高对比，深色头卡上采用 --glass-text-on-brand 语义 */
.nick { font-family: var(--glass-font-display); font-size: var(--glass-fs-lg); font-weight: 600; color: var(--glass-text-on-brand); background: var(--glass-tinted-deep-bg); display: inline-block; padding: 0 var(--glass-space-2); border-radius: var(--glass-radius-xs); }
.phone { font-size: var(--glass-fs-base); color: var(--glass-text-on-brand); background: var(--glass-tinted-deep-bg); display: inline-block; padding: 0 var(--glass-space-2); margin-top: var(--glass-space-1); border-radius: var(--glass-radius-xs); }

.quick-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--glass-space-3);
  padding: var(--glass-space-3);
  margin-top: var(--glass-space-3);
  font-size: var(--glass-fs-base);
  cursor: pointer;
  min-height: var(--glass-touch-min);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.quick-text {
  flex: 1;
  padding: var(--glass-space-3) var(--glass-space-4);
  color: var(--glass-text);
  font-weight: 600;
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.arrow { color: var(--glass-text-muted); font-size: var(--glass-fs-lg); padding-right: var(--glass-space-2); }
/* 退出登录显式 --glass-danger 实底文字 */
.logout-btn {
  width: 100%;
  margin-top: var(--glass-space-5);
  background: var(--glass-surface-solid);
  border: 1px solid var(--glass-border-strong);
  border-radius: var(--glass-radius-pill);
  color: var(--glass-danger);
  font-weight: 600;
  box-shadow: var(--glass-edge-highlight);
}
.logout-btn:hover,
.logout-btn:focus { color: var(--glass-danger); background: var(--glass-danger-bg); border-color: var(--glass-danger); }
</style>
