<template>
  <el-container class="app-shell">
    <el-aside v-if="!isMobile" width="236px" class="app-aside">
      <SideMenu />
    </el-aside>

    <el-container class="app-right">
      <el-header class="app-header">
        <div class="header-left">
          <el-button v-if="isMobile" class="mobile-menu-btn" circle @click="mobileMenuOpen = true">
            <el-icon><Menu /></el-icon>
          </el-button>
          <div class="header-title">
            <span class="header-kicker">CAMPUS ACTIVITY</span>
            <strong>校园活动报名与管理系统</strong>
          </div>
        </div>

        <div class="header-right">
          <el-button
            v-if="userStore.isOrganizer"
            class="publish-button"
            type="primary"
            round
            @click="router.push('/activities/new')"
          >
            <el-icon><Plus /></el-icon>
            发布活动
          </el-button>
          <el-tooltip content="消息通知" placement="bottom">
            <el-badge :value="userStore.unreadCount" :hidden="userStore.unreadCount <= 0" :max="99" class="bell-badge">
              <el-button class="bell-button" circle @click="router.push('/notifications')">
                <el-icon><Bell /></el-icon>
              </el-button>
            </el-badge>
          </el-tooltip>

          <el-dropdown trigger="click" @command="handleUserCommand">
            <div class="user-trigger">
              <el-avatar v-if="userStore.user?.avatarUrl" :size="38" :src="userStore.user.avatarUrl" />
              <el-avatar v-else :size="38" class="fallback-avatar">{{ avatarText(userStore.user?.realName) }}</el-avatar>
              <div class="user-meta">
                <strong>{{ userStore.user?.realName || userStore.user?.username }}</strong>
                <span>{{ roleLabel(userStore.user?.role) }}</span>
              </div>
              <el-icon class="user-caret"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon>个人中心
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="app-main">
        <router-view v-slot="{ Component }">
          <transition name="page-fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>

    <el-drawer v-model="mobileMenuOpen" direction="ltr" size="272px" :with-header="false" class="mobile-drawer">
      <SideMenu @select="mobileMenuOpen = false" />
    </el-drawer>
  </el-container>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import SideMenu from '@/components/SideMenu.vue'
import { useUserStore } from '@/store/user'
import { useRegistrationStore } from '@/store/registration'
import { avatarText, roleLabel } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const registrationStore = useRegistrationStore()

const isMobile = ref(window.innerWidth < 960)
const mobileMenuOpen = ref(false)
let unreadTimer = null

function handleResize() {
  isMobile.value = window.innerWidth < 960
  if (!isMobile.value) {
    mobileMenuOpen.value = false
  }
}

function onVisibilityChange() {
  if (!document.hidden) {
    userStore.refreshUnread()
  }
}

async function handleUserCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
        confirmButtonText: '退出',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch {
      return
    }
    await userStore.logout()
    registrationStore.$reset()
    router.replace({ name: 'login' })
  }
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  document.addEventListener('visibilitychange', onVisibilityChange)
  userStore.refreshUnread()
  unreadTimer = window.setInterval(() => userStore.refreshUnread(), 60000)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  document.removeEventListener('visibilitychange', onVisibilityChange)
  if (unreadTimer) {
    window.clearInterval(unreadTimer)
  }
})

watch(() => route.fullPath, () => {
  mobileMenuOpen.value = false
})
</script>

<style scoped>
.app-shell {
  height: 100vh;
  min-height: 100vh;
  background: transparent;
}

.app-aside {
  background: #1d2250;
  height: 100vh;
  position: sticky;
  top: 0;
  flex-shrink: 0;
  overflow-y: auto;
}

.app-right {
  min-width: 0;
  height: 100vh;
}

.app-header {
  height: 68px;
  padding: 0 28px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(226, 231, 244, 0.9);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  position: sticky;
  top: 0;
  z-index: 20;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.header-title {
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.header-kicker {
  font-size: 10px;
  letter-spacing: 0.18em;
  color: #9ea6bb;
  font-weight: 700;
}

.header-title strong {
  font-size: 16px;
  color: #1b2540;
  white-space: nowrap;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.bell-button,
.mobile-menu-btn {
  border: 1px solid #e5e8f2;
  background: #fff;
  color: #56627a;
}

.bell-button:hover,
.mobile-menu-btn:hover {
  color: var(--campus-primary);
  border-color: #d9d5ff;
  background: #f8f6ff;
}

.publish-button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 6px 4px 4px;
  border-radius: 999px;
  cursor: pointer;
  outline: none;
}

.user-trigger:hover {
  background: #f5f6fb;
}

.fallback-avatar {
  background: linear-gradient(135deg, #5b53e6, #22b8a6);
  color: #fff;
  font-weight: 700;
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  max-width: 110px;
}

.user-meta strong {
  font-size: 13px;
  color: #1e2942;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-meta span {
  font-size: 11px;
  color: #8a93a8;
}

.user-caret {
  color: #9aa2b4;
  font-size: 12px;
}

.app-main {
  padding: 0;
  overflow-y: auto;
  background: radial-gradient(circle at 8% 0%, rgba(79, 70, 229, 0.07), transparent 28%), var(--campus-bg);
}

.bell-badge :deep(.el-badge__content) {
  border: none;
  background: #f97316;
}

.mobile-drawer :deep(.el-drawer__body) {
  padding: 0;
  overflow: hidden;
}

.page-fade-enter-active,
.page-fade-leave-active {
  transition: opacity 0.15s ease, transform 0.15s ease;
}

.page-fade-enter-from,
.page-fade-leave-to {
  opacity: 0;
  transform: translateY(6px);
}

@media (max-width: 960px) {
  .app-right {
    width: 100%;
  }

  .app-header {
    padding: 0 16px;
  }

  .user-meta {
    display: none;
  }

  .publish-button {
    display: none;
  }
}

@media (max-width: 520px) {
  .header-title strong {
    font-size: 14px;
  }

  .header-kicker {
    display: none;
  }
}
</style>
