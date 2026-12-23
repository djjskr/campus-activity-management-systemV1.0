<template>
  <div class="page-container notifications-page">
    <div class="page-header">
      <div>
        <h1>通知公告</h1>
        <p>及时查看报名结果、活动变更和校园公告</p>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="notification-tabs" @tab-change="handleTabChange">
      <el-tab-pane name="personal">
        <template #label>
          我的通知
          <span v-if="userStore.unreadCount > 0" class="tab-count">{{ userStore.unreadCount }}</span>
        </template>

        <div class="toolbar-row">
          <div class="toolbar-left">
            <el-switch v-model="unreadOnly" active-text="只看未读" @change="handleNotificationSearch" />
            <span class="muted">个人通知会随业务状态自动产生，系统公告在“校园公告”中查看。</span>
          </div>
          <el-button type="primary" plain round :disabled="userStore.unreadCount === 0" @click="markAllRead">
            <el-icon><Check /></el-icon>全部标为已读
          </el-button>
        </div>

        <div class="panel notification-list" v-loading="notificationLoading">
          <template v-if="notifications.length">
            <article
              v-for="notification in notifications"
              :key="notification.id"
              class="notification-card"
              :class="{ unread: !notification.readFlag }"
            >
              <div class="notification-icon">
                <el-icon><BellFilled /></el-icon>
              </div>
              <div class="notification-body">
                <div class="notification-head">
                  <div class="notification-title-line">
                    <strong>{{ notification.title }}</strong>
                    <el-tag size="small" effect="plain" round>{{ notificationTypeLabel(notification.type) }}</el-tag>
                    <span v-if="!notification.readFlag" class="unread-dot"></span>
                  </div>
                  <span class="notification-time">{{ formatDateTime(notification.createdAt) }}</span>
                </div>
                <p>{{ notification.content }}</p>
              </div>
              <el-button v-if="!notification.readFlag" text type="primary" @click="markRead(notification)">标为已读</el-button>
            </article>
          </template>
          <div v-else class="empty-state">
            <el-icon><Bell /></el-icon>
            <div>暂时没有个人通知</div>
            <p class="muted">报名审核、活动变更和活动提醒会显示在这里</p>
          </div>
        </div>

        <div v-if="notificationTotal > 0" class="pagination-wrap">
          <el-pagination
            v-model:current-page="notificationPage"
            :page-size="notificationSize"
            :total="notificationTotal"
            background
            layout="total, prev, pager, next, jumper"
            @current-change="loadNotifications"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane name="announcements">
        <template #label>校园公告</template>
        <div class="toolbar-row">
          <div class="toolbar-left">
            <span class="muted">显示当前有效的校园公告，置顶公告优先展示。</span>
          </div>
          <el-button v-if="userStore.isAdmin" type="primary" plain round @click="activeTab = 'manage'">
            <el-icon><Setting /></el-icon>管理公告
          </el-button>
        </div>

        <div class="announcement-list" v-loading="announcementLoading">
          <article v-for="announcement in announcements" :key="announcement.id" class="announcement-card panel">
            <div class="announcement-head">
              <div>
                <el-tag v-if="announcement.pinned" type="warning" effect="light" round>置顶</el-tag>
                <el-tag effect="plain" round>{{ announcement.type }}</el-tag>
                <h3>{{ announcement.title }}</h3>
              </div>
              <span class="announcement-time">{{ formatDateTime(announcement.createdAt) }}</span>
            </div>
            <p class="announcement-content">{{ announcement.content }}</p>
            <div v-if="announcement.validFrom || announcement.validUntil" class="announcement-validity">
              有效期：{{ formatDateTime(announcement.validFrom) }} 至 {{ formatDateTime(announcement.validUntil) }}
            </div>
          </article>
          <div v-if="!announcementLoading && !announcements.length" class="empty-state panel">
            <el-icon><Bell /></el-icon>
            <div>暂时没有校园公告</div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane v-if="userStore.isAdmin" name="manage">
        <template #label>公告管理</template>
        <div class="toolbar-row">
          <div class="toolbar-left">
            <span class="muted">管理员可以发布、编辑、置顶、下架和设置公告有效期。</span>
          </div>
          <el-button type="primary" round @click="openCreate">
            <el-icon><Plus /></el-icon>发布公告
          </el-button>
        </div>

        <div class="panel management-panel" v-loading="adminAnnouncementLoading">
          <el-table v-if="adminAnnouncements.length" :data="adminAnnouncements" stripe style="width: 100%">
            <el-table-column label="公告标题" min-width="230">
              <template #default="{ row }">
                <div class="admin-title-cell">
                  <strong>{{ row.title }}</strong>
                  <span v-if="row.pinned" class="pinned-label"><el-icon><Top /></el-icon>置顶</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="类型" prop="type" width="100" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.status === 'PUBLISHED' ? 'success' : 'info'" effect="light" round>
                  {{ row.status === 'PUBLISHED' ? '已发布' : '已下架' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="有效期" min-width="235">
              <template #default="{ row }">
                <span class="validity-cell">{{ formatDateTime(row.validFrom) }} 至 {{ formatDateTime(row.validUntil) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="150">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="210" fixed="right">
              <template #default="{ row }">
                <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
                <el-button text :type="row.status === 'PUBLISHED' ? 'warning' : 'success'" @click="toggleAnnouncementStatus(row)">
                  {{ row.status === 'PUBLISHED' ? '下架' : '发布' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-else class="empty-state">
            <el-icon><Bell /></el-icon>
            <div>还没有公告</div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="announcementDialogVisible" :title="editingId ? '编辑公告' : '发布公告'" width="620px" destroy-on-close>
      <el-form ref="announcementFormRef" :model="announcementForm" :rules="announcementRules" label-position="top">
        <div class="notice-form-grid">
          <el-form-item label="公告标题" prop="title" class="span-two">
            <el-input v-model="announcementForm.title" maxlength="50" show-word-limit placeholder="请输入2-50个字的公告标题" />
          </el-form-item>
          <el-form-item label="公告类型" prop="type">
            <el-select v-model="announcementForm.type" placeholder="请选择公告类型" style="width: 100%">
              <el-option label="通知" value="通知" />
              <el-option label="公告" value="公告" />
              <el-option label="活动" value="活动" />
              <el-option label="指南" value="指南" />
            </el-select>
          </el-form-item>
          <el-form-item label="发布状态" prop="status">
            <el-select v-model="announcementForm.status" placeholder="请选择发布状态" style="width: 100%">
              <el-option label="已发布" value="PUBLISHED" />
              <el-option label="暂存/下架" value="HIDDEN" />
            </el-select>
          </el-form-item>
          <el-form-item label="有效期" class="span-two">
            <el-date-picker
              v-model="announcementForm.dateRange"
              type="datetimerange"
              range-separator="至"
              start-placeholder="生效时间"
              end-placeholder="失效时间"
              format="YYYY-MM-DD HH:mm"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="是否置顶">
            <el-switch v-model="announcementForm.pinned" active-text="置顶展示" />
          </el-form-item>
          <el-form-item label="公告内容" prop="content" class="span-two">
            <el-input v-model="announcementForm.content" type="textarea" :rows="6" maxlength="5000" show-word-limit placeholder="请输入公告内容" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="announcementDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="announcementSaving" @click="submitAnnouncement">保存公告</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createAnnouncement,
  getAdminAnnouncements,
  getAnnouncements,
  getNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  updateAnnouncement
} from '@/api/notification'
import { useUserStore } from '@/store/user'
import { formatDateTime, notificationTypeLabel } from '@/utils/format'

const userStore = useUserStore()
const activeTab = ref('personal')
const unreadOnly = ref(false)
const notifications = ref([])
const notificationTotal = ref(0)
const notificationPage = ref(1)
const notificationSize = ref(8)
const notificationLoading = ref(false)
const announcements = ref([])
const announcementLoading = ref(false)
const adminAnnouncements = ref([])
const adminAnnouncementLoading = ref(false)

const announcementDialogVisible = ref(false)
const announcementSaving = ref(false)
const announcementFormRef = ref()
const editingId = ref(null)
const announcementForm = reactive({
  title: '',
  type: '通知',
  content: '',
  pinned: false,
  status: 'PUBLISHED',
  dateRange: []
})

const announcementRules = {
  title: [
    { required: true, message: '请输入公告标题', trigger: 'blur' },
    { min: 2, max: 50, message: '公告标题长度需为2-50个字符', trigger: 'blur' }
  ],
  type: [{ required: true, message: '请选择公告类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择发布状态', trigger: 'change' }],
  content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }]
}

function handleTabChange(name) {
  if (name === 'personal') {
    loadNotifications()
  } else if (name === 'announcements') {
    loadAnnouncements()
  } else if (name === 'manage') {
    loadAdminAnnouncements()
  }
}

async function loadNotifications() {
  notificationLoading.value = true
  try {
    const data = await getNotifications({
      page: notificationPage.value,
      size: notificationSize.value,
      readFlag: unreadOnly.value ? false : undefined
    })
    notifications.value = data.records || []
    notificationTotal.value = data.total || 0
  } catch {
    notifications.value = []
    notificationTotal.value = 0
  } finally {
    notificationLoading.value = false
  }
}

async function loadAnnouncements() {
  announcementLoading.value = true
  try {
    announcements.value = await getAnnouncements()
  } catch {
    announcements.value = []
  } finally {
    announcementLoading.value = false
  }
}

async function loadAdminAnnouncements() {
  adminAnnouncementLoading.value = true
  try {
    adminAnnouncements.value = await getAdminAnnouncements()
  } catch {
    adminAnnouncements.value = []
  } finally {
    adminAnnouncementLoading.value = false
  }
}

function handleNotificationSearch() {
  notificationPage.value = 1
  loadNotifications()
}

async function markRead(notification) {
  if (notification.readFlag) {
    return
  }
  try {
    await markNotificationRead(notification.id)
    notification.readFlag = true
    await userStore.refreshUnread()
  } catch {
    // 拦截器已提示
  }
}

async function markAllRead() {
  try {
    await markAllNotificationsRead()
    await Promise.allSettled([loadNotifications(), userStore.refreshUnread()])
    ElMessage.success('已全部标为已读')
  } catch {
    // 拦截器已提示
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(announcementForm, {
    title: '',
    type: '通知',
    content: '',
    pinned: false,
    status: 'PUBLISHED',
    dateRange: []
  })
  announcementDialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(announcementForm, {
    title: row.title,
    type: row.type,
    content: row.content,
    pinned: Boolean(row.pinned),
    status: row.status,
    dateRange: row.validFrom || row.validUntil ? [row.validFrom, row.validUntil] : []
  })
  announcementDialogVisible.value = true
}

function buildPayload() {
  const range = Array.isArray(announcementForm.dateRange) ? announcementForm.dateRange : []
  return {
    title: announcementForm.title,
    type: announcementForm.type,
    content: announcementForm.content,
    pinned: announcementForm.pinned,
    status: announcementForm.status,
    validFrom: range[0] || null,
    validUntil: range[1] || null
  }
}

async function submitAnnouncement() {
  try {
    await announcementFormRef.value.validate()
  } catch {
    return
  }
  announcementSaving.value = true
  try {
    if (editingId.value) {
      await updateAnnouncement(editingId.value, buildPayload())
      ElMessage.success('公告已更新')
    } else {
      await createAnnouncement(buildPayload())
      ElMessage.success('公告已发布')
    }
    announcementDialogVisible.value = false
    await Promise.allSettled([loadAdminAnnouncements(), loadAnnouncements()])
  } catch {
    // 拦截器已提示
  } finally {
    announcementSaving.value = false
  }
}

async function toggleAnnouncementStatus(row) {
  const nextStatus = row.status === 'PUBLISHED' ? 'HIDDEN' : 'PUBLISHED'
  try {
    await ElMessageBox.confirm(
      `确定${nextStatus === 'HIDDEN' ? '下架' : '发布'}“${row.title}”吗？`,
      nextStatus === 'HIDDEN' ? '下架公告' : '发布公告',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await updateAnnouncement(row.id, {
      title: row.title,
      content: row.content,
      type: row.type,
      pinned: Boolean(row.pinned),
      status: nextStatus,
      validFrom: row.validFrom,
      validUntil: row.validUntil
    })
    ElMessage.success('公告状态已更新')
    await Promise.allSettled([loadAdminAnnouncements(), loadAnnouncements()])
  } catch {
    // 拦截器已提示
  }
}

onMounted(async () => {
  await Promise.allSettled([loadNotifications(), loadAnnouncements()])
  if (userStore.isAdmin) {
    await loadAdminAnnouncements()
  }
})
</script>

<style scoped>
.notification-tabs :deep(.el-tabs__header) {
  margin-bottom: 18px;
}

.tab-count {
  display: inline-flex;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  margin-left: 5px;
  border-radius: 999px;
  background: #f97316;
  color: #fff;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: 700;
}

.toolbar-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 12px;
}

.notification-list {
  padding: 6px 16px;
}

.notification-card {
  display: flex;
  align-items: flex-start;
  gap: 13px;
  padding: 17px 6px;
  border-bottom: 1px solid #edf0f7;
}

.notification-card:last-child {
  border-bottom: none;
}

.notification-card.unread {
  background: linear-gradient(90deg, #faf9ff, rgba(255, 255, 255, 0));
}

.notification-icon {
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #efedff;
  color: #5b53e6;
  font-size: 18px;
}

.notification-card:not(.unread) .notification-icon {
  background: #f2f4f9;
  color: #9aa3b5;
}

.notification-body {
  flex: 1;
  min-width: 0;
}

.notification-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.notification-title-line {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  min-width: 0;
}

.notification-title-line strong {
  color: #2b3652;
  font-size: 14px;
}

.unread-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #f97316;
}

.notification-time {
  color: #a0a8ba;
  font-size: 11px;
  white-space: nowrap;
}

.notification-body p {
  margin: 8px 0 0;
  color: #7d879c;
  font-size: 12px;
  line-height: 1.75;
  white-space: pre-wrap;
}

.notification-card > .el-button {
  flex-shrink: 0;
}

.announcement-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.announcement-card {
  padding: 22px 24px;
}

.announcement-head {
  display: flex;
  justify-content: space-between;
  gap: 15px;
  align-items: flex-start;
}

.announcement-head > div {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.announcement-head h3 {
  flex-basis: 100%;
  margin: 2px 0 0;
  color: #25314d;
  font-size: 18px;
}

.announcement-time {
  color: #a0a8ba;
  font-size: 11px;
  white-space: nowrap;
}

.announcement-content {
  margin: 13px 0 0;
  color: #66718a;
  font-size: 13px;
  line-height: 1.9;
  white-space: pre-wrap;
}

.announcement-validity {
  margin-top: 13px;
  padding-top: 10px;
  border-top: 1px dashed #e9edf6;
  color: #a0a8ba;
  font-size: 11px;
}

.management-panel {
  padding: 8px 10px 10px;
}

.admin-title-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.admin-title-cell strong {
  color: #2c3853;
}

.pinned-label {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 2px 6px;
  border-radius: 6px;
  color: #c2760e;
  background: #fff5e5;
  font-size: 10px;
  white-space: nowrap;
}

.validity-cell {
  color: #778197;
  font-size: 12px;
}

.notice-form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.span-two {
  grid-column: span 2;
}

@media (max-width: 680px) {
  .notification-head {
    flex-direction: column;
    gap: 4px;
  }

  .notification-card > .el-button {
    display: none;
  }

  .notice-form-grid {
    grid-template-columns: 1fr;
  }

  .span-two {
    grid-column: span 1;
  }
}
</style>
