<template>
  <div class="page-container" v-loading="loading">
    <div class="detail-topbar">
      <el-button text @click="router.push(`/activities/${activityId}`)">
        <el-icon><ArrowLeft /></el-icon>
        返回活动详情
      </el-button>
    </div>

    <div class="page-header">
      <div>
        <h1>报名审核与名单</h1>
        <p>{{ activity?.title || '活动报名管理' }}</p>
      </div>
      <div class="page-actions">
        <el-button round @click="handleExport">
          <el-icon><Download /></el-icon>
          导出当前名单
        </el-button>
      </div>
    </div>

    <section class="stats-grid">
      <div class="mini-stat">
        <span>报名限额</span>
        <strong>{{ stats?.capacity ?? '-' }}</strong>
      </div>
      <div class="mini-stat warning">
        <span>待审核</span>
        <strong>{{ stats?.pending ?? 0 }}</strong>
      </div>
      <div class="mini-stat success">
        <span>已通过</span>
        <strong>{{ stats?.approved ?? 0 }}</strong>
      </div>
      <div class="mini-stat danger">
        <span>已拒绝</span>
        <strong>{{ stats?.rejected ?? 0 }}</strong>
      </div>
      <div class="mini-stat info">
        <span>已取消</span>
        <strong>{{ stats?.canceled ?? 0 }}</strong>
      </div>
      <div class="mini-stat teal">
        <span>剩余名额</span>
        <strong>{{ stats?.remaining ?? 0 }}</strong>
      </div>
    </section>

    <div class="filters">
      <el-input
        v-model="keyword"
        clearable
        placeholder="搜索姓名、学号或联系方式"
        @keyup.enter="handleSearch"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="status" clearable placeholder="全部报名状态" @change="handleSearch">
        <el-option label="待审核" value="PENDING" />
        <el-option label="已通过" value="APPROVED" />
        <el-option label="已拒绝" value="REJECTED" />
        <el-option label="已取消" value="CANCELED" />
      </el-select>
      <el-button type="primary" @click="handleSearch">搜索</el-button>
      <el-button @click="handleReset">重置</el-button>
      <span class="result-count">共 {{ total }} 条报名记录</span>
    </div>

    <div class="panel table-panel">
      <el-table v-if="records.length" :data="records" stripe style="width: 100%">
        <el-table-column label="报名学生" min-width="175">
          <template #default="{ row }">
            <div class="student-cell">
              <strong>{{ row.signName }}</strong>
              <span>{{ row.studentId }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="联系方式" width="140" prop="contact" />
        <el-table-column label="备注" min-width="180">
          <template #default="{ row }">
            <span class="remark">{{ row.remark || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="报名状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="registrationStatusType(row.status)" effect="light" round>
              {{ registrationStatusLabel(row.status) }}
            </el-tag>
            <div v-if="row.rejectReason" class="reject-reason">{{ row.rejectReason }}</div>
          </template>
        </el-table-column>
        <el-table-column label="签到状态" width="105" align="center">
          <template #default="{ row }">
            <el-tag :type="checkinStatusType(row.checkinStatus)" effect="plain" round>
              {{ checkinStatusLabel(row.checkinStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="报名时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING' && canReview">
              <el-button text type="success" @click="openReview(row, 'APPROVED')">通过</el-button>
              <el-button text type="danger" @click="openReview(row, 'REJECTED')">拒绝</el-button>
            </template>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-else class="empty-state">
        <el-icon><Tickets /></el-icon>
        <div>当前没有符合条件的报名记录</div>
        <p class="muted">调整筛选条件后再试试</p>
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

    <el-dialog v-model="reviewVisible" :title="reviewStatus === 'APPROVED' ? '通过报名申请' : '拒绝报名申请'" width="480px" destroy-on-close>
      <div class="review-student">
        <div>
          <span>报名学生</span>
          <strong>{{ reviewTarget?.signName }}（{{ reviewTarget?.studentId }}）</strong>
        </div>
        <div>
          <span>报名活动</span>
          <strong>{{ activity?.title }}</strong>
        </div>
      </div>
      <el-form>
        <el-form-item v-if="reviewStatus === 'REJECTED'" label="拒绝原因" required>
          <el-input
            v-model="reviewReason"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="请填写拒绝原因，学生会在通知中看到"
          />
        </el-form-item>
        <el-alert v-else type="success" :closable="false" show-icon title="通过后学生将收到报名通过通知，名额保持占用。" />
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button v-if="reviewStatus === 'APPROVED'" type="success" :loading="reviewLoading" @click="submitReview">确认通过</el-button>
        <el-button v-else type="danger" :loading="reviewLoading" @click="submitReview">确认拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getActivity } from '@/api/activity'
import { getActivityRegistrations, getRegistrationStats, reviewRegistration } from '@/api/registration'
import { exportRegistrations } from '@/api/statistics'
import { saveBlobResponse } from '@/utils/download'
import {
  checkinStatusLabel,
  checkinStatusType,
  formatDateTime,
  registrationStatusLabel,
  registrationStatusType
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const activityId = Number(route.params.id)

const loading = ref(false)
const activity = ref(null)
const stats = ref(null)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const status = ref('')
const keyword = ref('')
const reviewVisible = ref(false)
const reviewLoading = ref(false)
const reviewTarget = ref(null)
const reviewStatus = ref('APPROVED')
const reviewReason = ref('')

const canReview = computed(() => activity.value && !['ENDED', 'CANCELED'].includes(activity.value.status))

async function load() {
  loading.value = true
  try {
    const data = await getActivityRegistrations(activityId, {
      status: status.value || undefined,
      keyword: keyword.value || undefined,
      page: page.value,
      size: size.value
    })
    records.value = data.records || []
    total.value = data.total || 0
  } catch {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  try {
    stats.value = await getRegistrationStats(activityId)
  } catch {
    stats.value = null
  }
}

async function loadActivity() {
  try {
    activity.value = await getActivity(activityId)
  } catch {
    activity.value = null
  }
}

async function init() {
  loading.value = true
  await Promise.allSettled([loadActivity(), loadStats()])
  loading.value = false
  await load()
}

function handleSearch() {
  page.value = 1
  load()
}

function handleReset() {
  status.value = ''
  keyword.value = ''
  page.value = 1
  load()
}

function openReview(row, nextStatus) {
  reviewTarget.value = row
  reviewStatus.value = nextStatus
  reviewReason.value = ''
  reviewVisible.value = true
}

async function submitReview() {
  if (reviewStatus.value === 'REJECTED' && !reviewReason.value.trim()) {
    ElMessage.warning('请填写拒绝原因')
    return
  }
  reviewLoading.value = true
  try {
    await reviewRegistration(reviewTarget.value.id, {
      status: reviewStatus.value,
      rejectReason: reviewStatus.value === 'REJECTED' ? reviewReason.value.trim() : undefined
    })
    ElMessage.success(reviewStatus.value === 'APPROVED' ? '报名已通过' : '报名已拒绝')
    reviewVisible.value = false
    await Promise.allSettled([load(), loadStats()])
  } catch {
    // 拦截器已提示
  } finally {
    reviewLoading.value = false
  }
}

async function handleExport() {
  try {
    const response = await exportRegistrations(activityId, {
      status: status.value || undefined,
      keyword: keyword.value || undefined
    })
    saveBlobResponse(response, `报名名单_${activity.value?.title || '活动'}.xlsx`)
    ElMessage.success('报名名单已导出')
  } catch {
    // 拦截器已提示
  }
}

onMounted(init)
</script>

<style scoped>
.detail-topbar {
  margin-bottom: 8px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 18px;
}

.mini-stat {
  padding: 15px 16px;
  background: #fff;
  border: 1px solid #e8ecf5;
  border-radius: 14px;
  box-shadow: 0 6px 18px rgba(31, 47, 82, 0.04);
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.mini-stat span {
  color: #8d96aa;
  font-size: 12px;
}

.mini-stat strong {
  color: #2e3c5e;
  font-size: 25px;
  line-height: 1.25;
}

.mini-stat.warning strong {
  color: #d98b1c;
}

.mini-stat.success strong {
  color: #0d9f80;
}

.mini-stat.danger strong {
  color: #df4e5b;
}

.mini-stat.info strong {
  color: #7c879e;
}

.mini-stat.teal strong {
  color: #0e8c9d;
}

.result-count {
  margin-left: auto;
  color: #8a93a8;
  font-size: 12px;
}

.table-panel {
  padding: 8px 10px 10px;
}

.student-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.student-cell strong {
  color: #26334e;
}

.student-cell span {
  color: #8e98ad;
  font-size: 12px;
}

.remark {
  color: #7d879c;
  font-size: 12px;
}

.reject-reason {
  margin-top: 4px;
  color: #d35a65;
  font-size: 11px;
  line-height: 1.4;
}

.empty-state p {
  margin: 6px 0 0;
  font-size: 12px;
}

.review-student {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 13px 14px;
  margin-bottom: 16px;
  border-radius: 12px;
  background: #f8f9fe;
}

.review-student div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.review-student span {
  color: #929aaf;
  font-size: 11px;
}

.review-student strong {
  color: #2b3652;
  font-size: 13px;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 700px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .result-count {
    margin-left: 0;
    flex-basis: 100%;
  }
}
</style>
