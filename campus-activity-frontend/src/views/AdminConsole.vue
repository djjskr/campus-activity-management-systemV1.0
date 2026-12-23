<template>
  <div class="page-container admin-page">
    <div class="page-header">
      <div>
        <h1>后台管理</h1>
        <p>组织者审批、活动分类、用户和操作日志统一管理</p>
      </div>
      <div class="page-actions">
        <el-button round @click="router.push('/activities')">
          <el-icon><Calendar /></el-icon>
          前往活动监管
        </el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="admin-tabs" @tab-change="handleTabChange">
      <el-tab-pane label="组织者审批" name="applications">
        <div class="filters">
          <el-select v-model="applicationFilters.status" clearable placeholder="全部审批状态" @change="handleApplicationSearch">
            <el-option label="待审批" value="PENDING" />
            <el-option label="已通过" value="APPROVED" />
            <el-option label="已驳回" value="REJECTED" />
          </el-select>
          <el-button @click="handleApplicationReset">重置筛选</el-button>
          <span class="result-count">共 {{ applicationTotal }} 条申请</span>
        </div>

        <div class="panel table-panel" v-loading="applicationLoading">
          <el-table v-if="applications.length" :data="applications" stripe style="width: 100%">
            <el-table-column label="申请人" min-width="175">
              <template #default="{ row }">
                <div class="student-cell">
                  <strong>{{ row.realName || row.username }}</strong>
                  <span>{{ row.username }} · {{ row.studentId }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="所属学院/社团" min-width="155" prop="collegeClub" />
            <el-table-column label="联系方式" width="135" prop="contact" />
            <el-table-column label="申请理由" min-width="240">
              <template #default="{ row }"><span class="reason-text">{{ row.reason }}</span></template>
            </el-table-column>
            <el-table-column label="状态" width="105" align="center">
              <template #default="{ row }">
                <el-tag :type="applicationStatusType(row.status)" effect="light" round>{{ applicationStatusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="申请时间" width="150">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="170" fixed="right">
              <template #default="{ row }">
                <template v-if="row.status === 'PENDING'">
                  <el-button text type="success" @click="openApplicationReview(row, 'APPROVED')">通过</el-button>
                  <el-button text type="danger" @click="openApplicationReview(row, 'REJECTED')">驳回</el-button>
                </template>
                <span v-else class="muted">已处理</span>
              </template>
            </el-table-column>
          </el-table>
          <div v-else class="empty-state">
            <el-icon><UserFilled /></el-icon>
            <div>暂无组织者申请</div>
          </div>
        </div>

        <div v-if="applicationTotal > 0" class="pagination-wrap">
          <el-pagination
            v-model:current-page="applicationPage"
            :page-size="applicationSize"
            :total="applicationTotal"
            background
            layout="total, prev, pager, next"
            @current-change="loadApplications"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane label="活动分类" name="categories">
        <div class="toolbar-row">
          <span class="muted">维护活动分类，活动发布和筛选会读取已启用的分类。</span>
          <el-button type="primary" round @click="openCategoryCreate">
            <el-icon><Plus /></el-icon>新增分类
          </el-button>
        </div>
        <div class="panel table-panel" v-loading="categoryLoading">
          <el-table v-if="categories.length" :data="categories" stripe style="width: 100%">
            <el-table-column label="分类名称" width="170">
              <template #default="{ row }"><strong>{{ row.name }}</strong></template>
            </el-table-column>
            <el-table-column label="说明" min-width="260" prop="description" />
            <el-table-column label="排序" width="90" align="center" prop="sortOrder" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.enabled ? 'success' : 'info'" effect="light" round>{{ row.enabled ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="150">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button text type="primary" @click="openCategoryEdit(row)">编辑</el-button>
                <el-button text type="danger" @click="handleCategoryDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-else class="empty-state">
            <el-icon><Collection /></el-icon>
            <div>暂无活动分类</div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="用户管理" name="users">
        <div class="filters">
          <el-input
            v-model="userFilters.keyword"
            clearable
            placeholder="搜索用户名、姓名或学号"
            @keyup.enter="handleUserSearch"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="userFilters.role" clearable placeholder="全部角色" @change="handleUserSearch">
            <el-option label="学生" value="STUDENT" />
            <el-option label="活动组织者" value="ORGANIZER" />
            <el-option label="管理员" value="ADMIN" />
          </el-select>
          <el-select v-model="userFilters.status" clearable placeholder="全部账号状态" @change="handleUserSearch">
            <el-option label="正常" value="NORMAL" />
            <el-option label="禁用" value="DISABLED" />
          </el-select>
          <el-button type="primary" @click="handleUserSearch">搜索</el-button>
          <el-button @click="handleUserReset">重置</el-button>
          <span class="result-count">共 {{ userTotal }} 个用户</span>
        </div>

        <div class="panel table-panel" v-loading="userLoading">
          <el-table v-if="users.length" :data="users" stripe style="width: 100%">
            <el-table-column label="用户" min-width="180">
              <template #default="{ row }">
                <div class="student-cell">
                  <strong>{{ row.realName || row.username }}</strong>
                  <span>{{ row.username }} · {{ row.studentId }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="角色" width="115" align="center">
              <template #default="{ row }">
                <el-tag :type="roleType(row.role)" effect="light" round>{{ roleLabel(row.role) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="学院/社团" min-width="180" prop="collegeClub" />
            <el-table-column label="联系方式" width="140" prop="contact" />
            <el-table-column label="账号状态" width="105" align="center">
              <template #default="{ row }">
                <el-tag :type="row.accountStatus === 'NORMAL' ? 'success' : 'danger'" effect="light" round>
                  {{ row.accountStatus === 'NORMAL' ? '正常' : '禁用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="注册时间" width="150">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="115" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="canToggleUser(row)"
                  text
                  :type="row.accountStatus === 'NORMAL' ? 'danger' : 'success'"
                  @click="handleToggleUser(row)"
                >
                  {{ row.accountStatus === 'NORMAL' ? '禁用' : '启用' }}
                </el-button>
                <span v-else class="muted">受保护</span>
              </template>
            </el-table-column>
          </el-table>
          <div v-else class="empty-state">
            <el-icon><User /></el-icon>
            <div>没有符合条件的用户</div>
          </div>
        </div>

        <div v-if="userTotal > 0" class="pagination-wrap">
          <el-pagination
            v-model:current-page="userPage"
            :page-size="userSize"
            :total="userTotal"
            background
            layout="total, prev, pager, next, jumper"
            @current-change="loadUsers"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane label="操作日志" name="logs">
        <div class="filters">
          <el-select v-model="logFilters.module" clearable placeholder="全部模块" @change="handleLogSearch">
            <el-option v-for="module in logModules" :key="module" :label="module" :value="module" />
          </el-select>
          <el-input v-model="logFilters.keyword" clearable placeholder="搜索操作人、动作或请求路径" @keyup.enter="handleLogSearch">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-date-picker
            v-model="logFilters.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
          />
          <el-button type="primary" @click="handleLogSearch">搜索</el-button>
          <el-button @click="handleLogReset">重置</el-button>
        </div>

        <div class="panel table-panel" v-loading="logLoading">
          <el-table v-if="logs.length" :data="logs" stripe style="width: 100%">
            <el-table-column label="时间" width="155">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作人" width="115">
              <template #default="{ row }">
                <div class="operator-cell">
                  <strong>{{ row.operatorName || '匿名' }}</strong>
                  <span>{{ row.role ? roleLabel(row.role) : '-' }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="模块" width="95" prop="module" />
            <el-table-column label="操作" width="140" prop="action" />
            <el-table-column label="请求" min-width="220">
              <template #default="{ row }">
                <span class="request-cell">{{ row.requestMethod }} {{ row.requestUri }}</span>
              </template>
            </el-table-column>
            <el-table-column label="结果" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="row.result === 'SUCCESS' ? 'success' : 'danger'" effect="light" round>
                  {{ row.result === 'SUCCESS' ? '成功' : '失败' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="耗时" width="85" align="right">
              <template #default="{ row }">{{ row.durationMs ? `${row.durationMs} ms` : '-' }}</template>
            </el-table-column>
          </el-table>
          <div v-else class="empty-state">
            <el-icon><Document /></el-icon>
            <div>没有符合条件的操作日志</div>
          </div>
        </div>

        <div v-if="logTotal > 0" class="pagination-wrap">
          <el-pagination
            v-model:current-page="logPage"
            :page-size="logSize"
            :total="logTotal"
            background
            layout="total, prev, pager, next, jumper"
            @current-change="loadLogs"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="applicationReviewVisible" :title="applicationReviewStatus === 'APPROVED' ? '通过组织者申请' : '驳回组织者申请'" width="500px" destroy-on-close>
      <div class="review-box">
        <div>
          <span>申请人</span>
          <strong>{{ applicationReviewTarget?.realName }}（{{ applicationReviewTarget?.username }}）</strong>
        </div>
        <div>
          <span>申请理由</span>
          <p>{{ applicationReviewTarget?.reason }}</p>
        </div>
      </div>
      <el-form>
        <el-form-item v-if="applicationReviewStatus === 'REJECTED'" label="驳回原因" required>
          <el-input v-model="applicationRejectReason" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="请填写驳回原因，申请人会在通知中看到" />
        </el-form-item>
        <el-alert v-else type="success" :closable="false" show-icon title="通过后申请人将增加活动组织者权限，并保留学生全部权限。" />
      </el-form>
      <template #footer>
        <el-button @click="applicationReviewVisible = false">取消</el-button>
        <el-button
          :type="applicationReviewStatus === 'APPROVED' ? 'success' : 'danger'"
          :loading="applicationReviewLoading"
          @click="submitApplicationReview"
        >
          {{ applicationReviewStatus === 'APPROVED' ? '确认通过' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="categoryVisible" :title="categoryEditingId ? '编辑活动分类' : '新增活动分类'" width="480px" destroy-on-close>
      <el-form ref="categoryFormRef" :model="categoryForm" :rules="categoryRules" label-position="top">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="categoryForm.name" maxlength="50" show-word-limit placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="分类说明">
          <el-input v-model="categoryForm.description" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="简要说明该分类包含的活动类型" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="排序值" prop="sortOrder">
            <el-input-number v-model="categoryForm.sortOrder" :min="0" :max="9999" />
          </el-form-item>
          <el-form-item label="启用状态">
            <el-switch v-model="categoryForm.enabled" active-text="启用" inactive-text="停用" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="categoryVisible = false">取消</el-button>
        <el-button type="primary" :loading="categorySaving" @click="submitCategory">保存分类</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createCategory,
  deleteCategory,
  getAdminCategories,
  getLogs,
  getOrganizerApplications,
  getUsers,
  reviewOrganizerApplication,
  updateCategory,
  updateUserStatus
} from '@/api/admin'
import { useUserStore } from '@/store/user'
import {
  applicationStatusLabel,
  applicationStatusType,
  formatDateTime,
  roleLabel,
  roleType
} from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()
const activeTab = ref('applications')

const applicationLoading = ref(false)
const applications = ref([])
const applicationTotal = ref(0)
const applicationPage = ref(1)
const applicationSize = ref(10)
const applicationFilters = reactive({ status: '' })
const applicationReviewVisible = ref(false)
const applicationReviewLoading = ref(false)
const applicationReviewTarget = ref(null)
const applicationReviewStatus = ref('APPROVED')
const applicationRejectReason = ref('')

const categoryLoading = ref(false)
const categories = ref([])
const categoryVisible = ref(false)
const categorySaving = ref(false)
const categoryEditingId = ref(null)
const categoryFormRef = ref()
const categoryForm = reactive({ name: '', description: '', sortOrder: 0, enabled: true })
const categoryRules = {
  name: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { min: 2, max: 50, message: '分类名称长度需为2-50个字符', trigger: 'blur' }
  ]
}

const userLoading = ref(false)
const users = ref([])
const userTotal = ref(0)
const userPage = ref(1)
const userSize = ref(10)
const userFilters = reactive({ keyword: '', role: '', status: '' })

const logLoading = ref(false)
const logs = ref([])
const logTotal = ref(0)
const logPage = ref(1)
const logSize = ref(20)
const logFilters = reactive({ module: '', keyword: '', dateRange: [] })
const logModules = ['认证', '组织者申请', '活动', '报名', '签到', '通知', '公告', '统计', '后台管理', '个人中心']

async function loadApplications() {
  applicationLoading.value = true
  try {
    const data = await getOrganizerApplications({
      status: applicationFilters.status || undefined,
      page: applicationPage.value,
      size: applicationSize.value
    })
    applications.value = data.records || []
    applicationTotal.value = data.total || 0
  } catch {
    applications.value = []
    applicationTotal.value = 0
  } finally {
    applicationLoading.value = false
  }
}

function handleApplicationSearch() {
  applicationPage.value = 1
  loadApplications()
}

function handleApplicationReset() {
  applicationFilters.status = ''
  applicationPage.value = 1
  loadApplications()
}

function openApplicationReview(row, status) {
  applicationReviewTarget.value = row
  applicationReviewStatus.value = status
  applicationRejectReason.value = ''
  applicationReviewVisible.value = true
}

async function submitApplicationReview() {
  if (applicationReviewStatus.value === 'REJECTED' && !applicationRejectReason.value.trim()) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  applicationReviewLoading.value = true
  try {
    await reviewOrganizerApplication(applicationReviewTarget.value.id, {
      status: applicationReviewStatus.value,
      rejectReason: applicationReviewStatus.value === 'REJECTED' ? applicationRejectReason.value.trim() : undefined
    })
    ElMessage.success(applicationReviewStatus.value === 'APPROVED' ? '已通过组织者申请' : '已驳回组织者申请')
    applicationReviewVisible.value = false
    await loadApplications()
  } catch {
    // 拦截器已提示
  } finally {
    applicationReviewLoading.value = false
  }
}

async function loadCategories() {
  categoryLoading.value = true
  try {
    categories.value = await getAdminCategories()
  } catch {
    categories.value = []
  } finally {
    categoryLoading.value = false
  }
}

function openCategoryCreate() {
  categoryEditingId.value = null
  Object.assign(categoryForm, { name: '', description: '', sortOrder: 0, enabled: true })
  categoryVisible.value = true
}

function openCategoryEdit(row) {
  categoryEditingId.value = row.id
  Object.assign(categoryForm, {
    name: row.name,
    description: row.description || '',
    sortOrder: row.sortOrder ?? 0,
    enabled: Boolean(row.enabled)
  })
  categoryVisible.value = true
}

async function submitCategory() {
  try {
    await categoryFormRef.value.validate()
  } catch {
    return
  }
  categorySaving.value = true
  try {
    if (categoryEditingId.value) {
      await updateCategory(categoryEditingId.value, { ...categoryForm })
      ElMessage.success('分类已更新')
    } else {
      await createCategory({ ...categoryForm })
      ElMessage.success('分类已新增')
    }
    categoryVisible.value = false
    await loadCategories()
  } catch {
    // 拦截器已提示
  } finally {
    categorySaving.value = false
  }
}

async function handleCategoryDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除分类“${row.name}”吗？已有活动引用的分类不能直接删除。`, '删除分类', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await deleteCategory(row.id)
    ElMessage.success('分类已删除')
    await loadCategories()
  } catch {
    // 拦截器已提示
  }
}

async function loadUsers() {
  userLoading.value = true
  try {
    const data = await getUsers({
      keyword: userFilters.keyword || undefined,
      role: userFilters.role || undefined,
      status: userFilters.status || undefined,
      page: userPage.value,
      size: userSize.value
    })
    users.value = data.records || []
    userTotal.value = data.total || 0
  } catch {
    users.value = []
    userTotal.value = 0
  } finally {
    userLoading.value = false
  }
}

function handleUserSearch() {
  userPage.value = 1
  loadUsers()
}

function handleUserReset() {
  userFilters.keyword = ''
  userFilters.role = ''
  userFilters.status = ''
  userPage.value = 1
  loadUsers()
}

function canToggleUser(row) {
  return row.role !== 'ADMIN' && row.id !== userStore.user?.id
}

async function handleToggleUser(row) {
  const nextStatus = row.accountStatus === 'NORMAL' ? 'DISABLED' : 'NORMAL'
  try {
    await ElMessageBox.confirm(
      `确定${nextStatus === 'DISABLED' ? '禁用' : '启用'}用户“${row.username}”吗？`,
      nextStatus === 'DISABLED' ? '禁用账号' : '启用账号',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await updateUserStatus(row.id, nextStatus)
    ElMessage.success('账号状态已更新')
    await loadUsers()
  } catch {
    // 拦截器已提示
  }
}

async function loadLogs() {
  logLoading.value = true
  try {
    const range = Array.isArray(logFilters.dateRange) ? logFilters.dateRange : []
    const data = await getLogs({
      module: logFilters.module || undefined,
      keyword: logFilters.keyword || undefined,
      startDate: range[0] || undefined,
      endDate: range[1] || undefined,
      page: logPage.value,
      size: logSize.value
    })
    logs.value = data.records || []
    logTotal.value = data.total || 0
  } catch {
    logs.value = []
    logTotal.value = 0
  } finally {
    logLoading.value = false
  }
}

function handleLogSearch() {
  logPage.value = 1
  loadLogs()
}

function handleLogReset() {
  logFilters.module = ''
  logFilters.keyword = ''
  logFilters.dateRange = []
  logPage.value = 1
  loadLogs()
}

function handleTabChange(name) {
  if (name === 'applications') {
    loadApplications()
  } else if (name === 'categories') {
    loadCategories()
  } else if (name === 'users') {
    loadUsers()
  } else if (name === 'logs') {
    loadLogs()
  }
}

onMounted(() => {
  loadApplications()
})
</script>

<style scoped>
.admin-tabs :deep(.el-tabs__header) {
  margin-bottom: 18px;
}

.toolbar-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
  font-size: 12px;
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

.student-cell span,
.operator-cell span {
  color: #8e98ad;
  font-size: 11px;
}

.reason-text {
  color: #768198;
  font-size: 12px;
  line-height: 1.55;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.operator-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.operator-cell strong {
  color: #3d4a68;
}

.request-cell {
  color: #6f7b95;
  font-size: 12px;
  word-break: break-all;
}

.review-box {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 14px;
  margin-bottom: 16px;
  border-radius: 12px;
  background: #f8f9fe;
}

.review-box div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.review-box span {
  color: #959db0;
  font-size: 11px;
}

.review-box strong {
  color: #34405b;
  font-size: 13px;
}

.review-box p {
  margin: 4px 0 0;
  color: #657089;
  font-size: 12px;
  line-height: 1.65;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.empty-state p {
  margin: 6px 0 0;
  font-size: 12px;
}

.filters .el-date-editor {
  width: 280px;
}

@media (max-width: 720px) {
  .result-count {
    margin-left: 0;
    flex-basis: 100%;
  }

  .toolbar-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
