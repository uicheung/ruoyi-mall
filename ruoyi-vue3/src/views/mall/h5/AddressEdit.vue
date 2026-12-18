<template>
  <div class="address-edit-page">
    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else>
      <div class="ae-block">
        <div class="ae-block-title">{{ isEdit ? '编辑地址' : '新增地址' }}</div>
        <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
          <el-form-item label="收货人" prop="receiverName">
            <el-input v-model="form.receiverName" placeholder="请输入收货人" maxlength="20" />
          </el-form-item>
          <el-form-item label="手机号" prop="receiverPhone">
            <el-input v-model="form.receiverPhone" placeholder="请输入收货手机号" maxlength="11" />
          </el-form-item>
          <el-form-item label="详细地址" prop="receiverAddress">
            <el-input v-model="form.receiverAddress" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="请输入详细收货地址" />
          </el-form-item>
          <el-form-item label="设为默认" prop="isDefault">
            <el-switch v-model="form.isDefault" />
            <span class="ae-switch-tip">取消后本条不再是默认</span>
          </el-form-item>
        </el-form>
      </div>
      <el-button type="primary" class="ae-submit song-btn-primary" :loading="submitting" :disabled="submitting" @click="submit">{{ isEdit ? '保存修改' : '保存地址' }}</el-button>
      <el-button class="ae-cancel" @click="cancel">取消</el-button>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAddress, createAddress, updateAddress } from '@/api/mall/address'
import useSettingsStore from '@/store/modules/settings'

const route = useRoute()
const router = useRouter()
const settingsStore = useSettingsStore()
const isEdit = computed(() => !!route.params.id)
const loading = ref(isEdit.value)
const submitting = ref(false)
const formRef = ref()
const form = ref({ receiverName: '', receiverPhone: '', receiverAddress: '', isDefault: false })

const backQuery = computed(() => route.query.mode === 'select' ? { mode: 'select' } : {})

function backToList() {
  router.push({ path: '/m/address', query: backQuery.value })
}

const rules = {
  receiverName: [{ required: true, message: '请输入收货人', trigger: 'blur' }],
  receiverPhone: [
    { required: true, message: '请输入收货手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  receiverAddress: [{ required: true, message: '请输入详细收货地址', trigger: 'blur' }]
}

function load() {
  if (!isEdit.value) return
  loading.value = true
  getAddress(route.params.id).then(res => {
    const data = res.data || res || {}
    form.value = {
      receiverName: data.receiverName || '',
      receiverPhone: data.receiverPhone || '',
      receiverAddress: data.receiverAddress || '',
      isDefault: data.isDefault === true || data.isDefault === 1
    }
  }).catch(() => { ElMessage.error('地址加载失败') })
    .finally(() => { loading.value = false })
}

function submit() {
  formRef.value.validate(valid => {
    if (!valid) return
    submitting.value = true
    const payload = {
      receiverName: form.value.receiverName.trim(),
      receiverPhone: form.value.receiverPhone.trim(),
      receiverAddress: form.value.receiverAddress.trim(),
      isDefault: form.value.isDefault
    }
    const req = isEdit.value
      ? updateAddress(route.params.id, payload)
      : createAddress(payload)
    req.then(() => {
      ElMessage.success(isEdit.value ? '地址已更新' : '地址已添加')
      backToList()
    }).catch(() => { ElMessage.error('保存失败，请稍后重试') })
      .finally(() => { submitting.value = false })
  })
}

function cancel() {
  ElMessageBox.confirm('放弃修改并返回地址列表？', '提示', { type: 'warning' })
    .then(backToList)
    .catch(() => {})
}

onMounted(() => {
  settingsStore.setTitle(isEdit.value ? '编辑地址' : '新增地址')
  load()
})
</script>

<style scoped>
.address-edit-page { padding: 4px; }
.ae-block { background: var(--song-bg-paper); background-image: var(--song-tex-paper); padding: 14px; border-radius: var(--song-radius-md); margin-bottom: 10px; }
.ae-block-title { font-family: var(--song-font-serif); font-size: 14px; font-weight: 600; margin-bottom: 14px; color: var(--song-ink-dai); }
.ae-switch-tip { font-size: 12px; color: var(--song-ink-muted); margin-left: 10px; }
.ae-submit { width: 100%; }
.ae-cancel { width: 100%; margin: 10px 0 0; }
</style>
