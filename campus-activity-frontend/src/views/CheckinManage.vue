<template>
  <div class="page-container checkin-page" v-loading="loading">
    <div class="detail-topbar">
      <el-button text @click="router.push(`/activities/${activityId}`)">
        <el-icon><ArrowLeft /></el-icon>
        返回活动详情
      </el-button>
    </div>

    <div class="page-header">
      <div>
        <h1>签到管理</h1>
        <p>{{ activity?.title || '活动签到与缺席管理' }}</p>
      </div>
      <div class="page-actions">
        <el-button round :loading="reminderLoading" @click="handleReminder">
          <el-icon><Bell /></el-icon>
          发送活动提醒
        </el-button>
        <el-button round @click="handleExport">
          <el-icon><Download /></el-icon>
          导出当前名单
        </el-button>
      </div>
    </div>

    <section class="stat-grid">
      <div class="mini-stat">
        <span>应到人数</span>
        <strong>{{ stats?.expected ?? 0 }}</strong>
      </div>
      <div class="mini-stat success">
        <span>已签到</span>
        <strong>{{ stats?.checkedIn ?? 0 }}</strong>
      </div>
      <div class="mini-stat danger">
        <span>缺席</span>
        <strong>{{ stats?.absent ?? 0 }}</strong>
      </div>
      <div class="mini-stat info">
        <span>未签到</span>
        <strong>{{ stats?.notCheckedIn ?? 0 }}</strong>
      </div>
      <div class="mini-stat teal">
        <span>签到率</span>
        <strong>{{ percent(stats?.checkinRate ?? 0) }}</strong>
      </div>
    </section>

    <section class="signin-top">
      <article class="panel code-panel">
        <div class="panel-title">
          <span>签到码与二维码</span>
          <el-tag v-if="code" :type="code.valid ? 'success' : 'info'" effect="light" round>
            {{ code.valid ? '签到窗口开放中' : '当前不在签到窗口' }}
          </el-tag>
        </div>

        <div v-if="code" class="code-content">
          <div class="qr-wrap">
            <img :src="code.qrDataUrl" alt="活动签到二维码" />
          </div>
          <div class="code-info">
            <div class="code-line">
              <span>签到码</span>
              <strong>{{ code.code }}</strong>
              <el-button text type="primary" @click="copyCode">
                <el-icon><CopyDocument /></el-icon>复制
              </el-button>
            </div>
            <div class="code-meta">
              <span><el-icon><Clock /></el-icon>签到窗口：{{ formatDateTime(code.windowStart) }} 至 {{ formatDateTime(code.windowEnd) }}</span>
              <span><el-icon><Timer /></el-icon>签到码失效时间：{{ formatDateTime(code.expiresAt) }}</span>
            </div>
            <el-button
              class="regenerate-button"
              type="primary"
              plain
              round
              :loading="codeLoading"
              :disabled="!canGenerateCode"
              @click="generateCode"
            >
              <el-icon><Refresh /></el-icon>
              重新生成签到码
            </el-button>
            <p class="code-tip">重新生成后旧签到码立即失效，已有签到记录不受影响。学生可扫描二维码或输入签到码。</p>
          </div>
        </div>

        <div v-else class="code-empty">
          <div class="code-empty-icon"><el-icon><Grid /></el-icon></div>
          <strong>{{ canGenerateCode ? '还没有生成签到码' : '当前活动无法生成签到码' }}</strong>
          <span>{{ canGenerateCode ? '生成后会同时展示二维码和签到码，学生可在签到窗口内签到。' : '活动已结束或已取消。' }}</span>
          <el-button v-if="canGenerateCode" type="primary" round :loading="codeLoading" @click="generateCode">生成签到码</el-button>
        </div>
      </article>

      <article class="panel reminder-panel">
        <div class="panel-title">
          <span>签到规则</span>
        </div>
        <ul class="signin-rules">
          <li><span>1</span>签到窗口默认为活动开始前 30 分钟至活动结束后 30 分钟。</li>
          <li><span>2</span>只有已通过报名的学生可以签到，待审核、已拒绝、已取消报名不可签到。</li>
          <li><span>3</span>每名学生同一活动只允许一条签到记录，重复签到会被拦截。</li>
          <li><span>4</span>签到期结束后，未到场学生可由组织者确认缺席；缺席学生可以手动补签。</li>
        </ul>
        <div class="event-state-line">
          <span>当前活动状态</span>
          <el-tag :type="activityStatusType(activity?.status)" effect="light" round>{{ activityStatusLabel(activity?.status) }}</el-tag>
          <span class="muted">开始：{{ formatDateTime(activity?.startTime) }}</span>
        </div>
      </article>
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
      <el-select v-model="checkinStatus" clearable placeholder="全部签到状态" @change="handleSearch">
        <el-option label="已签到" value="CHECKED_IN" />
        <el-option label="未签到" value="NOT_CHECKED_IN" />
        <el-option label="缺席" value="ABSENT" />
      </el-select>
      <el-button type="primary" @click="handleSearch">搜索</el-button>
      <el-button @click="handleReset">重置</el-button>
      <span class="result-count">共 {{ total }} 名学生</span>
    </div>

    <div class="panel table-panel">
      <el-table v-if="records.length" :data="records" stripe style="width: 100%">
        <el-table-column label="学生" min-width="165">
          <template #default="{ row }">
            <div class="student-cell">
              <strong>{{ row.signName }}</strong>
              <span>{{ row.studentId }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="联系方式" width="140" prop="contact" />
        <el-table-column label="报名状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag type="success" effect="plain" round>已通过</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="签到状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="checkinStatusType(row.checkinStatus)" effect="light" round>
              {{ checkinStatusLabel(row.checkinStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="签到方式" width="105">
          <template #default="{ row }">{{ checkinMethodLabel(row.method) }}</template>
        </el-table-column>
        <el-table-column label="签到时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.checkinTime) }}</template>
        </el-table-column>
        <el-table-column label="操作人" width="105">
          <template #default="{ row }">{{ row.operatorName || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.checkinStatus === 'ABSENT'" text type="primary" @click="handleManual(row, 'CHECKED_IN')">补签</el-button>
            <template v-else-if="row.checkinStatus === 'NOT_CHECKED_IN'">
              <el-button v-if="canManualCheckin" text type="primary" @click="handleManual(row, 'CHECKED_IN')">手动签到</el-button>
              <el-button v-if="canMarkAbsent" text type="danger" @click="handleManual(row, 'ABSENT')">标记缺席</el-button>
            </template>
            <span v-else class="muted">已完成</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-else class="empty-state">
        <el-icon><CircleCheck /></el-icon>
        <div>暂无符合条件的签到记录</div>
        <p class="muted">只有报名审核通过的学生会出现在签到名单中</p>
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
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getActivity } from '@/api/activity'
import {
  generateCheckinCode,
  getCheckinCode,
  getCheckinStats,
  getCheckins,
  manualCheckin
} from '@/api/checkin'
import { exportCheckins } from '@/api/statistics'
import { sendReminder } from '@/api/notification'
import { saveBlobResponse } from '@/utils/download'
import {
  activityStatusLabel,
  activityStatusType,
  checkinMethodLabel,
  checkinStatusLabel,
  checkinStatusType,
  formatDateTime,
  percent
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const activityId = Number(route.params.id)

const loading = ref(false)
const activity = ref(null)
const stats = ref(null)
const code = ref(null)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const checkinStatus = ref('')
const keyword = ref('')
const codeLoading = ref(false)
const reminderLoading = ref(false)

const canGenerateCode = computed(() => activity.value && !['ENDED', 'CANCELED'].includes(activity.value.status))
const canManualCheckin = computed(() => {
  if (!activity.value) {
    return false
  }
  return Date.now() >= new Date(activity.value.startTime).getTime() - 30 * 60 * 1000
    && activity.value.status !== 'CANCELED'
})
const canMarkAbsent = computed(() => {
  if (!activity.value) {
    return false
  }
  return Date.now() > new Date(activity.value.endTime).getTime() + 30 * 60 * 1000
    && activity.value.status !== 'CANCELED'
})

async function load() {
  loading.value = true
  try {
    const data = await getCheckins(activityId, {
      checkinStatus: checkinStatus.value || undefined,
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

async function loadMeta() {
  const [activityResult, statsResult, codeResult] = await Promise.allSettled([
    getActivity(activityId),
    getCheckinStats(activityId),
    getCheckinCode(activityId)
  ])
  activity.value = activityResult.status === 'fulfilled' ? activityResult.value : null
  stats.value = statsResult.status === 'fulfilled' ? statsResult.value : null
  code.value = codeResult.status === 'fulfilled' ? codeResult.value : null
}

async function refreshStatsAndList() {
  await Promise.allSettled([load(), getCheckinStats(activityId).then((data) => { stats.value = data })])
}

function handleSearch() {
  page.value = 1
  load()
}

function handleReset() {
  checkinStatus.value = ''
  keyword.value = ''
  page.value = 1
  load()
}

async function generateCode() {
  try {
    await ElMessageBox.confirm('重新生成后旧签到码会立即失效，已有签到记录不受影响。确定继续吗？', '生成签到码', {
      confirmButtonText: '生成',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  codeLoading.value = true
  try {
    code.value = await generateCheckinCode(activityId)
    ElMessage.success('签到码已生成')
  } catch {
    // 拦截器已提示
  } finally {
    codeLoading.value = false
  }
}

async function copyCode() {
  if (!code.value?.code) {
    return
  }
  try {
    await navigator.clipboard.writeText(code.value.code)
    ElMessage.success('签到码已复制')
  } catch {
    ElMessage.warning('复制失败，请手动复制签到码')
  }
}

async function handleManual(row, status) {
  const actionText = status === 'ABSENT' ? '标记缺席' : (row.checkinStatus === 'ABSENT' ? '补签' : '手动签到')
  try {
    await ElMessageBox.confirm(
      status === 'ABSENT'
        ? `确定将 ${row.signName} 标记为缺席吗？`
        : `确定为 ${row.signName} 执行${actionText}吗？`,
      actionText,
      { confirmButtonText: '确认', cancelButtonText: '取消', type: status === 'ABSENT' ? 'warning' : 'info' }
    )
  } catch {
    return
  }
  try {
    await manualCheckin(activityId, { registrationId: row.registrationId, status })
    ElMessage.success('签到状态已更新')
    await refreshStatsAndList()
  } catch {
    // 拦截器已提示
  }
}

async function handleReminder() {
  try {
    await ElMessageBox.confirm('将向所有已通过报名的学生发送一次活动提醒，同一学生不会重复收到同类型提醒。继续吗？', '发送活动提醒', {
      confirmButtonText: '发送',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  reminderLoading.value = true
  try {
    const count = await sendReminder(activityId)
    ElMessage.success(count > 0 ? `已发送 ${count} 条活动提醒` : '本次没有新的提醒需要发送')
  } catch {
    // 拦截器已提示
  } finally {
    reminderLoading.value = false
  }
}

async function handleExport() {
  try {
    const response = await exportCheckins(activityId, {
      checkinStatus: checkinStatus.value || undefined,
      keyword: keyword.value || undefined
    })
    saveBlobResponse(response, `签到名单_${activity.value?.title || '活动'}.xlsx`)
    ElMessage.success('签到名单已导出')
  } catch {
    // 拦截器已提示
  }
}

onMounted(async () => {
  await loadMeta()
  await load()
})
</script>

<style scoped>
.detail-topbar {
  margin-bottom: 8px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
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

.signin-top {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 0.8fr);
  gap: 18px;
  margin-bottom: 18px;
}

.code-panel {
  padding: 22px;
}

.code-content {
  display: flex;
  gap: 24px;
  align-items: center;
}

.qr-wrap {
  width: 165px;
  height: 165px;
  flex: 0 0 165px;
  padding: 8px;
  border: 1px solid #e6e9f4;
  border-radius: 16px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
}

.qr-wrap img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.code-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.code-line {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-wrap: wrap;
}

.code-line span {
  color: #8a93a8;
  font-size: 12px;
}

.code-line strong {
  color: #2d3d72;
  font-size: 19px;
  letter-spacing: 0.06em;
  font-family: Consolas, 'SFMono-Regular', monospace;
}

.code-meta {
  display: flex;
  flex-direction: column;
  gap: 5px;
  color: #7e879d;
  font-size: 12px;
}

.code-meta span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.regenerate-button {
  align-self: flex-start;
}

.code-tip {
  margin: 0;
  color: #9ba3b6;
  font-size: 11px;
  line-height: 1.6;
}

.code-empty {
  min-height: 165px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 7px;
  text-align: center;
}

.code-empty-icon {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #7b73e8;
  background: #efedff;
  font-size: 27px;
}

.code-empty strong {
  color: #384562;
  font-size: 14px;
}

.code-empty span {
  color: #929aaf;
  font-size: 12px;
  max-width: 340px;
  line-height: 1.6;
}

.signin-rules {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.signin-rules li {
  display: flex;
  gap: 9px;
  color: #7d879c;
  font-size: 12px;
  line-height: 1.65;
}

.signin-rules li span {
  width: 20px;
  height: 20px;
  flex: 0 0 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #edf8f5;
  color: #0d9f80;
  font-size: 11px;
  font-weight: 700;
  margin-top: 1px;
}

.event-state-line {
  margin-top: 20px;
  padding-top: 14px;
  border-top: 1px dashed #e7ebf4;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 12px;
  color: #78839b;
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

.empty-state p {
  margin: 6px 0 0;
  font-size: 12px;
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .signin-top {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 600px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .code-content {
    flex-direction: column;
    align-items: flex-start;
  }

  .result-count {
    margin-left: 0;
    flex-basis: 100%;
  }
}
</style>
