<template>
  <div class="page-container home-page" v-loading="loading">
    <section class="home-hero">
      <div class="hero-glow glow-one"></div>
      <div class="hero-glow glow-two"></div>
      <div class="hero-copy">
        <span class="hero-eyebrow">CAMPUS ACTIVITY · {{ roleLabel(userStore.user?.role) }}</span>
        <h1>{{ greeting }}，{{ userStore.user?.realName || userStore.user?.username }}</h1>
        <p>{{ heroSubtitle }}</p>
        <div class="hero-actions">
          <el-button type="primary" size="large" round @click="router.push('/activities')">
            <el-icon><Search /></el-icon>
            浏览活动
          </el-button>
          <el-button v-if="userStore.isOrganizer" size="large" round class="hero-ghost-button" @click="router.push('/activities/new')">
            <el-icon><Plus /></el-icon>
            发布活动
          </el-button>
          <el-button v-if="canViewStatistics" size="large" round class="hero-ghost-button" @click="router.push('/statistics')">
            <el-icon><DataAnalysis /></el-icon>
            数据统计
          </el-button>
          <el-button v-if="userStore.isAdmin" size="large" round class="hero-ghost-button" @click="router.push('/admin')">
            <el-icon><Setting /></el-icon>
            后台管理
          </el-button>
        </div>
      </div>
      <div class="hero-art" aria-hidden="true">
        <div class="art-card art-card-main">
          <div class="art-card-icon"><el-icon><Calendar /></el-icon></div>
          <span>下一场精彩</span>
          <strong>{{ upcoming[0]?.title || '等待你来发现' }}</strong>
          <small>{{ upcoming[0] ? formatDateTime(upcoming[0].startTime) : '校园活动正在准备中' }}</small>
        </div>
        <div class="art-card art-card-small">
          <el-icon><Tickets /></el-icon>
          <span>在线报名</span>
        </div>
        <div class="art-card art-card-round">
          <el-icon><Check /></el-icon>
        </div>
      </div>
    </section>

    <section class="home-metrics">
      <template v-if="userStore.isAdmin || userStore.isOrganizer">
        <div class="metric-card">
          <div class="metric-icon purple"><el-icon><Calendar /></el-icon></div>
          <div>
            <span>活动总数</span>
            <strong>{{ stats?.totalActivities ?? 0 }}</strong>
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-icon blue"><el-icon><Tickets /></el-icon></div>
          <div>
            <span>报名人数</span>
            <strong>{{ stats?.registeredCount ?? 0 }}</strong>
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-icon teal"><el-icon><CircleCheck /></el-icon></div>
          <div>
            <span>实到人数</span>
            <strong>{{ stats?.checkedInCount ?? 0 }}</strong>
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-icon orange"><el-icon><TrendCharts /></el-icon></div>
          <div>
            <span>签到率</span>
            <strong>{{ percent(stats?.checkinRate ?? 0) }}</strong>
          </div>
        </div>
      </template>
      <template v-else>
        <div class="metric-card">
          <div class="metric-icon purple"><el-icon><Tickets /></el-icon></div>
          <div>
            <span>我的报名</span>
            <strong>{{ profileOverview?.registrationCount ?? 0 }}</strong>
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-icon teal"><el-icon><CircleCheck /></el-icon></div>
          <div>
            <span>已签到</span>
            <strong>{{ profileOverview?.checkinCount ?? 0 }}</strong>
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-icon orange"><el-icon><Star /></el-icon></div>
          <div>
            <span>我的收藏</span>
            <strong>{{ profileOverview?.favoriteCount ?? 0 }}</strong>
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-icon blue"><el-icon><Bell /></el-icon></div>
          <div>
            <span>未读通知</span>
            <strong>{{ profileOverview?.unreadCount ?? userStore.unreadCount ?? 0 }}</strong>
          </div>
        </div>
      </template>
    </section>

    <section v-if="announcement" class="announcement-strip">
      <div class="announcement-label"><el-icon><BellFilled /></el-icon>最新公告</div>
      <div class="announcement-content">
        <strong>{{ announcement.title }}</strong>
        <span>{{ announcement.content }}</span>
      </div>
      <button type="button" @click="router.push('/notifications')">查看全部<el-icon><ArrowRight /></el-icon></button>
    </section>

    <section class="home-section">
      <div class="section-heading">
        <div>
          <span class="section-kicker">UPCOMING</span>
          <h2>近期推荐活动</h2>
        </div>
        <el-button text type="primary" @click="router.push('/activities')">查看全部<el-icon><ArrowRight /></el-icon></el-button>
      </div>

      <div v-if="upcoming.length" class="activity-grid">
        <ActivityCard v-for="activity in upcoming" :key="activity.id" :activity="activity" />
      </div>
      <div v-else class="empty-state panel">
        <el-icon><Calendar /></el-icon>
        <div>暂时没有推荐活动，去活动广场看看吧</div>
        <el-button class="empty-action" type="primary" round @click="router.push('/activities')">前往活动广场</el-button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import ActivityCard from '@/components/ActivityCard.vue'
import { getProfileOverview } from '@/api/profile'
import { getStatisticsOverview } from '@/api/statistics'
import { getActivities } from '@/api/activity'
import { getAnnouncements } from '@/api/notification'
import { useUserStore } from '@/store/user'
import { formatDateTime, percent, roleLabel } from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(true)
const profileOverview = ref(null)
const stats = ref(null)
const activities = ref([])
const announcements = ref([])

const canViewStatistics = computed(() => userStore.isAdmin || userStore.isOrganizer)
const upcoming = computed(() => {
  const now = Date.now()
  const active = activities.value
    .filter((activity) => ['REGISTRATION', 'ONGOING'].includes(activity.status) && new Date(activity.endTime).getTime() > now)
    .sort((a, b) => new Date(a.startTime).getTime() - new Date(b.startTime).getTime())
  return active.slice(0, 6)
})
const announcement = computed(() => announcements.value[0] || null)

const heroSubtitle = computed(() => {
  if (userStore.isAdmin) {
    return '查看全校活动运行情况，审批组织者资格，让校园活动管理更清晰。'
  }
  if (userStore.isOrganizer) {
    return '发布活动、审核报名、管理签到，让每一场活动都井然有序。'
  }
  return '发现感兴趣的活动，在线报名、扫码签到，让校园生活多一点精彩。'
})

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) {
    return '夜深了'
  }
  if (hour < 12) {
    return '早上好'
  }
  if (hour < 18) {
    return '下午好'
  }
  return '晚上好'
})

onMounted(async () => {
  const tasks = [
    getProfileOverview().then((data) => { profileOverview.value = data }),
    getActivities({ page: 1, size: 50 }).then((data) => { activities.value = data.records || [] }),
    getAnnouncements().then((data) => { announcements.value = data || [] })
  ]
  if (canViewStatistics.value) {
    tasks.push(getStatisticsOverview().then((data) => { stats.value = data }))
  }
  await Promise.allSettled(tasks)
  loading.value = false
})
</script>

<style scoped>
.home-page {
  padding-top: 26px;
}

.home-hero {
  position: relative;
  overflow: hidden;
  padding: 34px 40px;
  min-height: 246px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  color: #fff;
  border-radius: 24px;
  background: radial-gradient(circle at 85% 15%, rgba(116, 109, 255, 0.85), transparent 35%),
    radial-gradient(circle at 3% 115%, rgba(35, 184, 166, 0.58), transparent 38%),
    linear-gradient(130deg, #1c2252 0%, #2d3274 58%, #3e3ca6 100%);
  box-shadow: 0 22px 46px rgba(38, 45, 112, 0.2);
}

.hero-glow {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.1);
  pointer-events: none;
}

.glow-one {
  width: 420px;
  height: 420px;
  right: -180px;
  top: -220px;
}

.glow-two {
  width: 260px;
  height: 260px;
  left: 32%;
  bottom: -190px;
}

.hero-copy {
  position: relative;
  z-index: 2;
  max-width: 650px;
}

.hero-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #a7f3e8;
  font-size: 11px;
  letter-spacing: 0.15em;
  margin-bottom: 12px;
}

.hero-eyebrow::before {
  content: '';
  width: 22px;
  height: 1px;
  background: #7ce3d6;
}

.hero-copy h1 {
  margin: 0 0 10px;
  font-size: clamp(26px, 3vw, 36px);
  line-height: 1.3;
  letter-spacing: 0.01em;
}

.hero-copy p {
  margin: 0 0 22px;
  max-width: 530px;
  color: rgba(255, 255, 255, 0.66);
  font-size: 14px;
  line-height: 1.75;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.hero-actions .el-button {
  height: 40px;
}

.hero-ghost-button {
  color: #fff !important;
  background: rgba(255, 255, 255, 0.1) !important;
  border-color: rgba(255, 255, 255, 0.22) !important;
}

.hero-ghost-button:hover {
  background: rgba(255, 255, 255, 0.18) !important;
}

.hero-art {
  position: relative;
  z-index: 1;
  width: 260px;
  height: 180px;
  flex-shrink: 0;
}

.art-card {
  position: absolute;
  background: rgba(255, 255, 255, 0.13);
  border: 1px solid rgba(255, 255, 255, 0.2);
  box-shadow: 0 18px 40px rgba(6, 8, 32, 0.22);
  backdrop-filter: blur(12px);
  border-radius: 18px;
}

.art-card-main {
  width: 190px;
  padding: 16px;
  right: 22px;
  top: 22px;
  transform: rotate(3deg);
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.art-card-icon {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.18);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #a7f3e8;
  font-size: 18px;
}

.art-card-main span {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.55);
}

.art-card-main strong {
  font-size: 14px;
  line-height: 1.4;
  min-height: 40px;
}

.art-card-main small {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.55);
}

.art-card-small {
  width: 122px;
  padding: 12px 14px;
  right: 0;
  bottom: 8px;
  transform: rotate(-5deg);
  display: flex;
  align-items: center;
  gap: 8px;
  color: #a7f3e8;
  background: rgba(16, 153, 139, 0.35);
}

.art-card-small .el-icon {
  font-size: 20px;
}

.art-card-small span {
  font-size: 12px;
  color: #fff;
}

.art-card-round {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  right: 172px;
  bottom: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: rgba(249, 115, 22, 0.55);
  font-size: 24px;
}

.home-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-top: 20px;
}

.metric-card {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  background: #fff;
  border: 1px solid rgba(226, 231, 244, 0.9);
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(31, 47, 82, 0.05);
}

.metric-icon {
  width: 44px;
  height: 44px;
  border-radius: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 21px;
  flex: 0 0 44px;
}

.metric-icon.purple {
  color: #4f46e5;
  background: #efedff;
}

.metric-icon.teal {
  color: #0f9f8d;
  background: #e7fbf7;
}

.metric-icon.orange {
  color: #e97c0b;
  background: #fff4e5;
}

.metric-icon.blue {
  color: #0b82c6;
  background: #e8f5ff;
}

.metric-card div:last-child {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.metric-card span {
  color: #8a93a8;
  font-size: 12px;
}

.metric-card strong {
  color: #1b2641;
  font-size: 24px;
  line-height: 1.25;
}

.announcement-strip {
  margin-top: 22px;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 15px 18px;
  background: #fff;
  border: 1px solid rgba(255, 218, 168, 0.65);
  border-radius: 15px;
  box-shadow: 0 6px 18px rgba(155, 111, 42, 0.04);
}

.announcement-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #d97706;
  font-weight: 700;
  font-size: 13px;
  white-space: nowrap;
}

.announcement-content {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 10px;
}

.announcement-content strong {
  white-space: nowrap;
  color: #27324c;
  font-size: 13px;
}

.announcement-content span {
  color: #8a93a8;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.announcement-strip button {
  border: none;
  background: none;
  color: #6366f1;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  cursor: pointer;
  white-space: nowrap;
}

.home-section {
  margin-top: 28px;
}

.section-heading {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 16px;
}

.section-kicker {
  display: block;
  color: #8e94a9;
  font-size: 10px;
  letter-spacing: 0.16em;
  margin-bottom: 4px;
}

.section-heading h2 {
  margin: 0;
  font-size: 22px;
  color: #1b2641;
}

.activity-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.empty-action {
  margin-top: 16px;
}

@media (max-width: 1180px) {
  .home-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .hero-art {
    display: none;
  }

  .activity-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .home-hero {
    padding: 26px 22px;
  }

  .home-metrics {
    grid-template-columns: 1fr;
  }

  .announcement-strip {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .announcement-content {
    flex-basis: 100%;
    flex-direction: column;
    align-items: flex-start;
    gap: 5px;
  }

  .announcement-content span {
    white-space: normal;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
  }

  .activity-grid {
    grid-template-columns: 1fr;
  }
}
</style>
