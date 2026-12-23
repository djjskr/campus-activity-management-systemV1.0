<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h1>我的活动</h1>
        <p>管理你发布的每一场校园活动</p>
      </div>
      <div class="page-actions">
        <el-button type="primary" round @click="router.push('/activities/new')">
          <el-icon><Plus /></el-icon>
          发布新活动
        </el-button>
      </div>
    </div>

    <div class="filters">
      <el-input
        v-model="filters.keyword"
        clearable
        placeholder="搜索我发布的活动"
        @keyup.enter="handleSearch"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="filters.status" clearable placeholder="全部活动状态" @change="handleSearch">
        <el-option label="报名中" value="REGISTRATION" />
        <el-option label="进行中" value="ONGOING" />
        <el-option label="已结束" value="ENDED" />
        <el-option label="已取消" value="CANCELED" />
      </el-select>
      <el-button type="primary" @click="handleSearch">搜索</el-button>
      <el-button @click="handleReset">重置</el-button>
      <span class="result-count">共发布 {{ total }} 场活动</span>
    </div>

    <div v-loading="loading" class="list-wrap">
      <div v-if="records.length" class="activity-grid">
        <ActivityCard v-for="activity in records" :key="activity.id" :activity="activity">
          <template #actions>
            <el-button
              v-if="!['ENDED', 'CANCELED'].includes(activity.status)"
              size="small"
              @click="router.push(`/activities/${activity.id}/edit`)"
            >
              {{ activity.status === 'ONGOING' ? '补充说明' : '编辑' }}
            </el-button>
            <el-button size="small" type="primary" plain @click="router.push(`/activities/${activity.id}/registrations`)">
              报名审核
            </el-button>
            <el-button size="small" type="success" plain @click="router.push(`/activities/${activity.id}/checkins`)">
              签到管理
            </el-button>
            <el-button
              v-if="!['ENDED', 'CANCELED'].includes(activity.status)"
              size="small"
              type="danger"
              plain
              @click="openCancel(activity)"
            >
              取消
            </el-button>
          </template>
        </ActivityCard>
      </div>

      <div v-else class="empty-state panel">
        <el-icon><Management /></el-icon>
        <div>你还没有发布活动</div>
        <p class="muted">发布一场活动，和同学们一起创造校园回忆</p>
        <el-button class="empty-action" type="primary" round @click="router.push('/activities/new')">发布活动</el-button>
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

    <el-dialog v-model="cancelVisible" title="取消活动" width="470px" destroy-on-close>
      <el-alert type="warning" :closable="false" show-icon title="取消后所有待审核和已通过报名会联动取消，活动签到码也会失效。" />
      <el-form class="cancel-form">
        <el-form-item label="取消原因" required>
          <el-input
            v-model="cancelReason"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="请填写取消活动的原因"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelVisible = false">再想想</el-button>
        <el-button type="danger" :loading="cancelLoading" @click="submitCancel">确认取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import ActivityCard from '@/components/ActivityCard.vue'
import { getMyActivities } from '@/api/profile'
import { cancelActivity } from '@/api/activity'

const router = useRouter()
const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(9)
const filters = reactive({ keyword: '', status: '' })
const cancelVisible = ref(false)
const cancelLoading = ref(false)
const cancelReason = ref('')
const cancelTarget = ref(null)

async function load() {
  loading.value = true
  try {
    const data = await getMyActivities({
      keyword: filters.keyword || undefined,
      status: filters.status || undefined,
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

function handleSearch() {
  page.value = 1
  load()
}

function handleReset() {
  filters.keyword = ''
  filters.status = ''
  page.value = 1
  load()
}

function openCancel(activity) {
  cancelTarget.value = activity
  cancelReason.value = ''
  cancelVisible.value = true
}

async function submitCancel() {
  if (!cancelReason.value.trim()) {
    ElMessage.warning('请填写取消原因')
    return
  }
  cancelLoading.value = true
  try {
    await cancelActivity(cancelTarget.value.id, cancelReason.value.trim())
    ElMessage.success('活动已取消')
    cancelVisible.value = false
    if (records.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    cancelLoading.value = false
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

.list-wrap {
  min-height: 200px;
}

.activity-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.empty-state p {
  margin: 6px 0 0;
  font-size: 12px;
}

.empty-action {
  margin-top: 16px;
}

.cancel-form {
  margin-top: 16px;
}

@media (max-width: 1200px) {
  .activity-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .activity-grid {
    grid-template-columns: 1fr;
  }

  .result-count {
    margin-left: 0;
    flex-basis: 100%;
  }
}
</style>
