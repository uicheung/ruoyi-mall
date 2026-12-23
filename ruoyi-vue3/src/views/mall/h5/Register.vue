<template>
  <div class="auth-page">
    <div class="auth-title">会员注册</div>
    <div class="auth-island glass-readability-island">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="0" @keyup.enter="handleRegister">
        <el-form-item prop="phone">
          <el-input v-model="form.phone" placeholder="手机号" maxlength="11" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" show-password />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="glass-btn-primary" style="width:100%" :loading="loading" @click="handleRegister">注 册</el-button>
        </el-form-item>
      </el-form>
    </div>
    <div class="auth-link">
      已有账号？<router-link to="/m/login">去登录</router-link>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/mall/member'
import useMemberStore from '@/store/modules/member'

const router = useRouter()
const memberStore = useMemberStore()
const formRef = ref()
const loading = ref(false)
const form = ref({ phone: '', password: '', confirmPassword: '' })

const rules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== form.value.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

function handleRegister() {
  formRef.value.validate(valid => {
    if (!valid) return
    loading.value = true
    register({ phone: form.value.phone, password: form.value.password })
      .then(() => {
        ElMessage.success('注册成功')
        // 注册成功后用同一凭据建立会员登录态
        return memberStore.login({ phone: form.value.phone, password: form.value.password })
      })
      .then(() => router.push('/m/home'))
      .catch(() => {})
      .finally(() => { loading.value = false })
  })
}
</script>

<style scoped>
/* 该页不显示 Dock，底部留白改用 env(safe-area-inset-bottom) */
.auth-page {
  max-width: 360px;
  margin: var(--glass-space-8) auto 0;
  padding: var(--glass-space-6) var(--glass-space-5) calc(var(--glass-space-6) + env(safe-area-inset-bottom));
  border-radius: var(--glass-radius-lg);
  background-color: var(--glass-regular-bg);
  background-image: var(--glass-specular), var(--glass-tex-lens);
  -webkit-backdrop-filter: blur(var(--glass-blur-lg)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur-lg)) saturate(var(--glass-saturate));
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow-md), var(--glass-edge-highlight);
}
.auth-title {
  text-align: center;
  font-size: var(--glass-fs-xl);
  font-weight: 600;
  margin-bottom: var(--glass-space-6);
  color: var(--glass-brand-deep);
  font-family: var(--glass-font-display);
  letter-spacing: var(--glass-ls-wide);
  background: var(--glass-surface-solid);
  border-radius: var(--glass-radius-sm);
  padding: var(--glass-space-2) var(--glass-space-4);
}
.auth-island { padding: var(--glass-space-3); -webkit-backdrop-filter: none; backdrop-filter: none; }
.auth-island :deep(.el-input__wrapper),
.auth-island :deep(.el-textarea__inner) {
  background-color: var(--glass-surface-solid-strong);
  border: 1px solid var(--glass-border-strong);
  border-radius: var(--glass-radius-sm);
  box-shadow: none;
  min-height: var(--glass-touch-min);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.auth-island :deep(.el-input__wrapper:hover),
.auth-island :deep(.el-input__wrapper.is-focus) { border-color: var(--glass-brand); box-shadow: 0 0 0 3px rgba(104, 184, 200, 0.20); }
/* 密码显隐热区 ≥44px */
.auth-island :deep(.el-input__password) { width: var(--glass-touch-min); height: var(--glass-touch-min); color: var(--glass-text-secondary); }
/* 校验错误（含确认密码不一致）：实底高对比 */
.auth-island :deep(.el-form-item.is-error .el-input__wrapper) { border-color: var(--glass-danger); }
.auth-island :deep(.el-form-item__error) {
  color: var(--glass-danger);
  background: var(--glass-surface-solid-strong);
  border-radius: var(--glass-radius-xs);
  padding: 0 var(--glass-space-1);
  font-size: var(--glass-fs-sm);
}
.auth-link { text-align: center; font-size: var(--glass-fs-base); color: var(--glass-text-secondary); margin-top: var(--glass-space-4); }
.auth-link a { color: var(--glass-brand-deep); }
</style>
