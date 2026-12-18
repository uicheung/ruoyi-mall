<template>
  <div class="app-container">
    <el-form :inline="true" :model="queryParams">
      <el-form-item label="订单号">
        <el-input v-model="queryParams.orderNo" placeholder="请输入订单号" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="会员ID">
        <el-input v-model="queryParams.memberId" placeholder="请输入会员ID" clearable />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:130px">
          <el-option v-for="t in statusTabs" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="订单号" prop="orderNo" min-width="150" />
      <el-table-column label="会员ID" prop="memberId" width="90" />
      <el-table-column label="金额" prop="totalAmount" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusMeta(row.status).type" size="small">{{ statusMeta(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="退款结果" width="130">
        <template #default="{ row }">
          <el-tag v-if="refundMeta(row.orderId).value === '1'" type="success" size="small">已退款</el-tag>
          <el-tag v-else-if="refundMeta(row.orderId).value === '2'" type="danger" size="small">退款失败</el-tag>
          <span v-else-if="String(row.status) === '3'">已完成（未退款）</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="收货人" prop="receiverName" width="100" />
      <el-table-column label="下单时间" prop="createTime" width="160" />
      <el-table-column label="操作" align="center" min-width="220">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <el-button v-if="String(row.status) === '1'" link type="success" @click="doDeliver(row)">发货</el-button>
          <el-button v-if="canAudit(row)" link type="warning" @click="openAudit(row)">审核售后</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination :total="total" :page="queryParams.pageNum" :limit="queryParams.pageSize" @pagination="handlePagination" />

    <!-- 订单详情抽屉 -->
    <el-drawer v-model="detailOpen" title="订单详情" size="500px">
      <template v-if="current.orderId">
        <div class="detail-line"><span class="label">订单号：</span>{{ current.orderNo }}</div>
        <div class="detail-line"><span class="label">状态：</span>
          <el-tag :type="statusMeta(current.status).type" size="small">{{ statusMeta(current.status).label }}</el-tag>
        </div>
        <div class="detail-line"><span class="label">收货人：</span>{{ current.receiverName }} {{ current.receiverPhone }}</div>
        <div class="detail-line"><span class="label">地址：</span>{{ current.receiverAddress }}</div>
        <div class="detail-line"><span class="label">金额：</span>¥{{ current.totalAmount }}（实付 ¥{{ current.payAmount }}）</div>
        <div class="detail-line" v-if="current.payTime"><span class="label">支付时间：</span>{{ current.payTime }}</div>
        <div class="detail-line" v-if="current.deliverTime"><span class="label">发货时间：</span>{{ current.deliverTime }}</div>
        <div class="detail-line" v-if="current.receiveTime"><span class="label">收货时间：</span>{{ current.receiveTime }}</div>
        <el-divider content-position="left">商品明细</el-divider>
        <div v-for="it in current.items || []" :key="it.productId" class="detail-line">
          {{ it.productName }} — ¥{{ it.price }} × {{ it.quantity }}
        </div>
      </template>
    </el-drawer>

    <aftersale-audit v-model="auditOpen" :aftersale="currentAftersale" :order="auditOrder" @done="getList" />
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import AftersaleAudit from './AftersaleAudit.vue'
import { listOrders, getOrder, deliverOrder } from '@/api/mall/order'
import { listAftersales } from '@/api/mall/aftersale'
import { ORDER_STATUS, ORDER_STATUS_TABS } from '../../h5/mall-constants'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const statusTabs = ORDER_STATUS_TABS
const queryParams = reactive({ pageNum: 1, pageSize: 10, orderNo: '', memberId: '', status: '' })
const detailOpen = ref(false)
const current = ref({})
const auditOpen = ref(false)
const auditOrder = ref({})
const currentAftersale = ref({})
const aftersaleByOrder = ref({})

const statusMeta = (s) => ORDER_STATUS[s] || { label: String(s), type: 'info' }

// 退款结果按售后单 refundStatus 判定，不凭订单 status=3 单一判断
const refundMeta = (orderId) => ({ value: String(aftersaleByOrder.value[orderId]?.refundStatus ?? 0) })
// 有待审核售后单(status=0)即可审核（含仅退款订单 status 仍为 3 的场景）；地图未加载时保留 status=4 兜底
const canAudit = (row) => {
  const a = aftersaleByOrder.value[row.orderId]
  if (a) return String(a.status) === '0'
  return String(row.status) === '4'
}

function getList() {
  loading.value = true
  loadAftersaleMap()
  listOrders(queryParams).then(res => { list.value = res.rows || []; total.value = res.total || 0 })
    .finally(() => { loading.value = false })
}

function loadAftersaleMap() {
  listAftersales({ pageNum: 1, pageSize: 500 }).then(res => {
    const map = {}
    ;(res.rows || []).forEach(a => { map[a.orderId] = a })
    aftersaleByOrder.value = map
  }).catch(() => {})
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { queryParams.orderNo = ''; queryParams.memberId = ''; queryParams.status = ''; handleQuery() }
function handlePagination({ page, limit }) { queryParams.pageNum = page; queryParams.pageSize = limit; getList() }

function openDetail(row) {
  getOrder(row.orderId).then(res => { current.value = res || {}; detailOpen.value = true }).catch(() => {})
}

function doDeliver(row) {
  ElMessageBox.confirm('确认对该订单发货？发货后开始 1 小时收货计时。', '提示', { type: 'warning' }).then(() => {
    deliverOrder(row.orderId).then(() => { ElMessage.success('发货成功'); getList() }).catch(() => {})
  }).catch(() => {})
}

function openAudit(row) {
  getOrder(row.orderId).then(res => { auditOrder.value = res || {} }).catch(() => {})
  listAftersales({ pageNum: 1, pageSize: 100 }).then(res => {
    const found = (res.rows || []).find(a => String(a.orderId) === String(row.orderId))
    currentAftersale.value = found || { orderId: row.orderId, aftersaleNo: '-', reason: '（未找到售后申请记录）' }
    auditOpen.value = true
  }).catch(() => {})
}

getList()
</script>

<style scoped>
.detail-line { font-size: 13px; padding: 4px 0; }
.label { color: #909399; }
</style>
