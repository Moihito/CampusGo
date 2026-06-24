<template>
  <section class="home-page">
    <div class="hero-section">
      <div class="hero-copy">
        <el-tag effect="plain">校园活动平台</el-tag>
        <h1>CampusGo 校园活动报名与智能验票平台</h1>
        <p>连接活动发布、在线报名、二维码凭证与现场签到，让校园活动组织更清晰，参与更轻松。</p>
        <div class="hero-actions">
          <el-button type="primary" size="large" @click="router.push('/activities')">
            <el-icon><Search /></el-icon>
            浏览活动
          </el-button>
          <el-button size="large" @click="goAccount">
            <el-icon><User /></el-icon>
            {{ userStore.isLoggedIn ? '进入活动广场' : '立即登录 / 注册' }}
          </el-button>
        </div>
      </div>
      <div class="hero-panel" aria-label="平台能力">
        <div>
          <strong>活动发布</strong>
          <span>主办方提交审核后公开展示</span>
        </div>
        <div>
          <strong>在线报名</strong>
          <span>活动容量与报名状态统一管理</span>
        </div>
        <div>
          <strong>现场签到</strong>
          <span>二维码凭证与手动验票双路径</span>
        </div>
      </div>
    </div>

    <section class="section-block">
      <div class="section-title">
        <div>
          <h2>近期活动</h2>
          <p>看看正在开放浏览的校园活动。</p>
        </div>
        <el-button text type="primary" @click="router.push('/activities')">
          查看全部
          <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>

      <div v-if="loading" class="activity-grid">
        <el-skeleton v-for="item in 3" :key="item" animated class="skeleton-card" />
      </div>

      <EmptyState
        v-else-if="activities.length === 0"
        title="暂无公开活动"
        description="活动发布后会展示在这里。"
      />

      <div v-else class="activity-grid">
        <ActivityCard v-for="activity in activities" :key="activity.id" :activity="activity" />
      </div>
    </section>
  </section>
</template>

<script setup lang="ts">
import { ArrowRight, Search, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import { getActivitiesApi } from '@/api/activity'
import ActivityCard from '@/components/ActivityCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { useUserStore } from '@/stores/user'
import type { ActivityListItem } from '@/types/activity'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const activities = ref<ActivityListItem[]>([])

function goAccount(): void {
  router.push(userStore.isLoggedIn ? '/activities' : '/login')
}

async function loadActivities(): Promise<void> {
  loading.value = true
  try {
    const response = await getActivitiesApi({ pageNum: 1, pageSize: 6 })
    activities.value = response.data.records
  } catch {
    ElMessage.error('近期活动加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadActivities)
</script>
