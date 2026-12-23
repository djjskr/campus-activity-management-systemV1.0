<template>
  <div class="page-container not-found-page">
    <div class="not-found-card">
      <span class="code">404</span>
      <h1>页面走丢了</h1>
      <p>你访问的页面不存在或已经被移除，可以返回首页继续浏览。</p>
      <el-button type="primary" round @click="router.replace('/home')">返回首页</el-button>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<style scoped>
.not-found-page {
  min-height: 70vh;
  display: flex;
  align-items: center;
  justify-content: center;
}

.not-found-card {
  text-align: center;
  padding: 48px 56px;
  background: #fff;
  border: 1px solid #e8ecf5;
  border-radius: 22px;
  box-shadow: 0 18px 42px rgba(31, 47, 82, 0.08);
}

.not-found-card .code {
  display: block;
  font-size: 92px;
  line-height: 1;
  font-weight: 800;
  color: #dfe2f8;
  letter-spacing: -0.03em;
}

.not-found-card h1 {
  margin: 8px 0 8px;
  color: #26324f;
}

.not-found-card p {
  margin: 0 0 22px;
  color: #8a93a8;
  font-size: 13px;
}
</style>
