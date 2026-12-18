<template>
  <div class="app-container">
    <el-form :inline="true" :model="queryParams">
      <el-form-item label="手机号">
        <el-input v-model="queryParams.phone" placeholder="请输入手机号" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="会员ID" prop="memberId" width="100" />
      <el-table-column label="手机号" prop="phone" min-width="140" />
      <el-table-column label="昵称" prop="nickName" min-width="120" />
      <el-table-column label="头像" width="80">
        <template #default="{ row }">
          <el-avatar v-if="row.avatar" :src="row.avatar" :size="36" />
          <el-avatar v-else :size="36">{{ (row.nickName || '会').slice(0, 1) }}</el-avatar>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="String(row.status) === '0' ? 'success' : 'info'" size="small">
            {{ String(row.status) === '0' ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="最后登录" prop="loginDate" min-width="160" />
      <el-table-column label="操作" align="center" width="100">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination :total="total" :page="queryParams.pageNum" :limit="queryParams.pageSize" @pagination="handlePagination" />

    <el-dialog title="会员详情（只读）" v-model="detailOpen" width="460px" append-to-body>
      <div class="detail-line"><span class="label">会员ID：</span>{{ detail.memberId }}</div>
      <div class="detail-line"><span class="label">手机号：</span>{{ detail.phone }}</div>
      <div class="detail-line"><span class="label">昵称：</span>{{ detail.nickName }}</div>
      <div class="detail-line"><span class="label">状态：</span>{{ String(detail.status) === '0' ? '正常' : '停用' }}</div>
      <div class="detail-line"><span class="label">最后登录：</span>{{ detail.loginDate }}</div>
      <template #footer><el-button @click="detailOpen = false">关 闭</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { listMember, getMember } from '@/api/mall/member'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const detailOpen = ref(false)
const detail = ref({})
const queryParams = reactive({ pageNum: 1, pageSize: 10, phone: '' })

function getList() {
  loading.value = true
  listMember(queryParams).then(res => { list.value = res.rows || []; total.value = res.total || 0 })
    .finally(() => { loading.value = false })
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { queryParams.phone = ''; handleQuery() }
function handlePagination({ page, limit }) { queryParams.pageNum = page; queryParams.pageSize = limit; getList() }

function openDetail(row) {
  getMember(row.memberId).then(res => { detail.value = res || {}; detailOpen.value = true }).catch(() => {})
}

getList()
</script>

<style scoped>
.detail-line { font-size: 13px; padding: 6px 0; }
.label { color: #909399; }
</style>
