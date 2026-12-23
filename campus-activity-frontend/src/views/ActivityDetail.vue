<template>
  <div class="page-container detail-page" v-loading="loading">
    <div class="detail-topbar">
      <el-button text @click="router.push('/activities')">
        <el-icon><ArrowLeft /></el-icon>
        返回活动广场
      </el-button>
    </div>

    <template v-if="activity">
      <el-alert
        v-if="activity.status === 'CANCELED'"
        class="cancel-alert"
        type="error"
        :closable="false"
        show-icon
        :title="`活动已取消${activity.cancelReason ? `：${activity.cancelReason}` : ''}`"
      />

      <section class="detail-hero">
        <div class="hero-cover">
          <img
            v-if="activity.coverUrl && !coverBroken"
            :src="activity.coverUrl"
            :alt="activity.title"
            class="hero-cover-image"
            @error="coverBroken = true"
          />
          <div v-else class="hero-cover-placeholder" :class="`tone-${Number(activity.categoryId || 1) % 6}`">
            <span class="placeholder-ring ring-one"></span>
            <span class="placeholder-ring ring-two"></span>
            <span>{{ activity.categoryName || '校园活动' }}</span>
            <strong>{{ activity.title?.slice(0, 1) || '活' }}</strong>
          </div>
        </div>

        <div class="hero-info">
          <div class="hero-tags">
            <el-tag :type="activityStatusType(activity.status)" effect="dark" round>{{ activityStatusLabel(activity.status) }}</el-tag>
            <el-tag v-if="activity.categoryName" effect="plain" round>{{ activity.categoryName }}</el-tag>
            <el-tag v-if="isOwner" effect="plain" round type="warning">我发布的活动</el-tag>
          </div>
          <h1>{{ activity.title }}</h1>
          <div class="hero-meta">
            <span><el-icon><UserFilled /></el-icon>{{ activity.organizerName }}</span>
            <span><el-icon><Clock /></el-icon>{{ formatDateTime(activity.startTime) }} 至 {{ formatDateTime(activity.endTime) }}</span>
            <span><el-icon><Location /></el-icon>{{ activity.location }}</span>
          </div>

          <div class="hero-counts">
            <div>
              <strong>{{ activity.approvedCount }}</strong>
              <span>已通过报名</span>
            </div>
            <div>
              <strong>{{ activity.occupiedCount }}</strong>
              <span>已占名额</span>
            </div>
            <div>
              <strong>{{ activity.remaining }}</strong>
              <span>剩余名额</span>
            </div>
            <div>
              <strong>{{ activity.capacity }}</strong>
              <span>报名限额</span>
            </div>
          </div>

          <div class="hero-actions">
            <el-button
              v-if="canFavorite"
              :type="activity.favorite ? 'warning' : 'default'"
              round
              :loading="favoriteLoading"
              @click="toggleFavorite"
            >
              <el-icon><StarFilled v-if="activity.favorite" /><Star v-else /></el-icon>
              {{ activity.favorite ? '已收藏' : '收藏活动' }}
            </el-button>

            <template v-if="canParticipate && !isOwner">
              <el-button v-if="canSignup" type="primary" size="large" round @click="openRegister">
                {{ activity.myRegistrationStatus === 'CANCELED' ? '重新报名' : '报名参加' }}
              </el-button>
              <el-tag v-else-if="activity.status === 'REGISTRATION' && !activity.myRegistrationStatus && activity.remaining <= 0" type="info" effect="plain" size="large">名额已满</el-tag>
              <el-tag v-else-if="activity.myRegistrationStatus === 'REJECTED'" type="danger" effect="plain" size="large">报名未通过</el-tag>
              <el-button
                v-if="canCancelRegistration"
                type="danger"
                plain
                round
                @click="handleCancelRegistration"
              >
                取消报名
              </el-button>
              <el-button v-if="canCheckin" type="success" size="large" round @click="openCheckin">
                <el-icon><CircleCheck /></el-icon>
                立即签到
              </el-button>
              <el-tag v-else-if="activity.myRegistrationStatus === 'APPROVED' && activity.myCheckinStatus === 'CHECKED_IN'" type="success" effect="plain" size="large">
                已签到
              </el-tag>
            </template>

            <el-button v-if="canEdit" round @click="router.push(`/activities/${activity.id}/edit`)">
              <el-icon><Edit /></el-icon>
              {{ activity.status === 'ONGOING' ? '补充说明' : '编辑活动' }}
            </el-button>
            <el-button v-if="canCancelActivity" type="danger" plain round @click="cancelActivityVisible = true">
              <el-icon><CircleClose /></el-icon>
              取消活动
            </el-button>
            <el-button v-if="canRemind" round :loading="reminderLoading" @click="sendActivityReminder">
              <el-icon><Bell /></el-icon>
              发送提醒
            </el-button>
          </div>

          <div v-if="activity.myRegistrationStatus" class="my-registration-banner" :class="`banner-${activity.myRegistrationStatus.toLowerCase()}`">
            <span>我的报名状态</span>
            <el-tag :type="registrationStatusType(activity.myRegistrationStatus)" round>
              {{ registrationStatusLabel(activity.myRegistrationStatus) }}
            </el-tag>
            <span v-if="activity.myRegistrationStatus === 'APPROVED'">签到状态：{{ checkinStatusLabel(activity.myCheckinStatus) }}</span>
            <span v-if="activity.myRegistrationStatus === 'APPROVED' && !signWindowOpen && activity.status !== 'CANCELED'">
              签到窗口：{{ formatDateTime(signWindowStart) }} 至 {{ formatDateTime(signWindowEnd) }}
            </span>
          </div>
        </div>
      </section>

      <section class="detail-grid">
        <article class="panel">
          <h2 class="panel-title">活动详情</h2>
          <div class="activity-description break-text">{{ activity.description }}</div>

          <div class="rule-grid">
            <div class="rule-card">
              <el-icon><Clock /></el-icon>
              <div>
                <strong>活动时间</strong>
                <span>{{ formatDateTime(activity.startTime) }} - {{ formatDateTime(activity.endTime) }}</span>
              </div>
            </div>
            <div class="rule-card">
              <el-icon><Location /></el-icon>
              <div>
                <strong>活动地点</strong>
                <span>{{ activity.location }}</span>
              </div>
            </div>
            <div class="rule-card">
              <el-icon><UserFilled /></el-icon>
              <div>
                <strong>主办组织者</strong>
                <span>{{ activity.organizerName }}</span>
              </div>
            </div>
            <div class="rule-card">
              <el-icon><Tickets /></el-icon>
              <div>
                <strong>名额规则</strong>
                <span>待审核与已通过均占用名额，拒绝或取消后释放</span>
              </div>
            </div>
          </div>
        </article>

        <aside class="panel side-panel">
          <h2 class="panel-title">参与须知</h2>
          <ul class="notice-list">
            <li><span>1</span>报名前请确认活动时间与地点，联系方式务必填写准确。</li>
            <li><span>2</span>同一账号在同一活动中仅保留一条报名记录，审核拒绝后不可再次报名。</li>
            <li><span>3</span>已通过报名的学生请在签到窗口内完成签到，活动开始前 30 分钟开放签到。</li>
            <li><span>4</span>活动开始后不能取消报名；已取消的活动报名将自动失效。</li>
          </ul>

          <div v-if="canManage" class="manage-box">
            <div class="manage-title"><el-icon><Setting /></el-icon>活动管理</div>
            <el-button type="primary" plain @click="router.push(`/activities/${activity.id}/registrations`)">报名审核与名单</el-button>
            <el-button type="primary" plain @click="router.push(`/activities/${activity.id}/checkins`)">签到管理</el-button>
            <p>管理员与活动组织者可以审核报名、配置签到码并导出名单。</p>
          </div>
        </aside>
      </section>
    </template>

    <el-dialog v-model="registerVisible" title="报名活动" width="480px" destroy-on-close>
      <div class="dialog-tip">活动：{{ activity?.title }}</div>
      <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" label-position="top">
        <el-form-item label="联系方式" prop="contact">
          <el-input v-model="registerForm.contact" size="large" placeholder="请输入联系方式" />
        </el-form-item>
        <el-form-item label="报名备注">
          <el-input v-model="registerForm.remark" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="可以填写希望参加的活动环节或补充说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="registerVisible = false">取消</el-button>
        <el-button type="primary" :loading="registerLoading" @click="submitRegister">提交报名</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="checkinVisible" title="活动签到" width="460px" destroy-on-close>
      <div class="dialog-tip">
        请输入组织者提供的签到码；扫描活动现场二维码也可以自动进入签到。
      </div>
      <el-form @submit.prevent="submitCheckin">
        <el-form-item>
          <el-input v-model="checkinCode" size="large" placeholder="请输入签到码" clearable @keyup.enter="submitCheckin">
            <template #prefix><el-icon><Key /></el-icon></template>
          </el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="checkinVisible = false">取消</el-button>
        <el-button type="success" :loading="checkinLoading" @click="submitCheckin">确认签到</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="cancelActivityVisible" title="取消活动" width="460px" destroy-on-close>
      <el-alert type="warning" :closable="false" show-icon title="取消活动后不可恢复，所有待审核和已通过报名将联动取消。" />
      <el-form class="cancel-form" @submit.prevent="submitCancelActivity">
        <el-form-item label="取消原因" required>
          <el-input v-model="cancelReason" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="请填写取消活动的原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelActivityVisible = false">再想想</el-button>
        <el-button type="danger" :loading="cancelActivityLoading" @click="submitCancelActivity">确认取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { cancelActivity, getActivity } from '@/api/activity'
import { registerActivity, cancelRegistration } from '@/api/registration'
import { studentCheckin } from '@/api/checkin'
import { sendReminder } from '@/api/notification'
import { addFavorite, removeFavorite } from '@/api/profile'
import { useUserStore } from '@/store/user'
import { useRegistrationStore } from '@/store/registration'
import {
  activityStatusLabel,
  activityStatusType,
  checkinStatusLabel,
  formatDateTime,
  registrationStatusLabel,
  registrationStatusType
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const registrationStore = useRegistrationStore()
const activityId = computed(() => Number(route.params.id))

const loading = ref(true)
const activity = ref(null)
const coverBroken = ref(false)
const favoriteLoading = ref(false)
const reminderLoading = ref(false)
const registerVisible = ref(false)
const registerLoading = ref(false)
const registerFormRef = ref()
const registerForm = reactive({ contact: '', remark: '' })
const checkinVisible = ref(false)
const checkinLoading = ref(false)
const checkinCode = ref('')
const cancelActivityVisible = ref(false)
const cancelActivityLoading = ref(false)
const cancelReason = ref('')

const registerRules = {
  contact: [{ required: true, message: '请输入联系方式', trigger: 'blur' }]
}

const canParticipate = computed(() => ['STUDENT', 'ORGANIZER'].includes(userStore.user?.role))
const isOwner = computed(() => userStore.isOrganizer && activity.value?.organizerId === userStore.user?.id)
const canFavorite = computed(() => canParticipate.value && !isOwner.value)
const canSignup = computed(() => {
  if (!activity.value || !canParticipate.value || isOwner.value) {
    return false
  }
  const status = activity.value.myRegistrationStatus
  return activity.value.status === 'REGISTRATION'
    && activity.value.remaining > 0
    && (!status || status === 'CANCELED')
})
const canCancelRegistration = computed(() => {
  if (!activity.value) {
    return false
  }
  const status = activity.value.myRegistrationStatus
  return ['PENDING', 'APPROVED'].includes(status)
    && activity.value.status !== 'CANCELED'
    && new Date() < new Date(activity.value.startTime)
})
const signWindowStart = computed(() => activity.value ? new Date(new Date(activity.value.startTime).getTime() - 30 * 60 * 1000) : null)
const signWindowEnd = computed(() => activity.value ? new Date(new Date(activity.value.endTime).getTime() + 30 * 60 * 1000) : null)
const signWindowOpen = computed(() => {
  if (!activity.value) {
    return false
  }
  const now = Date.now()
  return now >= signWindowStart.value.getTime()
    && now <= signWindowEnd.value.getTime()
    && activity.value.status !== 'CANCELED'
})
const canCheckin = computed(() => {
  if (!activity.value || !canParticipate.value || isOwner.value) {
    return false
  }
  return activity.value.myRegistrationStatus === 'APPROVED'
    && activity.value.myCheckinStatus !== 'CHECKED_IN'
    && signWindowOpen.value
})
const canManage = computed(() => Boolean(activity.value?.canManage) && (userStore.isAdmin || isOwner.value))
const canEdit = computed(() => isOwner.value && !['ENDED', 'CANCELED'].includes(activity.value?.status))
const canCancelActivity = computed(() => {
  if (!activity.value) {
    return false
  }
  if (activity.value.status === 'CANCELED') {
    return false
  }
  if (userStore.isAdmin) {
    return true
  }
  return isOwner.value && activity.value.status !== 'ENDED'
})
const canRemind = computed(() => canManage.value && !['ENDED', 'CANCELED'].includes(activity.value?.status))

async function load() {
  loading.value = true
  try {
    activity.value = await getActivity(activityId.value)
    coverBroken.value = false
  } catch {
    activity.value = null
  } finally {
    loading.value = false
  }
}

async function toggleFavorite() {
  if (!activity.value) {
    return
  }
  favoriteLoading.value = true
  try {
    if (activity.value.favorite) {
      await removeFavorite(activity.value.id)
      activity.value.favorite = false
      ElMessage.success('已取消收藏')
    } else {
      await addFavorite(activity.value.id)
      activity.value.favorite = true
      ElMessage.success('已收藏活动')
    }
  } catch {
    // 拦截器已提示
  } finally {
    favoriteLoading.value = false
  }
}

function openRegister() {
  registerForm.contact = userStore.user?.contact || ''
  registerForm.remark = ''
  registerVisible.value = true
}

async function submitRegister() {
  try {
    await registerFormRef.value.validate()
  } catch {
    return
  }
  registerLoading.value = true
  try {
    const result = await registerActivity(activity.value.id, { ...registerForm })
    ElMessage.success(result.message || '报名申请已提交')
    registerVisible.value = false
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    registerLoading.value = false
  }
}

async function handleCancelRegistration() {
  if (!activity.value?.myRegistrationId) {
    return
  }
  try {
    await ElMessageBox.confirm('取消报名后名额会释放，活动开始前且名额未满时仍可重新报名。确定取消吗？', '取消报名', {
      confirmButtonText: '取消报名',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await cancelRegistration(activity.value.myRegistrationId)
    ElMessage.success('报名已取消')
    if (userStore.isLoggedIn) {
      registrationStore.fetchRegistrations({ page: 1, size: 10, status: '' }).catch(() => {})
    }
    await load()
  } catch {
    // 拦截器已提示
  }
}

function openCheckin() {
  checkinCode.value = ''
  checkinVisible.value = true
}

async function submitCheckin() {
  if (!checkinCode.value.trim()) {
    ElMessage.warning('请输入签到码')
    return
  }
  checkinLoading.value = true
  try {
    await studentCheckin(activity.value.id, checkinCode.value.trim())
    ElMessage.success('签到成功')
    checkinVisible.value = false
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    checkinLoading.value = false
  }
}

async function sendActivityReminder() {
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
    const count = await sendReminder(activity.value.id)
    ElMessage.success(count > 0 ? `已发送 ${count} 条活动提醒` : '本次没有新的提醒需要发送')
  } catch {
    // 拦截器已提示
  } finally {
    reminderLoading.value = false
  }
}

async function submitCancelActivity() {
  if (!cancelReason.value.trim()) {
    ElMessage.warning('请填写取消原因')
    return
  }
  cancelActivityLoading.value = true
  try {
    await cancelActivity(activity.value.id, cancelReason.value.trim())
    ElMessage.success('活动已取消')
    cancelActivityVisible.value = false
    cancelReason.value = ''
    await load()
  } catch {
    // 拦截器已提示
  } finally {
    cancelActivityLoading.value = false
  }
}

onMounted(load)

// 同一组件在 /activities/:id 之间复用路由时，需要按新的 id 重新加载。
watch(activityId, (value) => {
  if (!Number.isFinite(value)) {
    return
  }
  registerVisible.value = false
  checkinVisible.value = false
  cancelActivityVisible.value = false
  load()
})
</script>

<style scoped>
.detail-topbar {
  margin-bottom: 8px;
}

.cancel-alert {
  margin-bottom: 16px;
  border-radius: 12px;
}

.detail-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr);
  background: #fff;
  border: 1px solid rgba(226, 231, 244, 0.9);
  border-radius: 22px;
  overflow: hidden;
  box-shadow: var(--campus-shadow);
}

.hero-cover {
  min-height: 340px;
  background: #eef0fb;
  position: relative;
}

.hero-cover-image {
  width: 100%;
  height: 100%;
  min-height: 340px;
  object-fit: cover;
  display: block;
}

.hero-cover-placeholder {
  min-height: 340px;
  width: 100%;
  height: 100%;
  color: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
}

.hero-cover-placeholder .tone-label {
  font-size: 13px;
}

.hero-cover-placeholder span:not(.placeholder-ring) {
  font-size: 12px;
  letter-spacing: 0.16em;
  opacity: 0.8;
}

.hero-cover-placeholder strong {
  font-size: 88px;
  line-height: 1.2;
  opacity: 0.92;
}

.placeholder-ring {
  position: absolute;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 50%;
}

.ring-one {
  width: 300px;
  height: 300px;
  right: -80px;
  top: -120px;
}

.ring-two {
  width: 180px;
  height: 180px;
  left: -50px;
  bottom: -80px;
}

.tone-0 {
  background: linear-gradient(135deg, #3940a8, #6d5ee8 58%, #9c8cff);
}

.tone-1 {
  background: linear-gradient(135deg, #0f766e, #14b8a6 60%, #6ee7d4);
}

.tone-2 {
  background: linear-gradient(135deg, #9a3412, #f97316 58%, #fdba74);
}

.tone-3 {
  background: linear-gradient(135deg, #4c1d95, #7c3aed 58%, #c4b5fd);
}

.tone-4 {
  background: linear-gradient(135deg, #075985, #0284c7 58%, #7dd3fc);
}

.tone-5 {
  background: linear-gradient(135deg, #9f1239, #e11d48 58%, #fda4af);
}

.hero-info {
  padding: 30px 34px;
  display: flex;
  flex-direction: column;
  gap: 13px;
}

.hero-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.hero-info h1 {
  margin: 0;
  font-size: clamp(25px, 3vw, 34px);
  line-height: 1.35;
  color: #17213a;
}

.hero-meta {
  display: flex;
  flex-direction: column;
  gap: 7px;
  color: #707b94;
  font-size: 13px;
}

.hero-meta span {
  display: inline-flex;
  align-items: flex-start;
  gap: 7px;
  line-height: 1.5;
}

.hero-meta .el-icon {
  flex-shrink: 0;
  margin-top: 2px;
  color: #9aa3b8;
}

.hero-counts {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  padding: 14px 0;
  margin-top: 2px;
  border-top: 1px solid #edf0f8;
  border-bottom: 1px solid #edf0f8;
}

.hero-counts div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.hero-counts strong {
  font-size: 24px;
  color: #1d2b53;
}

.hero-counts span {
  font-size: 11px;
  color: #9099ad;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
}

.hero-actions .el-button {
  margin-left: 0;
}

.my-registration-banner {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 11px;
  background: #f7f6ff;
  color: #5d6680;
  font-size: 12px;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 18px;
  margin-top: 18px;
  align-items: start;
}

.activity-description {
  color: #59647c;
  font-size: 14px;
  line-height: 2;
  min-height: 90px;
  padding-bottom: 8px;
}

.rule-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-top: 10px;
}

.rule-card {
  display: flex;
  gap: 11px;
  padding: 14px;
  background: #fafbfe;
  border: 1px solid #edf0f8;
  border-radius: 13px;
}

.rule-card > .el-icon {
  flex-shrink: 0;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: #efedff;
  color: #5b53e6;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

.rule-card div {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.rule-card strong {
  font-size: 13px;
  color: #27324c;
}

.rule-card span {
  font-size: 12px;
  line-height: 1.55;
  color: #8a93a8;
}

.side-panel {
  position: sticky;
  top: 88px;
}

.notice-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.notice-list li {
  display: flex;
  gap: 9px;
  color: #7d879c;
  font-size: 12px;
  line-height: 1.65;
}

.notice-list li span {
  width: 20px;
  height: 20px;
  flex: 0 0 20px;
  border-radius: 50%;
  background: #efedff;
  color: #5b53e6;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
  margin-top: 1px;
}

.manage-box {
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px dashed #e6eaf3;
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.manage-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
  color: #34405a;
  margin-bottom: 2px;
}

.manage-box .el-button {
  margin-left: 0;
  width: 100%;
}

.manage-box p {
  margin: 3px 0 0;
  color: #9aa2b5;
  font-size: 11px;
  line-height: 1.6;
}

.dialog-tip {
  padding: 10px 12px;
  margin-bottom: 16px;
  border-radius: 10px;
  background: #f7f6ff;
  color: #6f679f;
  font-size: 12px;
  line-height: 1.6;
}

.cancel-form {
  margin-top: 16px;
}

@media (max-width: 1050px) {
  .detail-hero {
    grid-template-columns: 1fr;
  }

  .hero-cover,
  .hero-cover-placeholder,
  .hero-cover-image {
    min-height: 250px;
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }

  .side-panel {
    position: static;
  }
}

@media (max-width: 640px) {
  .hero-info {
    padding: 22px 18px;
  }

  .hero-counts {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .rule-grid {
    grid-template-columns: 1fr;
  }
}
</style>
