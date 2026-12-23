<template>
  <div class="auth-page">
    <div class="auth-orb orb-one"></div>
    <div class="auth-orb orb-two"></div>
    <div class="auth-grid"></div>

    <div class="auth-shell">
      <section class="auth-brand">
        <div class="brand-row">
          <div class="brand-logo">
            <img :src="logoUrl" alt="校园活动报名与管理系统" />
          </div>
          <div>
            <strong>校园活动报名与管理系统</strong>
            <span>Campus Activity System V1.0</span>
          </div>
        </div>

        <div class="brand-copy">
          <span class="eyebrow">让每一场校园活动被看见</span>
          <h1>发现活动<br />连接热爱<br /><em>一起出发</em></h1>
          <p>从活动发布、在线报名到扫码签到，一个平台完成校园活动的完整闭环。</p>
        </div>

        <div class="brand-features">
          <div class="feature-item">
            <div class="feature-icon"><el-icon><Calendar /></el-icon></div>
            <div>
              <strong>活动全周期</strong>
              <span>发布、审核、签到、统计</span>
            </div>
          </div>
          <div class="feature-item">
            <div class="feature-icon"><el-icon><Tickets /></el-icon></div>
            <div>
              <strong>报名更简单</strong>
              <span>在线报名与名额实时反馈</span>
            </div>
          </div>
          <div class="feature-item">
            <div class="feature-icon"><el-icon><DataAnalysis /></el-icon></div>
            <div>
              <strong>数据看得见</strong>
              <span>可视化了解活动参与情况</span>
            </div>
          </div>
        </div>
      </section>

      <section class="auth-panel">
        <div class="auth-card">
          <div class="mobile-brand">
            <div class="brand-logo">
              <img :src="logoUrl" alt="校园活动报名与管理系统" />
            </div>
            <div>
              <strong>校园活动报名与管理系统</strong>
              <span>V1.0</span>
            </div>
          </div>

          <div class="auth-switch">
            <button type="button" :class="{ active: mode === 'login' }" @click="goMode('login')">登录</button>
            <button type="button" :class="{ active: mode === 'register' }" @click="goMode('register')">注册</button>
          </div>

          <transition name="auth-content" mode="out-in">
            <div v-if="mode === 'login'" key="login" class="auth-content">
              <div class="auth-heading">
                <h2>欢迎回来</h2>
                <p>登录你的账号，继续发现校园精彩</p>
              </div>

              <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" label-position="top" class="auth-form">
                <el-form-item label="用户名" prop="username">
                  <el-input v-model="loginForm.username" size="large" placeholder="请输入用户名" autocomplete="username" @keyup.enter="submitLogin">
                    <template #prefix><el-icon><User /></el-icon></template>
                  </el-input>
                </el-form-item>
                <el-form-item label="密码" prop="password">
                  <el-input v-model="loginForm.password" size="large" type="password" show-password placeholder="请输入密码" autocomplete="current-password" @keyup.enter="submitLogin">
                    <template #prefix><el-icon><Lock /></el-icon></template>
                  </el-input>
                </el-form-item>
                <el-button class="auth-submit" type="primary" size="large" :loading="loginLoading" @click="submitLogin">
                  登录系统
                </el-button>
              </el-form>

              <div class="demo-box">
                <div class="demo-head">
                  <span>演示账号</span>
                  <small>密码均为 Campus123</small>
                </div>
                <div class="demo-accounts">
                  <button type="button" @click="fillDemo('admin')">
                    <span class="demo-dot admin-dot"></span>管理员
                  </button>
                  <button type="button" @click="fillDemo('organizer1')">
                    <span class="demo-dot organizer-dot"></span>组织者
                  </button>
                  <button type="button" @click="fillDemo('student1')">
                    <span class="demo-dot student-dot"></span>学生
                  </button>
                </div>
              </div>

              <p class="auth-bottom">还没有账号？<button type="button" @click="goMode('register')">立即注册</button></p>
            </div>

            <div v-else key="register" class="auth-content">
              <div class="auth-heading">
                <h2>创建账号</h2>
                <p>注册学生账号，开启你的校园活动之旅</p>
              </div>

              <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" label-position="top" class="auth-form register-form">
                <div class="form-grid">
                  <el-form-item label="用户名" prop="username">
                    <el-input v-model="registerForm.username" size="large" placeholder="4-20位字母、数字或下划线" />
                  </el-form-item>
                  <el-form-item label="真实姓名" prop="realName">
                    <el-input v-model="registerForm.realName" size="large" placeholder="请输入真实姓名" />
                  </el-form-item>
                  <el-form-item label="学号" prop="studentId">
                    <el-input v-model="registerForm.studentId" size="large" placeholder="请输入学号" />
                  </el-form-item>
                  <el-form-item label="学院/社团" prop="collegeClub">
                    <el-input v-model="registerForm.collegeClub" size="large" placeholder="例如：计算机学院" />
                  </el-form-item>
                  <el-form-item label="密码" prop="password">
                    <el-input v-model="registerForm.password" size="large" type="password" show-password placeholder="6-20位，含字母和数字" />
                  </el-form-item>
                  <el-form-item label="确认密码" prop="confirmPassword">
                    <el-input v-model="registerForm.confirmPassword" size="large" type="password" show-password placeholder="再次输入密码" />
                  </el-form-item>
                  <el-form-item label="联系方式" prop="contact" class="span-two">
                    <el-input v-model="registerForm.contact" size="large" placeholder="手机号或常用联系方式" />
                  </el-form-item>
                </div>
                <el-button class="auth-submit" type="primary" size="large" :loading="registerLoading" @click="submitRegister">
                  注册账号
                </el-button>
              </el-form>

              <p class="auth-bottom">已有账号？<button type="button" @click="goMode('login')">返回登录</button></p>
            </div>
          </transition>
        </div>

        <div class="auth-footer">校园活动报名与管理系统 V1.0 · 让校园活动更有温度</div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { nextTick, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import logoUrl from '@/assets/logo.svg'
import { register as registerApi } from '@/api/auth'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const mode = ref(route.name === 'register' ? 'register' : 'login')
const loginFormRef = ref()
const registerFormRef = ref()
const loginLoading = ref(false)
const registerLoading = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  studentId: '',
  collegeClub: '',
  contact: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]{4,20}$/, message: '用户名需为4-20位字母、数字或下划线', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  studentId: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  contact: [{ required: true, message: '请输入联系方式', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { pattern: /^(?=.*[A-Za-z])(?=.*\d).{6,20}$/, message: '密码长度6-20位，必须同时包含字母和数字', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

function goMode(nextMode) {
  if (nextMode === mode.value) {
    return
  }
  router.replace({ name: nextMode === 'login' ? 'login' : 'register' })
}

watch(
  () => route.name,
  (name) => {
    mode.value = name === 'register' ? 'register' : 'login'
    nextTick(() => {
      loginFormRef.value?.clearValidate()
      registerFormRef.value?.clearValidate()
    })
  }
)

function fillDemo(username) {
  loginForm.username = username
  loginForm.password = 'Campus123'
  if (mode.value !== 'login') {
    goMode('login')
  }
}

function loginRedirect() {
  const redirect = route.query.redirect
  if (typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('/login')) {
    return redirect
  }
  return '/home'
}

async function submitLogin() {
  try {
    await loginFormRef.value.validate()
  } catch {
    return
  }
  loginLoading.value = true
  try {
    await userStore.login({ ...loginForm })
    ElMessage.success(`欢迎回来，${userStore.user?.realName || userStore.user?.username}`)
    await router.replace(loginRedirect())
  } catch {
    // 错误提示由 Axios 拦截器统一处理。
  } finally {
    loginLoading.value = false
  }
}

async function submitRegister() {
  try {
    await registerFormRef.value.validate()
  } catch {
    return
  }
  registerLoading.value = true
  try {
    await registerApi({ ...registerForm })
    ElMessage.success('注册成功，请登录')
    loginForm.username = registerForm.username
    loginForm.password = ''
    await router.replace({ name: 'login' })
    await nextTick()
    Object.assign(registerForm, {
      username: '',
      password: '',
      confirmPassword: '',
      realName: '',
      studentId: '',
      collegeClub: '',
      contact: ''
    })
  } catch {
    // 错误提示由 Axios 拦截器统一处理。
  } finally {
    registerLoading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  position: relative;
  overflow: hidden;
  background: #f2f4ff;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px;
}

.auth-grid {
  position: absolute;
  inset: 0;
  opacity: 0.35;
  background-image: linear-gradient(rgba(79, 70, 229, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(79, 70, 229, 0.06) 1px, transparent 1px);
  background-size: 36px 36px;
  mask-image: linear-gradient(to bottom, #000, transparent 78%);
}

.auth-orb {
  position: absolute;
  border-radius: 999px;
  filter: blur(1px);
  opacity: 0.65;
}

.orb-one {
  width: 500px;
  height: 500px;
  top: -180px;
  right: -100px;
  background: radial-gradient(circle at 30% 30%, #a5b4fc, #ddd6fe 55%, transparent 72%);
}

.orb-two {
  width: 380px;
  height: 380px;
  bottom: -180px;
  left: 6%;
  background: radial-gradient(circle at 60% 40%, #99f6e4, transparent 65%);
}

.auth-shell {
  width: min(1160px, 100%);
  min-height: 660px;
  display: grid;
  grid-template-columns: 1.03fr 0.97fr;
  background: #fff;
  border-radius: 30px;
  overflow: hidden;
  position: relative;
  z-index: 2;
  box-shadow: 0 30px 80px rgba(39, 47, 111, 0.18);
}

.auth-brand {
  padding: 42px 46px;
  color: #fff;
  background: radial-gradient(circle at 80% 0%, rgba(99, 102, 241, 0.62), transparent 40%),
    radial-gradient(circle at 0% 100%, rgba(34, 184, 166, 0.3), transparent 45%),
    linear-gradient(150deg, #1d2254 0%, #2d3173 58%, #3e3aa5 100%);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  position: relative;
  overflow: hidden;
}

.auth-brand::after {
  content: '';
  position: absolute;
  width: 340px;
  height: 340px;
  right: -150px;
  bottom: -150px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 50%;
  box-shadow: 0 0 0 40px rgba(255, 255, 255, 0.03), 0 0 0 80px rgba(255, 255, 255, 0.02);
}

.brand-row,
.mobile-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-logo {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 44px;
  box-shadow: 0 10px 22px rgba(0, 0, 0, 0.16);
}

.brand-logo img {
  width: 39px;
  height: 39px;
}

.brand-row > div:last-child,
.mobile-brand > div:last-child {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.brand-row strong {
  font-size: 15px;
}

.brand-row span {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.58);
  letter-spacing: 0.04em;
}

.brand-copy {
  position: relative;
  z-index: 1;
  padding: 28px 0;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #a7f3e8;
  letter-spacing: 0.2em;
  margin-bottom: 18px;
}

.eyebrow::before {
  content: '';
  width: 26px;
  height: 1px;
  background: #7ce3d6;
}

.brand-copy h1 {
  margin: 0 0 18px;
  font-size: clamp(38px, 4vw, 58px);
  line-height: 1.18;
  letter-spacing: 0.02em;
  font-weight: 800;
}

.brand-copy h1 em {
  color: #99f6e4;
  font-style: normal;
}

.brand-copy p {
  max-width: 340px;
  margin: 0;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.68);
}

.brand-features {
  display: flex;
  flex-direction: column;
  gap: 14px;
  position: relative;
  z-index: 1;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.feature-icon {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #a7f3e8;
  font-size: 18px;
}

.feature-item div:last-child {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.feature-item strong {
  font-size: 13px;
  font-weight: 600;
}

.feature-item span {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.48);
}

.auth-panel {
  padding: 42px 50px 28px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: #fff;
}

.mobile-brand {
  display: none;
}

.auth-card {
  width: 100%;
  max-width: 420px;
  margin: 0 auto;
}

.auth-switch {
  display: inline-flex;
  padding: 4px;
  margin-bottom: 28px;
  background: #f2f4fb;
  border-radius: 12px;
}

.auth-switch button {
  border: none;
  background: transparent;
  padding: 8px 28px;
  border-radius: 9px;
  color: #8a93a8;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.auth-switch button.active {
  background: #fff;
  color: #312e81;
  font-weight: 700;
  box-shadow: 0 4px 12px rgba(50, 57, 120, 0.1);
}

.auth-heading h2 {
  margin: 0 0 8px;
  font-size: 28px;
  letter-spacing: 0.02em;
  color: #18213a;
}

.auth-heading p {
  margin: 0 0 24px;
  color: #8a93a8;
  font-size: 13px;
}

.auth-form :deep(.el-form-item__label) {
  color: #4b5670;
  font-size: 13px;
  font-weight: 600;
}

.auth-form :deep(.el-input__wrapper) {
  border-radius: 11px;
  box-shadow: 0 0 0 1px #e5e9f4 inset;
  background: #fbfcff;
  padding-top: 3px;
  padding-bottom: 3px;
}

.auth-form :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--campus-primary) inset, 0 0 0 4px rgba(79, 70, 229, 0.08);
}

.auth-submit {
  width: 100%;
  height: 46px;
  margin-top: 6px;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.demo-box {
  margin-top: 24px;
  padding: 14px;
  border: 1px dashed #d9d8ff;
  border-radius: 14px;
  background: #faf9ff;
}

.demo-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  font-size: 12px;
  color: #6d5ee8;
  font-weight: 700;
}

.demo-head small {
  font-weight: 400;
  color: #9098af;
}

.demo-accounts {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.demo-accounts button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  border: 1px solid #e4e2ff;
  border-radius: 8px;
  background: #fff;
  color: #555d76;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.demo-accounts button:hover {
  color: #4f46e5;
  border-color: #b8b5f7;
  transform: translateY(-1px);
}

.demo-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  display: inline-block;
}

.admin-dot {
  background: #f97316;
}

.organizer-dot {
  background: #7c3aed;
}

.student-dot {
  background: #16a394;
}

.auth-bottom {
  margin: 22px 0 0;
  text-align: center;
  font-size: 13px;
  color: #8a93a8;
}

.auth-bottom button {
  border: none;
  background: transparent;
  color: #4f46e5;
  cursor: pointer;
  font-size: 13px;
  padding: 0;
}

.auth-footer {
  margin-top: 28px;
  text-align: center;
  font-size: 11px;
  color: #b0b7c7;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 14px;
}

.span-two {
  grid-column: span 2;
}

.auth-content-enter-active,
.auth-content-leave-active {
  transition: opacity 0.15s ease, transform 0.15s ease;
}

.auth-content-enter-from,
.auth-content-leave-to {
  opacity: 0;
  transform: translateY(5px);
}

@media (max-width: 900px) {
  .auth-shell {
    grid-template-columns: 1fr;
    min-height: auto;
    max-width: 560px;
  }

  .auth-brand {
    display: none;
  }

  .auth-panel {
    padding: 28px 28px 22px;
  }

  .mobile-brand {
    display: flex;
    margin-bottom: 22px;
  }

  .mobile-brand .brand-logo {
    width: 38px;
    height: 38px;
    flex-basis: 38px;
  }

  .mobile-brand .brand-logo img {
    width: 34px;
    height: 34px;
  }

  .mobile-brand strong {
    font-size: 14px;
    color: #202a45;
  }

  .mobile-brand span {
    font-size: 11px;
    color: #8c95aa;
  }
}

@media (max-width: 520px) {
  .auth-page {
    padding: 12px;
  }

  .auth-shell {
    border-radius: 22px;
  }

  .auth-panel {
    padding: 24px 18px 18px;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .span-two {
    grid-column: span 1;
  }

  .auth-card {
    max-width: 100%;
  }
}
</style>
