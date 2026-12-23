<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h1>我的报名</h1>
        <p>查看报名进度、审核结果和签到情况</p>
      </div>
      <div class="page-actions">
        <el-button round @click="router.push('/activities')">
          <el-icon><Calendar /></el-icon>
          去活动广场
        </el-button>
      </div>
    </div>

    <div class="filters">
      <el-select v-model="status" clearable placeholder="全部报名状态" @change="handleSearch">
        <el-option label="待审核" value="PENDING" />
        <el-option label="已通过" value="APPROVED" />
        <el-option label="已拒绝" value="REJECTED" />
        <el-option label="已取消" value="CANCELED" />
      </el-select>
      <el-button @click="handleReset">重置筛选</el-button>
      <span class="result-count">共 {{ total }} 条报名记录</span>
    </div>

    <div class="panel records-panel" v-loading="loading">
      <el-table v-if="records.length" :data="records" stripe style="width: 100%">
        <el-table-column label="活动" min-width="250">
          <template #default="{ row }">
            <div class="activity-cell">
              <button type="button" class="activity-link" @click="viewActivity(row)">{{ row.activityTitle }}</button>
              <span><el-icon><Location /></el-icon>{{ row.location }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="活动时间" width="175">
          <template #default="{ row }">
            <div class="time-cell">
              <span>{{ formatDateTime(row.startTime) }}</span>
              <span>{{ formatDateTime(row.endTime) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="报名状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="registrationStatusType(row.status)" effect="light" round>
              {{ registrationStatusLabel(row.status) }}
            </el-tag>
            <div v-if="row.status === 'REJECTED' && row.rejectReason" class="reject-reason">{{ row.rejectReason }}</div>
          </template>
        </el-table-column>
        <el-table-column label="签到状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="checkinStatusType(row.checkinStatus)" effect="plain" round>
              {{ checkinStatusLabel(row.checkinStatus) }}
            </el-tag>
            <div v-if="row.checkinTime" class="checkin-time">{{ formatDateTime(row.checkinTime) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="报名时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="205" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="viewActivity(row)">查看活动</el-button>
            <el-button v-if="canCheckin(row)" text type="success" @click="viewActivity(row)">去签到</el-button>
            <el-button v-if="canCancel(row)" text type="danger" @click="handleCancel(row)">取消报名</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else class="empty-state">
        <el-icon><Tickets /></el-icon>
        <div>还没有报名记录</div>
        <p class="muted">去活动广场发现感兴趣的活动吧</p>
        <el-button class="empty-action" type="primary" round @click="router.push('/activities')">浏览活动</el-button>
      </div>
    </div>

    <div v-if="total > 0" class="pagination-wrap">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        background
        layout="total, prev, pager, next, jumper"
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { storeToRefs } from 'pinia'
import { useRegistrationStore } from '@/store/registration'
import {
  checkinStatusLabel,
  checkinStatusType,
  formatDateTime,
  registrationStatusLabel,
  registrationStatusType
} from '@/utils/format'

const router = useRouter()
const registrationStore = useRegistrationStore()
const { records, total, loading } = storeToRefs(registrationStore)

const status = ref('')
const page = ref(1)
const size = ref(10)

async function load() {
  try {
    await registrationStore.fetchRegistrations({
      page: page.value,
      size: size.value,
      status: status.value
    })
  } catch {
    // 拦截器已提示
  }
}

function handleSearch() {
  page.value = 1
  load()
}

function handleReset() {
  status.value = ''
  page.value = 1
  load()
}

function viewActivity(row) {
  router.push(`/activities/${row.activityId}`)
}

function canCancel(row) {
  return ['PENDING', 'APPROVED'].includes(row.status)
    && row.activityStatus !== 'CANCELED'
    && new Date() < new Date(row.startTime)
}

function canCheckin(row) {
  if (row.status !== 'APPROVED' || row.activityStatus === 'CANCELED' || row.checkinStatus === 'CHECKED_IN') {
    return false
  }
  const now = Date.now()
  return now >= new Date(row.startTime).getTime() - 30 * 60 * 1000
    && now <= new Date(row.endTime).getTime() + 30 * 60 * 1000
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(
      `确定取消《${row.activityTitle}》的报名吗？取消后名额会释放，在活动开始前且名额未满时可以重新报名。`,
      '取消报名',
      { confirmButtonText: '取消报名', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await registrationStore.cancelRegistration(row.id)
    ElMessage.success('报名已取消')
    if (registrationStore.records.length === 0 && page.value > 1) {
      page.value -= 1
      await load()
    }
  } catch {
    // 拦截器已提示
  }
}

onMounted(load)
</script>

<style scoped>
.result-count {
  margin-left: auto;
  color: #8a93a8;
  font-size: 12px;
}

.records-panel {
  padding: 8px 10px 10px;
}

.activity-cell {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.activity-link {
  border: none;
  background: transparent;
  padding: 0;
  color: #2d36a6;
  font-weight: 700;
  text-align: left;
  cursor: pointer;
  font-size: 13px;
}

.activity-link:hover {
  color: #4f46e5;
}

.activity-cell span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #8d96aa;
  font-size: 11px;
}

.time-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
  color: #5e6982;
  font-size: 12px;
}

.reject-reason,
.checkin-time {
  margin-top: 4px;
  color: #a0a8ba;
  font-size: 11px;
  line-height: 1.4;
}

.empty-action {
  margin-top: 16px;
}

.empty-state p {
  margin: 6px 0 0;
  font-size: 12px;
}

@media (max-width: 680px) {
  .result-count {
    margin-left: 0;
    flex-basis: 100%;
  }
}
</style>
