<template>
  <div class="page-container statistics-page" v-loading="loading">
    <div class="page-header">
      <div>
        <h1>数据统计</h1>
        <p>{{ userStore.isAdmin ? '从全校视角了解活动报名与签到情况' : '查看我发布活动的报名、签到与参与情况' }}</p>
      </div>
    </div>

    <div class="filters">
      <el-select v-model="filters.categoryId" clearable placeholder="全部活动分类">
        <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
      </el-select>
      <el-date-picker
        v-model="filters.dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        value-format="YYYY-MM-DD"
        format="YYYY-MM-DD"
      />
      <el-button type="primary" @click="load">
        <el-icon><Search /></el-icon>查询
      </el-button>
      <el-button @click="reset">重置</el-button>
      <span class="filter-note">统计已取消活动不参与计算</span>
    </div>

    <section class="stat-cards">
      <div class="stat-card purple">
        <div class="stat-icon"><el-icon><Calendar /></el-icon></div>
        <div>
          <span>活动总数</span>
          <strong>{{ overview?.totalActivities ?? 0 }}</strong>
        </div>
      </div>
      <div class="stat-card blue">
        <div class="stat-icon"><el-icon><Tickets /></el-icon></div>
        <div>
          <span>报名人数</span>
          <strong>{{ overview?.registeredCount ?? 0 }}</strong>
        </div>
      </div>
      <div class="stat-card teal">
        <div class="stat-icon"><el-icon><CircleCheck /></el-icon></div>
        <div>
          <span>实到人数</span>
          <strong>{{ overview?.checkedInCount ?? 0 }}</strong>
        </div>
      </div>
      <div class="stat-card orange">
        <div class="stat-icon"><el-icon><TrendCharts /></el-icon></div>
        <div>
          <span>签到率</span>
          <strong>{{ percent(overview?.checkinRate ?? 0) }}</strong>
        </div>
      </div>
      <div class="stat-card gray">
        <div class="stat-icon"><el-icon><Clock /></el-icon></div>
        <div>
          <span>待审核报名</span>
          <strong>{{ overview?.pendingCount ?? 0 }}</strong>
        </div>
      </div>
    </section>

    <section class="chart-grid">
      <article class="panel chart-panel-wide">
        <div class="panel-title">
          <span>月度活动趋势</span>
          <small>按活动开始时间统计</small>
        </div>
        <ChartPanel :option="monthlyOption" height="330px" />
      </article>
      <article class="panel">
        <div class="panel-title">
          <span>报名状态分布</span>
          <small>当前范围</small>
        </div>
        <ChartPanel :option="statusOption" height="330px" />
      </article>
      <article class="panel">
        <div class="panel-title">
          <span>各类活动报名与实到对比</span>
          <small>报名人数 / 实到人数</small>
        </div>
        <ChartPanel :option="categoryOption" height="330px" />
      </article>
      <article class="panel">
        <div class="panel-title">
          <span>热门活动排行</span>
          <small>按已通过报名人数排序</small>
        </div>
        <ChartPanel :option="hotOption" height="330px" />
      </article>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import ChartPanel from '@/components/ChartPanel.vue'
import { getCategories } from '@/api/activity'
import { getStatisticsCharts, getStatisticsOverview } from '@/api/statistics'
import { useUserStore } from '@/store/user'
import { formatDateOnly, percent, registrationStatusLabel } from '@/utils/format'

const userStore = useUserStore()
const loading = ref(false)
const categories = ref([])
const overview = ref(null)
const charts = ref({ monthly: [], categories: [], hot: [], registrationStatus: [] })
const filters = reactive({
  categoryId: undefined,
  dateRange: []
})

const palette = ['#5b53e6', '#18a999', '#f59e0b', '#ef5b6b', '#3b82f6', '#8b5cf6', '#14b8a6']

const baseParams = computed(() => {
  const range = Array.isArray(filters.dateRange) ? filters.dateRange : []
  return {
    categoryId: filters.categoryId || undefined,
    startDate: range[0] || undefined,
    endDate: range[1] || undefined
  }
})

const monthlyOption = computed(() => {
  const rows = charts.value?.monthly || []
  return {
    color: ['#c7d2fe', '#5b53e6', '#18a999'],
    tooltip: { trigger: 'axis' },
    legend: { top: 0, itemWidth: 14, textStyle: { color: '#7b849c', fontSize: 11 } },
    grid: { left: 20, right: 16, top: 46, bottom: 20, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: true,
      data: rows.map((item) => item.month),
      axisLine: { lineStyle: { color: '#e8ecf5' } },
      axisLabel: { color: '#8a93a8' }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#eef1f7' } },
      axisLabel: { color: '#9aa2b5' }
    },
    series: [
      {
        name: '活动数',
        type: 'bar',
        barWidth: 16,
        data: rows.map((item) => item.activityCount || 0),
        itemStyle: { borderRadius: [5, 5, 0, 0] }
      },
      {
        name: '报名人数',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        lineStyle: { width: 3 },
        areaStyle: { opacity: 0.08 },
        data: rows.map((item) => item.registeredCount || 0)
      },
      {
        name: '实到人数',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        lineStyle: { width: 3 },
        data: rows.map((item) => item.checkedInCount || 0)
      }
    ]
  }
})

const statusOption = computed(() => {
  const rows = charts.value?.registrationStatus || []
  const colors = {
    PENDING: '#f59e0b',
    APPROVED: '#18a999',
    REJECTED: '#ef5b6b',
    CANCELED: '#a3adc2'
  }
  return {
    color: rows.map((item) => colors[item.status] || '#5b53e6'),
    tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 条（{d}%）' },
    legend: { bottom: 0, textStyle: { color: '#7b849c', fontSize: 11 } },
    series: [
      {
        type: 'pie',
        radius: ['45%', '68%'],
        center: ['50%', '43%'],
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 5, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{c}' },
        data: rows.map((item) => ({
          name: registrationStatusLabel(item.status),
          value: item.count || 0
        }))
      }
    ]
  }
})

const categoryOption = computed(() => {
  const rows = charts.value?.categories || []
  return {
    color: ['#5b53e6', '#18a999'],
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { top: 0, itemWidth: 14, textStyle: { color: '#7b849c', fontSize: 11 } },
    grid: { left: 20, right: 16, top: 46, bottom: 20, containLabel: true },
    xAxis: {
      type: 'category',
      data: rows.map((item) => item.categoryName),
      axisLabel: { color: '#8a93a8', interval: 0, rotate: rows.length > 5 ? 25 : 0 },
      axisLine: { lineStyle: { color: '#e8ecf5' } }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#eef1f7' } },
      axisLabel: { color: '#9aa2b5' }
    },
    series: [
      {
        name: '报名人数',
        type: 'bar',
        barMaxWidth: 18,
        data: rows.map((item) => item.registeredCount || 0),
        itemStyle: { borderRadius: [5, 5, 0, 0] }
      },
      {
        name: '实到人数',
        type: 'bar',
        barMaxWidth: 18,
        data: rows.map((item) => item.checkedInCount || 0),
        itemStyle: { borderRadius: [5, 5, 0, 0] }
      }
    ]
  }
})

const hotOption = computed(() => {
  const rows = [...(charts.value?.hot || [])].reverse()
  return {
    color: ['#5b53e6'],
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params) => {
        const item = rows[params[0].dataIndex]
        return `${item.title}<br/>报名人数：${item.registeredCount}<br/>实到人数：${item.checkedInCount}<br/>签到率：${percent(item.checkinRate)}`
      }
    },
    grid: { left: 10, right: 30, top: 16, bottom: 20, containLabel: true },
    xAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#eef1f7' } },
      axisLabel: { color: '#9aa2b5' }
    },
    yAxis: {
      type: 'category',
      data: rows.map((item) => item.title),
      axisLabel: {
        color: '#6f7990',
        width: 110,
        overflow: 'truncate'
      },
      axisLine: { lineStyle: { color: '#e8ecf5' } }
    },
    series: [
      {
        type: 'bar',
        barMaxWidth: 16,
        data: rows.map((item) => item.registeredCount || 0),
        itemStyle: { borderRadius: [0, 6, 6, 0] },
        label: { show: true, position: 'right', color: '#6b7590' }
      }
    ]
  }
})

async function load() {
  loading.value = true
  try {
    const params = baseParams.value
    const [overviewData, chartsData] = await Promise.all([
      getStatisticsOverview(params),
      getStatisticsCharts(params)
    ])
    overview.value = overviewData
    charts.value = chartsData || { monthly: [], categories: [], hot: [], registrationStatus: [] }
  } catch {
    overview.value = null
    charts.value = { monthly: [], categories: [], hot: [], registrationStatus: [] }
  } finally {
    loading.value = false
  }
}

function reset() {
  filters.categoryId = undefined
  filters.dateRange = []
  load()
}

onMounted(async () => {
  try {
    categories.value = await getCategories()
  } catch {
    categories.value = []
  }
  await load()
})
</script>

<style scoped>
.filter-note {
  margin-left: auto;
  color: #9aa2b5;
  font-size: 11px;
}

.stat-cards {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 17px 18px;
  background: #fff;
  border: 1px solid #e8ecf5;
  border-radius: 16px;
  box-shadow: 0 6px 20px rgba(31, 47, 82, 0.04);
}

.stat-icon {
  width: 42px;
  height: 42px;
  flex: 0 0 42px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  font-size: 20px;
}

.stat-card.purple .stat-icon {
  color: #4f46e5;
  background: #efedff;
}

.stat-card.blue .stat-icon {
  color: #0b82c6;
  background: #e8f5ff;
}

.stat-card.teal .stat-icon {
  color: #0f9f8d;
  background: #e7fbf7;
}

.stat-card.orange .stat-icon {
  color: #e47a12;
  background: #fff4e5;
}

.stat-card.gray .stat-icon {
  color: #7e879c;
  background: #f1f3f8;
}

.stat-card > div:last-child {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.stat-card span {
  color: #8b94a9;
  font-size: 12px;
}

.stat-card strong {
  color: #243152;
  font-size: 25px;
  line-height: 1.2;
}

.chart-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr);
  gap: 18px;
}

.chart-panel-wide {
  grid-column: span 1;
}

.panel-title small {
  color: #9da5b8;
  font-size: 11px;
  font-weight: 400;
}

.filters .el-date-editor {
  width: 280px;
}

@media (max-width: 1150px) {
  .stat-cards {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .chart-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .stat-cards {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-note {
    margin-left: 0;
    flex-basis: 100%;
  }
}
</style>
