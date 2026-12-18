<template>
  <div class="app-container">
    <el-form :inline="true" :model="queryParams">
      <el-form-item label="商品名称">
        <el-input v-model="queryParams.productName" placeholder="请输入商品名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="类目">
        <el-select v-model="queryParams.categoryId" placeholder="全部类目" clearable style="width:160px">
          <el-option v-for="c in categories" :key="c.categoryId" :label="c.categoryName" :value="c.categoryId" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:120px">
          <el-option label="上架" value="0" />
          <el-option label="下架" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd">新增商品</el-button>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="商品ID" prop="productId" width="90" />
      <el-table-column label="主图" width="80">
        <template #default="{ row }">
          <el-image :src="row.image" style="width:50px;height:50px" fit="cover">
            <template #error><div class="img-err">无图</div></template>
          </el-image>
        </template>
      </el-table-column>
      <el-table-column label="商品名称" prop="productName" min-width="140" />
      <el-table-column label="类目ID" prop="categoryId" width="90" />
      <el-table-column label="单价" prop="price" width="90" />
      <el-table-column label="库存" prop="quantity" width="90" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="String(row.status) === '0' ? 'success' : 'info'" size="small">
            {{ String(row.status) === '0' ? '上架' : '下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" min-width="180">
        <template #default="{ row }">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(row)">编辑</el-button>
          <el-button link :type="String(row.status) === '0' ? 'warning' : 'success'" @click="toggleStatus(row)">
            {{ String(row.status) === '0' ? '下架' : '上架' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination :total="total" :page="queryParams.pageNum" :limit="queryParams.pageSize" @pagination="handlePagination" />

    <goods-form v-model="formOpen" :form="form" :title="formTitle" :categories="categories" @submit="submitForm" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import GoodsForm from './GoodsForm.vue'
import { listProduct, addProduct, updateProduct, changeProductStatus } from '@/api/mall/catalog'
import { listCategory } from '@/api/mall/catalog'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const categories = ref([])
const formOpen = ref(false)
const formTitle = ref('')
const form = ref({})
const queryParams = reactive({ pageNum: 1, pageSize: 10, productName: '', categoryId: '', status: '' })

function getList() {
  loading.value = true
  listProduct(queryParams).then(res => { list.value = res.rows || []; total.value = res.total || 0 })
    .finally(() => { loading.value = false })
}
function loadCategories() {
  listCategory({ pageNum: 1, pageSize: 100 }).then(res => { categories.value = res.rows || [] }).catch(() => {})
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { queryParams.productName = ''; queryParams.categoryId = ''; queryParams.status = ''; handleQuery() }
function handlePagination({ page, limit }) { queryParams.pageNum = page; queryParams.pageSize = limit; getList() }

function handleAdd() {
  form.value = { status: '1', price: 0 }
  formTitle.value = '新增商品（默认下架）'
  formOpen.value = true
}
function handleUpdate(row) { form.value = { ...row }; formTitle.value = '编辑商品'; formOpen.value = true }

function submitForm(data) {
  const req = data.productId ? updateProduct(data) : addProduct(data)
  req.then(() => {
    ElMessage.success(data.productId ? '修改成功' : '新增成功（当前为下架）')
    formOpen.value = false
    getList()
  }).catch(() => {})
}

function toggleStatus(row) {
  const next = String(row.status) === '0' ? '1' : '0'
  const tip = next === '0' ? '上架后用户端可见，确认上架？' : '下架后用户端不再展示，确认下架？'
  ElMessageBox.confirm(tip, '提示', { type: 'warning' }).then(() => {
    changeProductStatus(row.productId, next).then(() => {
      ElMessage.success(next === '0' ? '已上架' : '已下架')
      getList()
    }).catch(() => {})
  }).catch(() => {})
}

onMounted(() => { getList(); loadCategories() })
</script>

<style scoped>
.img-err { width: 50px; height: 50px; display: flex; align-items: center; justify-content: center; background: #f5f5f5; color: #bbb; font-size: 12px; }
</style>
