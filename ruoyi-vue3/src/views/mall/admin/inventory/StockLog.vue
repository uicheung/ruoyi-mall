<template>
  <el-dialog title="库存流水" :model-value="modelValue" width="800px" append-to-body @update:model-value="v => emit('update:modelValue', v)">
    <el-table v-loading="loading" :data="logs">
      <el-table-column label="流水ID" prop="logId" width="90" />
      <el-table-column label="商品ID" prop="productId" width="90" />
      <el-table-column label="变动类型" width="110">
        <template #default="{ row }">
          <el-tag :type="changeMeta(row.changeType).type" size="small">{{ changeMeta(row.changeType).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="变动数量" prop="changeQuantity" width="100" />
      <el-table-column label="变动前" prop="beforeQuantity" width="90" />
      <el-table-column label="变动后" prop="afterQuantity" width="90" />
      <el-table-column label="关联订单" prop="orderId" width="100" />
      <el-table-column label="时间" prop="createTime" min-width="150" />
      <el-table-column label="备注" prop="remark" min-width="120" />
      <template #empty><el-empty description="暂无库存变动记录" /></template>
    </el-table>
    <pagination :total="total" :page="query.pageNum" :limit="query.pageSize" @pagination="handlePagination" />
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { listStockLogs } from '@/api/mall/inventory'
import { STOCK_CHANGE_TYPE } from '../../h5/mall-constants'

const props = defineProps({
  modelValue: Boolean,
  productId: { type: [Number, String], default: null }
})
const emit = defineEmits(['update:modelValue'])
const loading = ref(false)
const logs = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, productId: null })

const changeMeta = (t) => STOCK_CHANGE_TYPE[t] || { label: String(t), type: 'info' }

function load() {
  loading.value = true
  query.productId = props.productId
  listStockLogs(query).then(res => { logs.value = res.rows || []; total.value = res.total || 0 })
    .finally(() => { loading.value = false })
}
function handlePagination({ page, limit }) { query.pageNum = page; query.pageSize = limit; load() }

watch(() => props.modelValue, v => { if (v) { query.pageNum = 1; load() } })
</script>
