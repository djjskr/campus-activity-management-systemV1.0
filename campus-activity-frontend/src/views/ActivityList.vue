<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h1>活动广场</h1>
        <p>发现校园里正在发生的精彩，找到属于你的那一场</p>
      </div>
      <div class="page-actions">
        <el-button v-if="userStore.isOrganizer" type="primary" round @click="router.push('/activities/new')">
          <el-icon><Plus /></el-icon>
          发布活动
        </el-button>
      </div>
    </div>

    <div class="filters">
      <el-input
        v-model="filters.keyword"
        clearable
        placeholder="搜索活动标题、地点或详情"
        @keyup.enter="handleSearch"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="filters.categoryId" clearable placeholder="全部活动分类" @change="handleSearch">
        <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
      </el-select>
      <el-select v-model="filters.status" clearable placeholder="全部活动状态" @change="handleSearch">
        <el-option v-for="option in statusOptions" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>
      <el-button type="primary" @click="handleSearch">
        <el-icon><Search /></el-icon>搜索
      </el-button>
      <el-button @click="handleReset">重置</el-button>
      <span class="result-count">共 {{ total }} 场活动</span>
    </div>

    <div v-if="userStore.isAdmin" class="admin-hint">
      <el-icon><InfoFilled /></el-icon>
      <span>管理员视角：可以进入任意活动详情，查看报名与签到情况，并对违规活动进行取消处理。</span>
    </div>

    <div v-loading="loading" class="activity-list">
      <div v-if="records.length" class="activity-grid">
        <ActivityCard v-for="activity in records" :key="activity.id" :activity="activity" />
      </div>
      <div v-else class="empty-state panel">
        <el-icon><Calendar /></el-icon>
        <div>没有找到符合条件的活动</div>
        <p class="muted">换个关键词或筛选条件试试吧</p>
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
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import ActivityCard from '@/components/ActivityCard.vue'
import { getActivities, getCategories } from '@/api/activity'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const categories = ref([])
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(12)
const filters = reactive({
  keyword: '',
  categoryId: undefined,
  status: ''
})

const statusOptions = [
  { label: '报名中', value: 'REGISTRATION' },
  { label: '进行中', value: 'ONGOING' },
  { label: '已结束', value: 'ENDED' },
  { label: '已取消', value: 'CANCELED' }
]

async function load() {
  loading.value = true
  try {
    const data = await getActivities({
      keyword: filters.keyword || undefined,
      categoryId: filters.categoryId || undefined,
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
  filters.categoryId = undefined
  filters.status = ''
  page.value = 1
  load()
}

onMounted(async () => {
  load()
  try {
    categories.value = await getCategories()
  } catch {
    categories.value = []
  }
})
</script>

<style scoped>
.admin-hint {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: -4px 0 18px;
  padding: 11px 14px;
  color: #7c5c11;
  background: #fffaf0;
  border: 1px solid #f8e6bd;
  border-radius: 12px;
  font-size: 12px;
}

.result-count {
  margin-left: auto;
  color: #8a93a8;
  font-size: 12px;
  white-space: nowrap;
}

.activity-list {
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
