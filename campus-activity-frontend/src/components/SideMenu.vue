<template>
  <div class="side-menu">
    <div class="brand">
      <div class="brand-icon">
        <img :src="logoUrl" alt="校园活动报名与管理系统" />
      </div>
      <div class="brand-copy">
        <strong>校园活动</strong>
        <span>报名与管理系统 V1.0</span>
      </div>
    </div>

    <el-menu
      :default-active="activeMenu"
      class="side-menus"
      router
      @select="emit('select')"
    >
      <el-menu-item index="/home">
        <el-icon><HomeFilled /></el-icon>
        <span>首页</span>
      </el-menu-item>
      <el-menu-item index="/activities">
        <el-icon><Calendar /></el-icon>
        <span>活动广场</span>
      </el-menu-item>
      <el-menu-item v-if="canRegister" index="/my-registrations">
        <el-icon><Tickets /></el-icon>
        <span>我的报名</span>
      </el-menu-item>
      <el-menu-item v-if="userStore.isOrganizer" index="/my-activities">
        <el-icon><Management /></el-icon>
        <span>我的活动</span>
      </el-menu-item>
      <el-menu-item v-if="canViewStatistics" index="/statistics">
        <el-icon><DataAnalysis /></el-icon>
        <span>数据统计</span>
      </el-menu-item>
      <el-menu-item index="/notifications">
        <el-icon><Bell /></el-icon>
        <span>通知公告</span>
        <span v-if="userStore.unreadCount > 0" class="menu-badge">{{ userStore.unreadCount }}</span>
      </el-menu-item>
      <el-menu-item v-if="userStore.isAdmin" index="/admin">
        <el-icon><Setting /></el-icon>
        <span>后台管理</span>
      </el-menu-item>
      <el-menu-item index="/profile">
        <el-icon><User /></el-icon>
        <span>个人中心</span>
      </el-menu-item>
    </el-menu>

    <div class="side-footer">
      <div class="side-footer-dot"></div>
      <div>
        <strong>校园活动服务平台</strong>
        <span>让每一场活动被看见</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import logoUrl from '@/assets/logo.svg'
import { useUserStore } from '@/store/user'

const emit = defineEmits(['select'])
const route = useRoute()
const userStore = useUserStore()

const canRegister = computed(() => ['STUDENT', 'ORGANIZER'].includes(userStore.user?.role))
const canViewStatistics = computed(() => ['ADMIN', 'ORGANIZER'].includes(userStore.user?.role))

const activeMenu = computed(() => {
  const path = route.path
  if (path.startsWith('/activities')) {
    if (path === '/activities/new' || path.includes('/edit') || path.includes('/registrations') || path.includes('/checkins')) {
      return userStore.isOrganizer ? '/my-activities' : '/activities'
    }
    return '/activities'
  }
  if (path.startsWith('/checkin')) {
    return '/activities'
  }
  return path
})
</script>

<style scoped>
.side-menu {
  min-height: 100%;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #20255a 0%, #1c214c 55%, #151a38 100%);
  color: white;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 24px 20px 20px;
}

.brand-icon {
  width: 42px;
  height: 42px;
  border-radius: 13px;
  background: #fff;
  box-shadow: 0 8px 22px rgba(0, 0, 0, 0.18);
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 42px;
  overflow: hidden;
}

.brand-icon img {
  width: 38px;
  height: 38px;
}

.brand-copy {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.brand-copy strong {
  font-size: 17px;
  letter-spacing: 0.02em;
}

.brand-copy span {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
}

.side-menus {
  flex: 1;
  border-right: none;
  background: transparent;
  padding: 4px 12px;
}

.side-menus :deep(.el-menu-item) {
  height: 48px;
  line-height: 48px;
  margin: 4px 0;
  border-radius: 12px;
  color: rgba(255, 255, 255, 0.7);
  font-size: 14px;
}

.side-menus :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.side-menus :deep(.el-menu-item.is-active) {
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.18), rgba(255, 255, 255, 0.08));
  color: #fff;
  font-weight: 700;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.08);
}

.side-menus :deep(.el-menu-item .el-icon) {
  font-size: 18px;
  margin-right: 10px;
}

.menu-badge {
  margin-left: auto;
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  background: #f97316;
  color: #fff;
  font-size: 11px;
  line-height: 1;
  font-weight: 700;
}

.side-footer {
  margin: 16px;
  padding: 14px 14px;
  display: flex;
  align-items: center;
  gap: 10px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 14px;
}

.side-footer-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #46d5c5;
  box-shadow: 0 0 0 4px rgba(70, 213, 197, 0.15);
}

.side-footer div:last-child {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.side-footer strong {
  font-size: 12px;
  font-weight: 600;
}

.side-footer span {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
}
</style>
