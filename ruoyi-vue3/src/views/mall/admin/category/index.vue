<template>
  <div class="app-container">
    <el-form :inline="true" :model="queryParams" class="demo-form-inline">
      <el-form-item label="类目名称">
        <el-input v-model="queryParams.categoryName" placeholder="请输入类目名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd">新增类目</el-button>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="类目ID" prop="categoryId" width="90" />
      <el-table-column label="类目名称" prop="categoryName" />
      <el-table-column label="父类目ID" prop="parentId" width="100" />
      <el-table-column label="排序" prop="orderNum" width="80" />
      <el-table-column label="状态" prop="status" width="90">
        <template #default="{ row }">
          <el-tag :type="String(row.status) === '0' ? 'success' : 'info'" size="small">
            {{ String(row.status) === '0' ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="160">
        <template #default="{ row }">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(row)">编辑</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination :total="total" :page="queryParams.pageNum" :limit="queryParams.pageSize" @pagination="handlePagination" />

    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="类目名称" prop="categoryName">
          <el-input v-model="form.categoryName" placeholder="请输入类目名称" />
        </el-form-item>
        <el-form-item label="父类目ID" prop="parentId">
          <el-input-number v-model="form.parentId" :min="0" />
        </el-form-item>
        <el-form-item label="排序" prop="orderNum">
          <el-input-number v-model="form.orderNum" :min="0" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio label="0">正常</el-radio>
            <el-radio label="1">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="open = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listCategory, addCategory, updateCategory, delCategory } from '@/api/mall/catalog'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const title = ref('')
const open = ref(false)
const formRef = ref()
const queryParams = reactive({ pageNum: 1, pageSize: 10, categoryName: '' })
const form = ref({})

const rules = {
  categoryName: [{ required: true, message: '请输入类目名称', trigger: 'blur' }]
}

function getList() {
  loading.value = true
  listCategory(queryParams).then(res => { list.value = res.rows || []; total.value = res.total || 0 })
    .finally(() => { loading.value = false })
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { queryParams.categoryName = ''; handleQuery() }
function handlePagination({ page, limit }) { queryParams.pageNum = page; queryParams.pageSize = limit; getList() }

function reset() { form.value = { parentId: 0, orderNum: 0, status: '0' } }
function handleAdd() { reset(); title.value = '新增类目'; open.value = true }
function handleUpdate(row) { form.value = { ...row }; title.value = '编辑类目'; open.value = true }

function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) return
    const req = form.value.categoryId ? updateCategory(form.value) : addCategory(form.value)
    req.then(() => { ElMessage.success(form.value.categoryId ? '修改成功' : '新增成功'); open.value = false; getList() })
      .catch(() => {})
  })
}

function handleDelete(row) {
  ElMessageBox.confirm('确认删除类目「' + row.categoryName + '」？', '警告', { type: 'warning' }).then(() => {
    delCategory(row.categoryId).then(() => { ElMessage.success('删除成功'); getList() }).catch(() => {})
  }).catch(() => {})
}

getList()
</script>
