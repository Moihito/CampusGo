<template>
  <article class="activity-card" @click="openDetail">
    <div class="activity-cover" :style="coverStyle">
      <span>{{ categoryName }}</span>
    </div>
    <div class="activity-body">
      <div class="activity-card-head">
        <h3>{{ activity.title }}</h3>
        <el-tag size="small" effect="plain">{{ activity.statusText }}</el-tag>
      </div>
      <p class="activity-summary">{{ activity.summary }}</p>
      <div class="activity-meta">
        <span>
          <el-icon><Calendar /></el-icon>
          {{ formatRange(activity.activityStartTime, activity.activityEndTime) }}
        </span>
        <span>
          <el-icon><Location /></el-icon>
          {{ activity.location }}
        </span>
        <span>
          <el-icon><User /></el-icon>
          {{ activity.organizerName }}
        </span>
      </div>
      <div class="activity-footer">
        <span>{{ signupText }}</span>
        <el-button type="primary" text>
          查看详情
          <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import { ArrowRight, Calendar, Location, User } from '@element-plus/icons-vue'
import { computed } from 'vue'
import { useRouter } from 'vue-router'

import type { ActivityListItem } from '@/types/activity'

const props = defineProps<{
  activity: ActivityListItem
}>()

const router = useRouter()

const categoryName = computed(() => props.activity.categoryName || '校园活动')
const signupText = computed(() => {
  const max = props.activity.maxParticipants
  if (!max || max <= 0) {
    return `已报名 ${props.activity.registrationCount} 人`
  }
  return `${props.activity.registrationCount} / ${max} 人`
})
const coverStyle = computed(() => {
  if (props.activity.coverImage) {
    return { backgroundImage: `url(${props.activity.coverImage})` }
  }
  return {}
})

function formatRange(start: string, end: string): string {
  const startDate = formatDate(start)
  const endDate = formatDate(end)
  return startDate === endDate ? startDate : `${startDate} - ${endDate}`
}

function formatDate(value: string): string {
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(value))
}

function openDetail(): void {
  router.push(`/activities/${props.activity.id}`)
}
</script>
