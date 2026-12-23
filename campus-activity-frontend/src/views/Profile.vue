<template>
  <div class="page-container profile-page" v-loading="loading">
    <div class="profile-hero">
      <div class="profile-hero-bg"></div>
      <div class="profile-identity">
        <el-upload
          class="avatar-upload"
          action="#"
          :show-file-list="false"
          :before-upload="beforeAvatarUpload"
          :http-request="handleAvatarUpload"
          :disabled="avatarUploading"
          accept="image/jpeg,image/png,image/gif"
        >
          <div class="avatar-wrap">
            <el-avatar v-if="userStore.user?.avatarUrl" :size="92" :src="userStore.user.avatarUrl" />
            <el-avatar v-else :size="92" class="avatar-fallback">{{ avatarText(userStore.user?.realName) }}</el-avatar>
            <div class="avatar-mask">
              <el-icon><Camera /></el-icon>
            </div>
          </div>
        </el-upload>
        <div class="identity-info">
          <span class="identity-kicker">MY PROFILE</span>
          <h1>{{ userStore.user?.realName || userStore.user?.username }}</h1>
          <div class="identity-tags">
            <el-tag :type="roleType(userStore.user?.role)" effect="light" round>{{ roleLabel(userStore.user?.role) }}</el-tag>
            <el-tag v-if="userStore.user?.studentId" effect="plain" round>学号 {{ userStore.user.studentId }}</el-tag>
            <el-tag effect="plain" round>{{ userStore.user?.collegeClub || '未填写学院/社团' }}</el-tag>
          </div>
        </div>
      </div>
      <div class="profile-hero-actions">
        <el-button round @click="openPasswordDialog">
          <el-icon><Lock /></el-icon>
          修改密码
        </el-button>
      </div>
    </div>

    <section class="overview-grid">
      <div v-if="!userStore.isAdmin" class="overview-card">
        <div class="overview-icon purple"><el-icon><Tickets /></el-icon></div>
        <div>
          <span>我的报名</span>
          <strong>{{ overview?.registrationCount ?? 0 }}</strong>
        </div>
      </div>
      <div v-if="!userStore.isAdmin" class="overview-card">
        <div class="overview-icon teal"><el-icon><CircleCheck /></el-icon></div>
        <div>
          <span>已签到</span>
          <strong>{{ overview?.checkinCount ?? 0 }}</strong>
        </div>
      </div>
      <div v-if="canFavorite" class="overview-card">
        <div class="overview-icon orange"><el-icon><Star /></el-icon></div>
        <div>
          <span>我的收藏</span>
          <strong>{{ overview?.favoriteCount ?? 0 }}</strong>
        </div>
      </div>
      <div class="overview-card">
        <div class="overview-icon blue"><el-icon><Bell /></el-icon></div>
        <div>
          <span>未读通知</span>
          <strong>{{ overview?.unreadCount ?? 0 }}</strong>
        </div>
      </div>
      <div v-if="userStore.isOrganizer" class="overview-card">
        <div class="overview-icon purple"><el-icon><Calendar /></el-icon></div>
        <div>
          <span>发布的活动</span>
          <strong>{{ overview?.publishedActivityCount ?? 0 }}</strong>
        </div>
      </div>
    </section>

    <section class="profile-grid">
      <article class="panel profile-form-panel">
        <div class="panel-title">
          <span>基本资料</span>
          <small class="muted">带 * 为必填项</small>
        </div>
        <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-position="top">
          <div class="form-row">
            <el-form-item label="用户名">
              <el-input v-model="userStore.user.username" disabled />
            </el-form-item>
            <el-form-item label="学号">
              <el-input v-model="userStore.user.studentId" disabled />
            </el-form-item>
          </div>
          <div class="form-row">
            <el-form-item label="真实姓名" prop="realName">
              <el-input v-model="profileForm.realName" maxlength="50" />
            </el-form-item>
            <el-form-item label="联系方式" prop="contact">
              <el-input v-model="profileForm.contact" maxlength="50" />
            </el-form-item>
          </div>
          <el-form-item label="学院/社团" prop="collegeClub">
            <el-input v-model="profileForm.collegeClub" maxlength="100" placeholder="请输入学院或社团" />
          </el-form-item>
        </el-form>
        <div class="form-footer">
          <el-button type="primary" :loading="profileSaving" @click="saveProfile">保存资料</el-button>
          <el-button @click="resetProfileForm">重置</el-button>
        </div>
        <div class="account-notes">
          <span><el-icon><CircleCheck /></el-icon>账号状态：{{ accountStatusLabel(userStore.user?.accountStatus) }}</span>
          <span><el-icon><Timer /></el-icon>注册时间：{{ formatDateTime(userStore.user?.createdAt) }}</span>
        </div>
      </article>

      <div class="right-column">
        <article v-if="userStore.isStudent" class="panel organizer-panel">
          <div class="panel-title">
            <span>组织者资格申请</span>
            <el-tag v-if="application" :type="applicationStatusType(application.status)" effect="light" round>
              {{ applicationStatusLabel(application.status) }}
            </el-tag>
          </div>

          <template v-if="application">
            <p class="application-reason">{{ application.reason }}</p>
            <div class="application-meta">
              <span>所属学院/社团：{{ application.collegeClub }}</span>
              <span>申请时间：{{ formatDateTime(application.createdAt) }}</span>
              <span v-if="application.reviewedAt">审批时间：{{ formatDateTime(application.reviewedAt) }}</span>
            </div>
            <el-alert
              v-if="application.status === 'REJECTED'"
              type="error"
              :closable="false"
              show-icon
              :title="`申请未通过：${application.rejectReason || '请补充材料后重新申请'}`"
            />
            <el-button
              v-if="application.status === 'REJECTED'"
              type="primary"
              plain
              round
              @click="openApplyDialog"
            >
              重新申请
            </el-button>
            <el-alert
              v-else-if="application.status === 'PENDING'"
              type="info"
              :closable="false"
              show-icon
              title="申请正在等待管理员审批，请耐心等待。"
            />
            <div v-else class="approved-note">
              <el-icon><CircleCheckFilled /></el-icon>
              你已具备活动组织者资格，可以发布和管理活动。
            </div>
          </template>

          <template v-else>
            <p class="apply-intro">如果你希望发布和管理校园活动，可以提交组织者申请。审核通过后将保留学生全部权限，但不可报名本人创建的活动。</p>
            <el-button type="primary" round @click="openApplyDialog">
              <el-icon><EditPen /></el-icon>
              申请成为组织者
            </el-button>
          </template>
        </article>

        <article v-else class="panel organizer-panel">
          <div class="panel-title">
            <span>{{ userStore.isAdmin ? '管理员账号' : '活动组织者账号' }}</span>
          </div>
          <div class="approved-note">
            <el-icon><CircleCheckFilled /></el-icon>
            {{ userStore.isAdmin ? '管理员负责活动监管、组织者审批和系统数据概览。' : '你已具备活动组织者资格，可以发布和管理校园活动。' }}
          </div>
        </article>

        <article class="panel quick-panel">
          <div class="panel-title">
            <span>快捷入口</span>
          </div>
          <div class="quick-links">
            <button v-if="canFavorite" type="button" @click="router.push('/my-registrations')">
              <el-icon><Tickets /></el-icon>
              <span>我的报名</span>
              <el-icon><ArrowRight /></el-icon>
            </button>
            <button v-if="userStore.isOrganizer" type="button" @click="router.push('/my-activities')">
              <el-icon><Management /></el-icon>
              <span>我的活动</span>
              <el-icon><ArrowRight /></el-icon>
            </button>
            <button type="button" @click="router.push('/notifications')">
              <el-icon><Bell /></el-icon>
              <span>通知公告</span>
              <el-icon><ArrowRight /></el-icon>
            </button>
          </div>
        </article>
      </div>
    </section>

    <section v-if="canFavorite" class="favorites-section">
      <div class="section-heading">
        <div>
          <span class="section-kicker">FAVORITES</span>
          <h2>我的收藏</h2>
        </div>
        <span class="muted">共收藏 {{ favoriteTotal }} 场活动</span>
      </div>
      <div v-loading="favoriteLoading">
        <div v-if="favorites.length" class="activity-grid">
          <ActivityCard v-for="activity in favorites" :key="activity.id" :activity="activity">
            <template #actions>
              <el-button size="small" type="danger" plain @click="handleRemoveFavorite(activity)">取消收藏</el-button>
            </template>
          </ActivityCard>
        </div>
        <div v-else class="empty-state panel">
          <el-icon><Star /></el-icon>
          <div>还没有收藏活动</div>
          <p class="muted">在活动详情中收藏感兴趣的活动，方便随时查看</p>
        </div>
      </div>
      <div v-if="favoriteTotal > 0" class="pagination-wrap">
        <el-pagination
          v-model:current-page="favoritePage"
          :page-size="favoriteSize"
          :total="favoriteTotal"
          background
          layout="total, prev, pager, next"
          @current-change="loadFavorites"
        />
      </div>
    </section>

    <el-dialog v-model="applyVisible" title="申请成为活动组织者" width="520px" destroy-on-close>
      <el-form ref="applyFormRef" :model="applyForm" :rules="applyRules" label-position="top">
        <el-form-item label="所属学院/社团" prop="collegeClub">
          <el-input v-model="applyForm.collegeClub" maxlength="100" placeholder="请输入学院或社团" />
        </el-form-item>
        <el-form-item label="联系方式" prop="contact">
          <el-input v-model="applyForm.contact" maxlength="50" />
        </el-form-item>
        <el-form-item label="申请理由" prop="reason">
          <el-input v-model="applyForm.reason" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请说明你申请组织者的原因和相关经历" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyVisible = false">取消</el-button>
        <el-button type="primary" :loading="applyLoading" @click="submitApplication">提交申请</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="passwordVisible" title="修改密码" width="460px" destroy-on-close>
      <el-alert type="info" :closable="false" show-icon title="修改密码后当前登录状态会失效，需要重新登录。" />
      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-position="top" class="password-form">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="6-20位，需同时包含字母和数字" />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="passwordVisible = false">取消</el-button>
        <el-button type="primary" :loading="passwordSaving" @click="submitPassword">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import ActivityCard from '@/components/ActivityCard.vue'
import { changePassword, applyOrganizer, getMyOrganizerApplication } from '@/api/auth'
import {
  getMyFavorites,
  getProfileOverview,
  removeFavorite,
  updateProfile,
  uploadAvatar
} from '@/api/profile'
import { useUserStore } from '@/store/user'
import {
  ACCOUNT_STATUS_LABELS,
  applicationStatusLabel,
  applicationStatusType,
  avatarText,
  formatDateTime,
  roleLabel,
  roleType
} from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const overview = ref(null)
const favorites = ref([])
const favoriteTotal = ref(0)
const favoritePage = ref(1)
const favoriteSize = ref(6)
const favoriteLoading = ref(false)
const application = ref(null)
const profileFormRef = ref()
const profileSaving = ref(false)
const avatarUploading = ref(false)
const profileForm = reactive({
  realName: '',
  collegeClub: '',
  contact: ''
})
const profileRules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  contact: [{ required: true, message: '请输入联系方式', trigger: 'blur' }]
}

const applyVisible = ref(false)
const applyLoading = ref(false)
const applyFormRef = ref()
const applyForm = reactive({ collegeClub: '', contact: '', reason: '' })
const applyRules = {
  collegeClub: [{ required: true, message: '请输入所属学院/社团', trigger: 'blur' }],
  contact: [{ required: true, message: '请输入联系方式', trigger: 'blur' }],
  reason: [
    { required: true, message: '请输入申请理由', trigger: 'blur' },
    { min: 5, max: 500, message: '申请理由长度需为5-500个字符', trigger: 'blur' }
  ]
}

const passwordVisible = ref(false)
const passwordSaving = ref(false)
const passwordFormRef = ref()
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const validatePasswordConfirm = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}
const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { pattern: /^(?=.*[A-Za-z])(?=.*\d).{6,20}$/, message: '新密码长度6-20位，必须同时包含字母和数字', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validatePasswordConfirm, trigger: 'blur' }
  ]
}

const canFavorite = computed(() => ['STUDENT', 'ORGANIZER'].includes(userStore.user?.role))

function accountStatusLabel(status) {
  return ACCOUNT_STATUS_LABELS[status] || status || '-'
}

function resetProfileForm() {
  profileForm.realName = userStore.user?.realName || ''
  profileForm.collegeClub = userStore.user?.collegeClub || ''
  profileForm.contact = userStore.user?.contact || ''
}

async function loadOverview() {
  try {
    overview.value = await getProfileOverview()
    userStore.unreadCount = overview.value?.unreadCount ?? 0
  } catch {
    overview.value = null
  }
}

async function loadFavorites() {
  if (!canFavorite.value) {
    favorites.value = []
    favoriteTotal.value = 0
    return
  }
  favoriteLoading.value = true
  try {
    const data = await getMyFavorites({ page: favoritePage.value, size: favoriteSize.value })
    favorites.value = data.records || []
    favoriteTotal.value = data.total || 0
  } catch {
    favorites.value = []
    favoriteTotal.value = 0
  } finally {
    favoriteLoading.value = false
  }
}

async function loadApplication() {
  if (!userStore.isStudent) {
    application.value = null
    return
  }
  try {
    application.value = await getMyOrganizerApplication()
  } catch {
    application.value = null
  }
}

function beforeAvatarUpload(file) {
  if (!['image/jpeg', 'image/png', 'image/gif'].includes(file.type)) {
    ElMessage.warning('仅支持 jpg、jpeg、png、gif 图片')
    return false
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('头像图片不能超过 2MB')
    return false
  }
  return true
}

async function handleAvatarUpload(options) {
  avatarUploading.value = true
  try {
    const user = await uploadAvatar(options.file)
    userStore.setUser(user)
    ElMessage.success('头像已更新')
    options.onSuccess?.(user)
  } catch (error) {
    options.onError?.(error)
  } finally {
    avatarUploading.value = false
  }
}

async function saveProfile() {
  try {
    await profileFormRef.value.validate()
  } catch {
    return
  }
  profileSaving.value = true
  try {
    const user = await updateProfile({ ...profileForm })
    userStore.setUser(user)
    ElMessage.success('个人资料已保存')
  } catch {
    // 拦截器已提示
  } finally {
    profileSaving.value = false
  }
}

function openApplyDialog() {
  applyForm.collegeClub = userStore.user?.collegeClub || ''
  applyForm.contact = userStore.user?.contact || ''
  applyForm.reason = ''
  applyVisible.value = true
}

async function submitApplication() {
  try {
    await applyFormRef.value.validate()
  } catch {
    return
  }
  applyLoading.value = true
  try {
    application.value = await applyOrganizer({ ...applyForm })
    ElMessage.success('申请已提交，等待管理员审批')
    applyVisible.value = false
  } catch {
    // 拦截器已提示
  } finally {
    applyLoading.value = false
  }
}

async function handleRemoveFavorite(activity) {
  try {
    await ElMessageBox.confirm(`确定取消收藏《${activity.title}》吗？`, '取消收藏', {
      confirmButtonText: '取消收藏',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await removeFavorite(activity.id)
    ElMessage.success('已取消收藏')
    if (favorites.value.length === 1 && favoritePage.value > 1) {
      favoritePage.value -= 1
    }
    await Promise.allSettled([loadFavorites(), loadOverview()])
  } catch {
    // 拦截器已提示
  }
}

function openPasswordDialog() {
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordVisible.value = true
}

async function submitPassword() {
  try {
    await passwordFormRef.value.validate()
  } catch {
    return
  }
  passwordSaving.value = true
  try {
    await changePassword({ ...passwordForm })
    ElMessage.success('密码修改成功，请使用新密码重新登录')
    passwordVisible.value = false
    userStore.clearSession()
    await router.replace({ name: 'login' })
  } catch {
    // 拦截器已提示
  } finally {
    passwordSaving.value = false
  }
}

onMounted(async () => {
  loading.value = true
  resetProfileForm()
  try {
    await Promise.allSettled([loadOverview(), loadFavorites(), loadApplication()])
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.profile-hero {
  position: relative;
  overflow: hidden;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  padding: 28px 30px;
  border-radius: 22px;
  background: radial-gradient(circle at 92% 15%, rgba(99, 102, 241, 0.65), transparent 30%),
    linear-gradient(135deg, #202658 0%, #30327a 60%, #433ea9 100%);
  color: #fff;
  box-shadow: 0 20px 42px rgba(38, 45, 112, 0.18);
}

.profile-hero-bg {
  position: absolute;
  width: 420px;
  height: 420px;
  right: -180px;
  top: -280px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 50%;
  box-shadow: 0 0 0 60px rgba(255, 255, 255, 0.03);
}

.profile-identity {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 20px;
}

.avatar-wrap {
  position: relative;
  width: 92px;
  height: 92px;
  border-radius: 50%;
  overflow: hidden;
  cursor: pointer;
  border: 3px solid rgba(255, 255, 255, 0.35);
  box-shadow: 0 10px 24px rgba(5, 8, 28, 0.25);
}

.avatar-fallback {
  width: 92px;
  height: 92px;
  background: linear-gradient(135deg, #5b53e6, #22b8a6);
  color: #fff;
  font-size: 33px;
  font-weight: 700;
}

.avatar-mask {
  position: absolute;
  inset: 0;
  background: rgba(15, 21, 45, 0.55);
  color: #fff;
  opacity: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  transition: opacity 0.2s;
}

.avatar-wrap:hover .avatar-mask {
  opacity: 1;
}

.identity-kicker {
  font-size: 10px;
  letter-spacing: 0.2em;
  color: #a7f3e8;
}

.identity-info h1 {
  margin: 4px 0 8px;
  font-size: 28px;
}

.identity-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.profile-hero-actions {
  position: relative;
  z-index: 1;
}

.profile-hero-actions .el-button {
  color: #fff;
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.22);
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 14px;
  margin-top: 18px;
}

.overview-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  background: #fff;
  border: 1px solid #e8ecf5;
  border-radius: 15px;
  box-shadow: 0 6px 18px rgba(31, 47, 82, 0.04);
}

.overview-icon {
  width: 40px;
  height: 40px;
  flex: 0 0 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
}

.overview-icon.purple {
  color: #4f46e5;
  background: #efedff;
}

.overview-icon.teal {
  color: #0f9f8d;
  background: #e7fbf7;
}

.overview-icon.orange {
  color: #e47a12;
  background: #fff4e5;
}

.overview-icon.blue {
  color: #0b82c6;
  background: #e8f5ff;
}

.overview-card > div:last-child {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.overview-card span {
  color: #8b94a9;
  font-size: 12px;
}

.overview-card strong {
  color: #26324f;
  font-size: 23px;
}

.profile-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(0, 0.8fr);
  gap: 18px;
  margin-top: 18px;
  align-items: start;
}

.profile-form-panel {
  padding: 24px 26px;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.form-footer {
  display: flex;
  gap: 10px;
  padding-top: 6px;
}

.account-notes {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 20px;
  padding-top: 15px;
  border-top: 1px dashed #e7ebf4;
  color: #959db0;
  font-size: 12px;
}

.account-notes span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.right-column {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.organizer-panel,
.quick-panel {
  padding: 22px;
}

.apply-intro {
  margin: 0 0 16px;
  color: #7e879d;
  font-size: 13px;
  line-height: 1.75;
}

.application-reason {
  margin: 0 0 12px;
  color: #4f5a74;
  font-size: 13px;
  line-height: 1.7;
  padding: 12px;
  border-radius: 11px;
  background: #f8f9fe;
}

.application-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 14px;
  color: #929aaf;
  font-size: 12px;
}

.organizer-panel .el-alert,
.organizer-panel > .el-button {
  margin-top: 10px;
}

.approved-note {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 12px;
  border-radius: 11px;
  background: #effcf8;
  color: #167f70;
  font-size: 12px;
  line-height: 1.65;
}

.approved-note .el-icon {
  flex-shrink: 0;
  margin-top: 2px;
  font-size: 16px;
}

.quick-links {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.quick-links button {
  display: flex;
  align-items: center;
  gap: 9px;
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #edf0f8;
  border-radius: 10px;
  background: #fafbfe;
  color: #536079;
  cursor: pointer;
  font-size: 12px;
  transition: all 0.2s;
}

.quick-links button:hover {
  color: #4f46e5;
  border-color: #d8d4ff;
  background: #f8f7ff;
}

.quick-links button span {
  flex: 1;
  text-align: left;
}

.favorites-section {
  margin-top: 30px;
}

.section-heading {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 15px;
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

.empty-state p {
  margin: 6px 0 0;
  font-size: 12px;
}

.password-form {
  margin-top: 16px;
}

@media (max-width: 1050px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }

  .activity-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .profile-hero {
    flex-direction: column;
    align-items: flex-start;
    padding: 22px 18px;
  }

  .profile-identity {
    flex-direction: column;
    align-items: flex-start;
  }

  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .activity-grid {
    grid-template-columns: 1fr;
  }
}
</style>
