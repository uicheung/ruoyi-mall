<template>
  <div class="app-container">
    <el-form :inline="true" :model="queryParams">
      <el-form-item label="商品ID">
        <el-input v-model="queryParams.productId" placeholder="请输入商品ID" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="商品ID" prop="productId" width="100" />
      <el-table-column label="商品名称" prop="productName" min-width="160" />
      <el-table-column label="可用库存" prop="quantity" width="120">
        <template #default="{ row }">
          <span :class="{ 'stock-low': Number(row.quantity) < 10 }">
            {{ row.quantity }}
            <el-tag v-if="Number(row.quantity) < 10" type="danger" size="small">库存不足</el-tag>
          </span>
        </template>
      </el-table-column>
      <el-table-column label="更新时间" prop="updateTime" min-width="160" />
      <el-table-column label="操作" align="center" width="220">
        <template #default="{ row }">
          <el-button link type="primary" @click="openAdjust(row)">调整库存</el-button>
          <el-button link type="warning" @click="openLogs(row)">库存流水</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination :total="total" :page="queryParams.pageNum" :limit="queryParams.pageSize" @pagination="handlePagination" />

    <el-dialog title="手工调整库存" v-model="adjustOpen" width="460px" append-to-body>
      <el-form ref="adjustRef" :model="adjustForm" :rules="adjustRules" label-width="90px">
        <el-form-item label="商品">
          <span>{{ adjustForm.productName }}</span>
        </el-form-item>
        <el-form-item label="目标库存" prop="quantity">
          <el-input-number v-model="adjustForm.quantity" :min="0" />
        </el-form-item>
        <el-form-item label="调整原因" prop="remark">
          <el-input v-model="adjustForm.remark" type="textarea" :rows="3" placeholder="请输入调整原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitAdjust">确 定</el-button>
        <el-button @click="adjustOpen = false">取 消</el-button>
      </template>
    </el-dialog>

    <stock-log v-model="logOpen" :product-id="logProductId" />
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import StockLog from './StockLog.vue'
import { listInventory, adjustInventory } from '@/api/mall/inventory'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const queryParams = reactive({ pageNum: 1, pageSize: 10, productId: '' })
const adjustOpen = ref(false)
const adjustRef = ref()
const adjustForm = ref({ productId: null, productName: '', quantity: 0, remark: '' })
const logOpen = ref(false)
const logProductId = ref(null)

const adjustRules = {
  quantity: [{ required: true, message: '请输入目标库存', trigger: 'blur' }]
}

function getList() {
  loading.value = true
  listInventory(queryParams).then(res => { list.value = res.rows || []; total.value = res.total || 0 })
    .finally(() => { loading.value = false })
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { queryParams.productId = ''; handleQuery() }
function handlePagination({ page, limit }) { queryParams.pageNum = page; queryParams.pageSize = limit; getList() }

function openAdjust(row) {
  adjustForm.value = { productId: row.productId, productName: row.productName, quantity: Number(row.quantity || 0), remark: '' }
  adjustOpen.value = true
}
function submitAdjust() {
  adjustRef.value.validate(valid => {
    if (!valid) return
    adjustInventory(adjustForm.value.productId, { quantity: adjustForm.value.quantity, remark: adjustForm.value.remark })
      .then(() => { ElMessage.success('库存调整成功'); adjustOpen.value = false; getList() })
      .catch(() => {})
  })
}
function openLogs(row) { logProductId.value = row.productId; logOpen.value = true }

getList()
</script>

<style scoped>
.stock-low { color: #f56c6c; font-weight: 600; }
</style>
