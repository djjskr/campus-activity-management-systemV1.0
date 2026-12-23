import { createRouter, createWebHashHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'activities',
        name: 'activities',
        component: () => import('@/views/ActivityList.vue'),
        meta: { title: '活动广场' }
      },
      {
        path: 'activities/new',
        name: 'activity-new',
        component: () => import('@/views/ActivityEditor.vue'),
        meta: { title: '发布活动', roles: ['ORGANIZER'] }
      },
      {
        path: 'activities/:id/edit',
        name: 'activity-edit',
        component: () => import('@/views/ActivityEditor.vue'),
        meta: { title: '编辑活动', roles: ['ORGANIZER'] }
      },
      {
        path: 'activities/:id',
        name: 'activity-detail',
        component: () => import('@/views/ActivityDetail.vue'),
        meta: { title: '活动详情' }
      },
      {
        path: 'activities/:id/registrations',
        name: 'registration-review',
        component: () => import('@/views/RegistrationReview.vue'),
        meta: { title: '报名审核', roles: ['ORGANIZER', 'ADMIN'] }
      },
      {
        path: 'activities/:id/checkins',
        name: 'checkin-manage',
        component: () => import('@/views/CheckinManage.vue'),
        meta: { title: '签到管理', roles: ['ORGANIZER', 'ADMIN'] }
      },
      {
        path: 'my-registrations',
        name: 'my-registrations',
        component: () => import('@/views/MyRegistrations.vue'),
        meta: { title: '我的报名', roles: ['STUDENT', 'ORGANIZER'] }
      },
      {
        path: 'my-activities',
        name: 'my-activities',
        component: () => import('@/views/MyActivities.vue'),
        meta: { title: '我的活动', roles: ['ORGANIZER'] }
      },
      {
        path: 'statistics',
        name: 'statistics',
        component: () => import('@/views/Statistics.vue'),
        meta: { title: '数据统计', roles: ['ORGANIZER', 'ADMIN'] }
      },
      {
        path: 'notifications',
        name: 'notifications',
        component: () => import('@/views/Notifications.vue'),
        meta: { title: '通知公告' }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心' }
      },
      {
        path: 'admin',
        name: 'admin',
        component: () => import('@/views/AdminConsole.vue'),
        meta: { title: '后台管理', roles: ['ADMIN'] }
      },
      {
        path: 'checkin',
        name: 'checkin',
        component: () => import('@/views/Checkin.vue'),
        meta: { title: '活动签到', roles: ['STUDENT', 'ORGANIZER'] }
      },
      {
        path: ':pathMatch(.*)*',
        name: 'not-found',
        component: () => import('@/views/NotFound.vue'),
        meta: { title: '页面不存在' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach(async (to) => {
  const userStore = useUserStore()
  if (to.meta.public) {
    if (userStore.token && (to.name === 'login' || to.name === 'register')) {
      return { path: '/home' }
    }
    return true
  }
  if (!userStore.token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (!userStore.user) {
    try {
      await userStore.fetchMe()
    } catch {
      userStore.clearSession()
      return { name: 'login', query: { redirect: to.fullPath } }
    }
  }
  const allowedRoles = to.meta.roles
  if (allowedRoles && !allowedRoles.includes(userStore.user?.role)) {
    ElMessage.warning('当前账号没有访问该页面的权限')
    return { path: '/home' }
  }
  return true
})

router.afterEach((to) => {
  document.title = `${to.meta.title || '校园活动'} · 校园活动报名与管理系统 V1.0`
})

export default router
