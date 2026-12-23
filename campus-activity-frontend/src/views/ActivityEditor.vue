<template>
  <div class="page-container editor-page" v-loading="loading">
    <div class="detail-topbar">
      <el-button text @click="goBack">
        <el-icon><ArrowLeft /></el-icon>
        返回
      </el-button>
    </div>

    <div class="page-header">
      <div>
        <h1>{{ isEdit ? '编辑活动' : '发布校园活动' }}</h1>
        <p>{{ isEdit ? '完善活动信息，让同学们更好地了解你的活动' : '填写活动信息，发布一场属于校园的精彩' }}</p>
      </div>
    </div>

    <div class="editor-layout">
      <section class="panel editor-panel">
        <el-alert
          v-if="disableKeyFields"
          class="editor-alert"
          type="warning"
          :closable="false"
          show-icon
          title="活动已经开始，当前只能修改活动补充说明，其他关键信息不可再调整。"
        />

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="activity-form">
          <div class="form-section">
            <div class="section-label">基本信息</div>
            <el-form-item label="活动标题" prop="title">
              <el-input v-model="form.title" maxlength="50" show-word-limit placeholder="请输入2-50个字的吸引人的活动标题" :disabled="disableKeyFields" />
            </el-form-item>
            <div class="form-row">
              <el-form-item label="活动分类" prop="categoryId">
                <el-select v-model="form.categoryId" placeholder="请选择活动分类" :disabled="disableKeyFields">
                  <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" :disabled="category.enabled === false" />
                </el-select>
              </el-form-item>
              <el-form-item label="活动地点" prop="location">
                <el-input v-model="form.location" maxlength="100" placeholder="例如：图书馆报告厅" :disabled="disableKeyFields" />
              </el-form-item>
            </div>
          </div>

          <div class="form-section">
            <div class="section-label">时间与名额</div>
            <div class="form-row time-row">
              <el-form-item label="开始时间" prop="startTime">
                <el-date-picker
                  v-model="form.startTime"
                  type="datetime"
                  :disabled="disableKeyFields"
                  placeholder="选择活动开始时间"
                  format="YYYY-MM-DD HH:mm"
                  value-format="YYYY-MM-DDTHH:mm:ss"
                  style="width: 100%"
                />
              </el-form-item>
              <el-form-item label="结束时间" prop="endTime">
                <el-date-picker
                  v-model="form.endTime"
                  type="datetime"
                  :disabled="disableKeyFields"
                  placeholder="选择活动结束时间"
                  format="YYYY-MM-DD HH:mm"
                  value-format="YYYY-MM-DDTHH:mm:ss"
                  style="width: 100%"
                />
              </el-form-item>
            </div>
            <el-form-item label="报名限额" prop="capacity">
              <el-input-number v-model="form.capacity" :min="1" :max="5000" :disabled="disableKeyFields" />
              <span class="form-hint">待审核与已通过报名共同占用名额，拒绝或取消后释放。</span>
            </el-form-item>
          </div>

          <div class="form-section">
            <div class="section-label">活动内容</div>
            <el-form-item label="活动详情" prop="description">
              <el-input
                v-model="form.description"
                type="textarea"
                :rows="7"
                maxlength="5000"
                show-word-limit
                placeholder="介绍活动背景、流程安排、参与须知等，让同学们清楚了解活动内容"
              />
            </el-form-item>
          </div>

          <div class="form-section">
            <div class="section-label">活动封面</div>
            <el-upload
              class="cover-uploader"
              action="#"
              :show-file-list="false"
              :before-upload="beforeCoverUpload"
              :http-request="handleCoverUpload"
              :disabled="disableKeyFields || coverUploading"
              accept="image/jpeg,image/png,image/gif"
            >
              <div v-if="form.coverUrl && !coverBroken" class="cover-preview">
                <img :src="form.coverUrl" alt="活动封面" @error="coverBroken = true" />
                <div class="cover-mask"><el-icon><Refresh /></el-icon><span>更换封面</span></div>
              </div>
              <div v-else class="cover-upload-placeholder">
                <el-icon><Picture /></el-icon>
                <strong>{{ coverUploading ? '正在上传...' : '上传活动封面' }}</strong>
                <span>支持 jpg、jpeg、png、gif，大小不超过 5MB</span>
              </div>
            </el-upload>
            <p v-if="form.coverUrl" class="form-hint">封面地址：{{ form.coverUrl }}</p>
          </div>
        </el-form>

        <div class="editor-actions">
          <el-button @click="goBack">取消</el-button>
          <el-button type="primary" :loading="saving" @click="submitForm">
            {{ isEdit ? '保存修改' : '发布活动' }}
          </el-button>
        </div>
      </section>

      <aside class="panel editor-side">
        <h2 class="panel-title">发布提示</h2>
        <div class="tips">
          <div class="tip-item">
            <div class="tip-index">01</div>
            <div>
              <strong>发布时间要合理</strong>
              <span>发布活动的开始时间需要晚于当前时间，建议至少提前一天发布。</span>
            </div>
          </div>
          <div class="tip-item">
            <div class="tip-index">02</div>
            <div>
              <strong>信息要清晰</strong>
              <span>活动标题、时间、地点和详情会直接影响同学们的参与决策。</span>
            </div>
          </div>
          <div class="tip-item">
            <div class="tip-index">03</div>
            <div>
              <strong>及时处理报名</strong>
              <span>活动开始后不再修改关键信息，开始前可编辑；开始后仅可补充说明。</span>
            </div>
          </div>
          <div class="tip-item">
            <div class="tip-index">04</div>
            <div>
              <strong>做好签到准备</strong>
              <span>活动开始前可以生成签到码，学生签到窗口默认从开始前 30 分钟到结束后 30 分钟。</span>
            </div>
          </div>
        </div>
        <div v-if="isEdit && currentStatus" class="status-card">
          <span>当前活动状态</span>
          <el-tag :type="activityStatusType(currentStatus)" effect="light" round>{{ activityStatusLabel(currentStatus) }}</el-tag>
          <small>{{ currentStatus === 'ONGOING' ? '活动进行中，仅可修改补充说明' : '活动开始前的关键信息可调整' }}</small>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createActivity, getActivity, getCategories, updateActivity, uploadCover } from '@/api/activity'
import {
  activityStatusLabel,
  activityStatusType
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const isEdit = Boolean(route.params.id)
const activityId = isEdit ? Number(route.params.id) : null

const loading = ref(false)
const saving = ref(false)
const coverUploading = ref(false)
const coverBroken = ref(false)
const categories = ref([])
const currentStatus = ref('')
const formRef = ref()
const form = reactive({
  title: '',
  categoryId: undefined,
  description: '',
  location: '',
  coverUrl: '',
  startTime: '',
  endTime: '',
  capacity: 60
})

const rules = {
  title: [
    { required: true, message: '请输入活动标题', trigger: 'blur' },
    { min: 2, max: 50, message: '活动标题长度需为2-50个字符', trigger: 'blur' }
  ],
  categoryId: [{ required: true, message: '请选择活动分类', trigger: 'change' }],
  location: [{ required: true, message: '请输入活动地点', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择活动开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择活动结束时间', trigger: 'change' }],
  capacity: [{ required: true, message: '请输入报名限额', trigger: 'change' }],
  description: [{ required: true, message: '请输入活动详情', trigger: 'blur' }]
}

const disableKeyFields = computed(() => isEdit && currentStatus.value === 'ONGOING')

function pad(value) {
  return String(value).padStart(2, '0')
}

function toDateTimeString(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}:00`
}

function defaultTimes() {
  const start = new Date()
  start.setDate(start.getDate() + 1)
  start.setHours(14, 0, 0, 0)
  const end = new Date(start.getTime() + 3 * 60 * 60 * 1000)
  return { start: toDateTimeString(start), end: toDateTimeString(end) }
}

function beforeCoverUpload(file) {
  const allowed = ['image/jpeg', 'image/png', 'image/gif']
  if (!allowed.includes(file.type)) {
    ElMessage.warning('仅支持 jpg、jpeg、png、gif 图片')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('封面图片不能超过 5MB')
    return false
  }
  return true
}

async function handleCoverUpload(options) {
  coverUploading.value = true
  try {
    const result = await uploadCover(options.file)
    form.coverUrl = result.url
    coverBroken.value = false
    ElMessage.success('封面已上传')
    options.onSuccess?.(result)
  } catch (error) {
    options.onError?.(error)
  } finally {
    coverUploading.value = false
  }
}

function goBack() {
  if (isEdit) {
    router.push(`/activities/${activityId}`)
  } else {
    router.push('/activities')
  }
}

async function loadActivity() {
  const data = await getActivity(activityId)
  currentStatus.value = data.status
  if (data.status === 'ENDED' || data.status === 'CANCELED') {
    ElMessage.warning('已结束或已取消的活动不能编辑')
    router.replace(`/activities/${activityId}`)
    return
  }
  form.title = data.title
  form.categoryId = data.categoryId
  form.description = data.description
  form.location = data.location
  form.coverUrl = data.coverUrl || ''
  form.startTime = data.startTime
  form.endTime = data.endTime
  form.capacity = data.capacity
  // 管理员可能停用已有活动引用的分类；编辑时必须保留原分类并显示其名称。
  if (data.categoryId && !categories.value.some((category) => category.id === data.categoryId)) {
    categories.value.push({
      id: data.categoryId,
      name: `${data.categoryName || '已停用分类'}（已停用）`,
      description: '',
      sortOrder: Number.MAX_SAFE_INTEGER,
      enabled: false
    })
  }
}

async function submitForm() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  if (!form.startTime || !form.endTime) {
    ElMessage.warning('请选择完整的活动时间')
    return
  }
  if (new Date(form.startTime).getTime() >= new Date(form.endTime).getTime()) {
    ElMessage.warning('活动开始时间必须早于结束时间')
    return
  }
  saving.value = true
  try {
    if (isEdit) {
      await updateActivity(activityId, { ...form })
      ElMessage.success('活动信息已更新')
      router.push(`/activities/${activityId}`)
    } else {
      const created = await createActivity({ ...form })
      ElMessage.success('活动发布成功')
      router.push(`/activities/${created.id}`)
    }
  } catch {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    categories.value = await getCategories()
    if (isEdit) {
      await loadActivity()
    } else {
      form.categoryId = categories.value[0]?.id
      const times = defaultTimes()
      form.startTime = times.start
      form.endTime = times.end
    }
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.detail-topbar {
  margin-bottom: 8px;
}

.editor-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 18px;
  align-items: start;
}

.editor-panel {
  padding: 26px 28px;
}

.editor-alert {
  margin-bottom: 20px;
  border-radius: 12px;
}

.editor-side {
  position: sticky;
  top: 88px;
}

.section-label {
  margin: 0 0 14px;
  padding-left: 10px;
  border-left: 3px solid var(--campus-primary);
  color: #26314d;
  font-size: 14px;
  font-weight: 700;
  line-height: 1.2;
}

.form-section {
  padding-bottom: 18px;
  margin-bottom: 20px;
  border-bottom: 1px dashed #e8ecf5;
}

.form-section:last-of-type {
  border-bottom: none;
  margin-bottom: 0;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.activity-form :deep(.el-form-item__label) {
  color: #4d5870;
  font-weight: 600;
  font-size: 13px;
}

.form-hint {
  margin-left: 12px;
  color: #99a2b6;
  font-size: 12px;
}

.cover-uploader {
  display: block;
}

.cover-preview {
  position: relative;
  width: 100%;
  max-width: 520px;
  aspect-ratio: 16 / 7.5;
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid #e4e8f3;
  cursor: pointer;
}

.cover-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-mask {
  position: absolute;
  inset: 0;
  background: rgba(22, 28, 55, 0.5);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  opacity: 0;
  transition: opacity 0.2s;
  font-size: 13px;
}

.cover-preview:hover .cover-mask {
  opacity: 1;
}

.cover-upload-placeholder {
  width: 100%;
  max-width: 520px;
  aspect-ratio: 16 / 7.5;
  border-radius: 14px;
  border: 1px dashed #cfd5e6;
  background: linear-gradient(135deg, #fbfbff, #f5f4ff);
  color: #7e87a0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 7px;
  cursor: pointer;
  transition: all 0.2s;
}

.cover-upload-placeholder:hover {
  border-color: #a8a1f4;
  background: #f8f7ff;
}

.cover-upload-placeholder .el-icon {
  font-size: 34px;
  color: #a9a1ef;
}

.cover-upload-placeholder strong {
  color: #5e6580;
  font-size: 14px;
}

.cover-upload-placeholder span {
  font-size: 11px;
  color: #a0a7b9;
}

.editor-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 22px;
  border-top: 1px solid #edf0f8;
}

.tips {
  display: flex;
  flex-direction: column;
  gap: 17px;
}

.tip-item {
  display: flex;
  gap: 11px;
}

.tip-index {
  width: 28px;
  height: 28px;
  flex: 0 0 28px;
  border-radius: 9px;
  background: #efedff;
  color: #5b53e6;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 800;
}

.tip-item div:last-child {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.tip-item strong {
  color: #35405a;
  font-size: 13px;
}

.tip-item span {
  color: #8c95aa;
  font-size: 12px;
  line-height: 1.65;
}

.status-card {
  margin-top: 22px;
  padding: 14px;
  border-radius: 13px;
  background: #f7f6ff;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 12px;
  color: #7b84a0;
}

.status-card small {
  color: #969eb2;
  line-height: 1.5;
}

@media (max-width: 1050px) {
  .editor-layout {
    grid-template-columns: 1fr;
  }

  .editor-side {
    position: static;
  }
}

@media (max-width: 640px) {
  .editor-panel {
    padding: 20px 16px;
  }

  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .form-hint {
    display: block;
    margin: 6px 0 0;
  }
}
</style>
