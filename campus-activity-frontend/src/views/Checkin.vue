<template>
  <div class="page-container checkin-result-page">
    <div class="result-shell">
      <div v-if="loading" class="result-card loading-card">
        <el-icon class="loading-icon"><Loading /></el-icon>
        <h1>正在确认签到信息</h1>
        <p>请稍候，系统正在校验活动与签到码。</p>
      </div>

      <div v-else-if="success" class="result-card success-card">
        <div class="result-icon success"><el-icon><Check /></el-icon></div>
        <span class="result-eyebrow">CHECK-IN SUCCESS</span>
        <h1>签到成功</h1>
        <p class="result-desc">{{ activity?.title || '活动签到' }}</p>
        <div class="result-info">
          <span>签到人：{{ result?.signName || userStore.user?.realName }}</span>
          <span>签到方式：签到码</span>
          <span>签到时间：{{ formatDateTime(result?.checkinTime) }}</span>
        </div>
        <div class="result-actions">
          <el-button type="primary" round @click="router.replace(`/activities/${activityId}`)">返回活动详情</el-button>
          <el-button round @click="router.replace('/home')">返回首页</el-button>
        </div>
      </div>

      <div v-else class="result-card fail-card">
        <div class="result-icon fail"><el-icon><Close /></el-icon></div>
        <span class="result-eyebrow">CHECK-IN FAILED</span>
        <h1>暂未完成签到</h1>
        <p class="result-desc">{{ errorMessage }}</p>
        <div class="result-actions">
          <el-button type="primary" round @click="router.replace('/activities')">返回活动广场</el-button>
          <el-button round @click="router.replace('/home')">返回首页</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getActivity } from '@/api/activity'
import { studentCheckin } from '@/api/checkin'
import { useUserStore } from '@/store/user'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(true)
const success = ref(false)
const result = ref(null)
const activity = ref(null)
const errorMessage = ref('')
const activityId = Number(route.query.activityId)
const code = typeof route.query.code === 'string' ? route.query.code : ''

async function confirmCheckin() {
  if (!activityId || !code) {
    loading.value = false
    errorMessage.value = '二维码缺少活动或签到码参数，请让组织者重新展示签到二维码。'
    return
  }
  try {
    result.value = await studentCheckin(activityId, code)
    success.value = true
    try {
      activity.value = await getActivity(activityId)
    } catch {
      activity.value = null
    }
  } catch (error) {
    const responseMessage = error?.response?.data?.message
    errorMessage.value = responseMessage || '签到失败，请确认签到码是否有效，或联系活动组织者手动补签。'
  } finally {
    loading.value = false
  }
}

onMounted(confirmCheckin)
</script>

<style scoped>
.checkin-result-page {
  min-height: calc(100vh - 68px);
  display: flex;
  align-items: center;
  justify-content: center;
}

.result-shell {
  width: 100%;
  max-width: 640px;
}

.result-card {
  padding: 44px 40px;
  border-radius: 26px;
  background: #fff;
  border: 1px solid #e8ecf5;
  box-shadow: 0 24px 60px rgba(39, 47, 111, 0.12);
  text-align: center;
}

.loading-card .loading-icon {
  font-size: 48px;
  color: var(--campus-primary);
  animation: spin 1.2s linear infinite;
}

.result-icon {
  width: 80px;
  height: 80px;
  margin: 0 auto 18px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40px;
  color: #fff;
}

.result-icon.success {
  background: linear-gradient(135deg, #10b45f, #20c997);
  box-shadow: 0 14px 30px rgba(16, 180, 95, 0.28);
}

.result-icon.fail {
  background: linear-gradient(135deg, #e14b57, #f47c7c);
  box-shadow: 0 14px 30px rgba(225, 75, 87, 0.22);
}

.result-eyebrow {
  color: #9aa2b4;
  font-size: 10px;
  letter-spacing: 0.18em;
  font-weight: 700;
}

.result-card h1 {
  margin: 7px 0 8px;
  color: #1d2943;
  font-size: 27px;
}

.result-desc {
  margin: 0;
  color: #7c879c;
  font-size: 14px;
  line-height: 1.8;
}

.result-info {
  margin: 20px auto;
  padding: 16px 20px;
  max-width: 410px;
  border-radius: 14px;
  background: #f8fbfa;
  border: 1px solid #def3e9;
  display: flex;
  flex-direction: column;
  gap: 8px;
  color: #5f756a;
  font-size: 13px;
}

.result-actions {
  display: flex;
  justify-content: center;
  gap: 10px;
  margin-top: 24px;
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 600px) {
  .result-card {
    padding: 34px 22px;
  }
}
</style>
