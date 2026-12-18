<template>
  <div class="auth-page">
    <div class="auth-title song-title">会员注册</div>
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
        <el-button type="primary" class="song-btn-primary" style="width:100%" :loading="loading" @click="handleRegister">注 册</el-button>
      </el-form-item>
    </el-form>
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
.auth-page { max-width: 360px; margin: 30px auto; background: var(--song-bg-paper); background-image: var(--song-tex-glaze); padding: 24px 20px; border-radius: var(--song-radius-md); }
.auth-title { text-align: center; font-size: 20px; font-weight: 600; margin-bottom: 24px; }
.auth-link { text-align: center; font-size: 13px; color: var(--song-ink-soft); margin-top: 8px; }
.auth-link a { color: var(--song-brand-celadon-deep); }
</style>
