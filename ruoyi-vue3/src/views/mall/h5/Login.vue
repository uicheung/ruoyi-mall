<template>
  <div class="auth-page">
    <div class="auth-title song-title">会员登录</div>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="0" @keyup.enter="handleLogin">
      <el-form-item prop="phone">
        <el-input v-model="form.phone" placeholder="手机号" maxlength="11" />
      </el-form-item>
      <el-form-item prop="password">
        <el-input v-model="form.password" type="password" placeholder="密码" show-password />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" class="song-btn-primary" style="width:100%" :loading="loading" @click="handleLogin">登 录</el-button>
      </el-form-item>
    </el-form>
    <div class="auth-link">
      还没有账号？<router-link to="/m/register">立即注册</router-link>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import useMemberStore from '@/store/modules/member'

const route = useRoute()
const router = useRouter()
const memberStore = useMemberStore()
const formRef = ref()
const loading = ref(false)
const redirect = ref('/m/home')
const form = ref({ phone: '', password: '' })

const rules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

watch(() => route.query.redirect, v => { redirect.value = v || '/m/home' }, { immediate: true })

function handleLogin() {
  formRef.value.validate(valid => {
    if (!valid) return
    loading.value = true
    memberStore.login({ phone: form.value.phone, password: form.value.password })
      .then(() => router.push(redirect.value))
      .catch(() => {})
      .finally(() => { loading.value = false })
  })
}
</script>

<style scoped>
.auth-page { max-width: 360px; margin: 30px auto; background: var(--song-bg-paper); background-image: var(--song-tex-glaze); padding: 24px 20px; border-radius: var(--song-radius-md); }
.auth-title { text-align: center; font-size: 20px; font-weight: 600; margin-bottom: 24px; }
.auth-link { text-align: center; font-size: 13px; color: var(--song-ink-soft); margin-top: 8px; }
.auth-link a { color: var(--song-brand-celadon-deep); }
</style>
