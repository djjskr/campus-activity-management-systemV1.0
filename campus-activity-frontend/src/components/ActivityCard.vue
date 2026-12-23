<template>
  <article class="activity-card" :class="{ canceled: activity.status === 'CANCELED' }">
    <router-link :to="`/activities/${activity.id}`" class="activity-card-main">
      <div class="cover-wrap">
        <img v-if="activity.coverUrl" :src="activity.coverUrl" :alt="activity.title" class="cover-image" />
        <div v-else class="cover-placeholder" :class="`tone-${Number(activity.categoryId || 1) % 6}`">
          <span class="placeholder-ring ring-one"></span>
          <span class="placeholder-ring ring-two"></span>
          <span class="placeholder-category">{{ activity.categoryName || '校园活动' }}</span>
          <strong>{{ activity.title?.slice(0, 1) || '活' }}</strong>
        </div>
        <div class="cover-top">
          <el-tag :type="activityStatusType(activity.status)" effect="light" round class="status-tag">
            {{ activityStatusLabel(activity.status) }}
          </el-tag>
          <span v-if="activity.favorite" class="favorite-mark"><el-icon><StarFilled /></el-icon>已收藏</span>
        </div>
      </div>

      <div class="card-content">
        <div class="card-meta top">
          <span class="category">{{ activity.categoryName || '未分类' }}</span>
          <span class="organizer"><el-icon><UserFilled /></el-icon>{{ activity.organizerName || '组织者' }}</span>
        </div>
        <h3 class="card-title">{{ activity.title }}</h3>
        <p class="card-desc">{{ activity.description }}</p>
        <div class="card-info">
          <span><el-icon><Clock /></el-icon>{{ formatDateTime(activity.startTime) }}</span>
          <span><el-icon><Location /></el-icon>{{ activity.location }}</span>
        </div>
        <div class="card-footer">
          <span class="quota"><strong>{{ activity.approvedCount }}</strong> / {{ activity.capacity }} 已报名</span>
          <span class="remaining">剩余 {{ activity.remaining }} 个名额</span>
        </div>
      </div>
    </router-link>
    <div v-if="$slots.actions" class="card-actions">
      <slot name="actions" />
    </div>
  </article>
</template>

<script setup>
import {
  activityStatusLabel,
  activityStatusType,
  formatDateTime
} from '@/utils/format'

defineProps({
  activity: {
    type: Object,
    required: true
  }
})
</script>

<style scoped>
.activity-card {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid rgba(226, 231, 244, 0.9);
  border-radius: 18px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(31, 47, 82, 0.05);
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
}

.activity-card:hover {
  transform: translateY(-4px);
  border-color: rgba(128, 119, 242, 0.32);
  box-shadow: 0 18px 36px rgba(52, 48, 122, 0.12);
}

.activity-card.canceled {
  filter: saturate(0.72);
}

.activity-card-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.cover-wrap {
  position: relative;
  aspect-ratio: 16 / 7.2;
  overflow: hidden;
  background: #eef0fb;
}

.cover-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.35s ease;
}

.activity-card:hover .cover-image {
  transform: scale(1.04);
}

.cover-placeholder {
  width: 100%;
  height: 100%;
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #fff;
  overflow: hidden;
}

.tone-0 {
  background: linear-gradient(135deg, #3940a8, #6d5ee8 58%, #9c8cff);
}

.tone-1 {
  background: linear-gradient(135deg, #0f766e, #14b8a6 60%, #6ee7d4);
}

.tone-2 {
  background: linear-gradient(135deg, #9a3412, #f97316 58%, #fdba74);
}

.tone-3 {
  background: linear-gradient(135deg, #4c1d95, #7c3aed 58%, #c4b5fd);
}

.tone-4 {
  background: linear-gradient(135deg, #075985, #0284c7 58%, #7dd3fc);
}

.tone-5 {
  background: linear-gradient(135deg, #9f1239, #e11d48 58%, #fda4af);
}

.placeholder-ring {
  position: absolute;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 50%;
}

.ring-one {
  width: 190px;
  height: 190px;
  right: -60px;
  top: -80px;
}

.ring-two {
  width: 120px;
  height: 120px;
  left: -30px;
  bottom: -50px;
}

.placeholder-category {
  position: relative;
  font-size: 11px;
  letter-spacing: 0.1em;
  opacity: 0.78;
  margin-bottom: 4px;
}

.cover-placeholder strong {
  position: relative;
  font-size: 36px;
  font-weight: 800;
  opacity: 0.95;
}

.cover-top {
  position: absolute;
  top: 12px;
  left: 12px;
  right: 12px;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.status-tag {
  border-color: transparent;
  background-color: rgba(255, 255, 255, 0.92);
  font-weight: 600;
}

.favorite-mark {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 5px 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.9);
  color: #f59e0b;
  font-size: 11px;
}

.card-content {
  padding: 14px 16px 15px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}

.card-meta.top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  font-size: 11px;
}

.category {
  color: #5e50db;
  font-weight: 700;
}

.organizer {
  color: #8d96aa;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-title {
  margin: 0;
  font-size: 17px;
  line-height: 1.4;
  color: #18233a;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 47px;
}

.card-desc {
  margin: 0;
  color: #8a93a8;
  font-size: 12px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 40px;
}

.card-info {
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 12px;
  color: #66718a;
}

.card-info span {
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-info .el-icon {
  color: #9ba3b6;
  flex-shrink: 0;
}

.card-footer {
  margin-top: auto;
  padding-top: 11px;
  border-top: 1px dashed #e9edf6;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.quota {
  color: #8a93a8;
}

.quota strong {
  color: #3e49c8;
  font-size: 15px;
}

.remaining {
  color: #16a394;
  font-weight: 600;
  white-space: nowrap;
}

.card-actions {
  padding: 0 16px 15px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.card-actions :deep(.el-button) {
  flex: 1;
  min-width: 80px;
}
</style>
