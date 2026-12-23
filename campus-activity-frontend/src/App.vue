<template>
  <router-view />
</template>

<script setup>
import { onBeforeUnmount, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

function handleAuthExpired() {
  const current = router.currentRoute.value
  userStore.clearSession()
  if (current.name !== 'login') {
    router.replace({ name: 'login', query: { redirect: current.fullPath } })
  }
}

onMounted(() => {
  window.addEventListener('campus:auth-expired', handleAuthExpired)
  if (userStore.token) {
    // 刷新页面时重新从数据库读取角色和账号信息，管理员审批后的角色变更能及时生效。
    userStore.fetchMe().catch(() => {})
  }
})
onBeforeUnmount(() => window.removeEventListener('campus:auth-expired', handleAuthExpired))
</script>
