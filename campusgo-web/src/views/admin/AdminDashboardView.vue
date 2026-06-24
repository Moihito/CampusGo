<template>
  <section class="page-section">
    <el-skeleton v-if="loading" animated :rows="10" />

    <EmptyState
      v-else-if="!dashboard"
      title="平台概览不可访问"
      description="当前账号没有管理员权限，或统计服务暂时不可用。"
    >
      <el-button type="primary" @click="router.push('/')">返回首页</el-button>
    </EmptyState>

    <template v-else>
      <div class="page-heading">
        <div>
          <h1>平台概览</h1>
          <p>活动、报名、签到与审核状态总览</p>
        </div>
        <div class="heading-actions">
          <el-button @click="router.push('/manage/activities')">活动管理</el-button>
        </div>
      </div>

      <div class="stats-grid dashboard-stats">
        <div class="stat-tile">
          <span>用户总数</span>
          <strong>{{ dashboard.totalUsers }}</strong>
          <small>平台注册账号</small>
        </div>
        <div class="stat-tile">
          <span>活动总数</span>
          <strong>{{ dashboard.totalActivities }}</strong>
          <small>全部状态活动</small>
        </div>
        <div class="stat-tile">
          <span>待审核</span>
          <strong>{{ dashboard.pendingReviewActivities }}</strong>
          <small>需要管理员处理</small>
        </div>
        <div class="stat-tile">
          <span>已发布</span>
          <strong>{{ dashboard.publishedActivities }}</strong>
          <small>公开可见活动</small>
        </div>
        <div class="stat-tile">
          <span>报名总数</span>
          <strong>{{ dashboard.totalRegistrations }}</strong>
          <small>所有报名记录</small>
        </div>
        <div class="stat-tile">
          <span>签到总数</span>
          <strong>{{ dashboard.totalCheckIns }}</strong>
          <small>所有签到记录</small>
        </div>
      </div>

      <div class="dashboard-layout">
        <article class="statistics-panel">
          <div class="panel-head">
            <h2>活动状态分布</h2>
            <span class="muted-text">{{ dashboard.totalActivities }} 个活动</span>
          </div>

          <div class="status-bars">
            <div v-for="item in statusDistribution" :key="item.label" class="status-bar">
              <div>
                <span>{{ item.label }}</span>
                <strong>{{ item.value }}</strong>
              </div>
              <el-progress :percentage="statusPercent(item.value)" :stroke-width="10" :show-text="false" />
            </div>
          </div>
        </article>

        <article class="statistics-panel">
          <div class="panel-head">
            <h2>近期活动</h2>
            <span class="muted-text">按发布时间或创建时间排序</span>
          </div>

          <div v-if="dashboard.recentActivities.length" class="recent-activity-list">
            <button
              v-for="activity in dashboard.recentActivities"
              :key="activity.id"
              class="recent-activity-item"
              type="button"
              @click="router.push(`/manage/activities/${activity.id}`)"
            >
              <div>
                <strong>{{ activity.title }}</strong>
                <span>{{ activity.organizerName || '未填写主办方' }}</span>
              </div>
              <div>
                <el-tag :type="activityStatusType(activity.status)" size="small">
                  {{ activityStatusText(activity.status, activity.statusText) }}
                </el-tag>
                <span>{{ formatDateTime(activity.publishTime || activity.createTime) }}</span>
              </div>
            </button>
          </div>

          <p v-else class="inline-empty">平台还没有创建活动。</p>
        </article>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import { getAdminDashboardApi } from '@/api/statistics'
import EmptyState from '@/components/EmptyState.vue'
import type { AdminDashboard } from '@/types/statistics'
import { activityStatusText, activityStatusType, formatDateTime } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const dashboard = ref<AdminDashboard | null>(null)

const statusDistribution = computed(() => {
  if (!dashboard.value) {
    return []
  }
  return [
    { label: '草稿', value: dashboard.value.draftActivities },
    { label: '待审核', value: dashboard.value.pendingReviewActivities },
    { label: '已发布', value: dashboard.value.publishedActivities },
    { label: '已驳回', value: dashboard.value.rejectedActivities },
    { label: '已结束', value: dashboard.value.finishedActivities },
    { label: '已取消', value: dashboard.value.cancelledActivities },
  ]
})

function statusPercent(value: number): number {
  if (!dashboard.value?.totalActivities) {
    return 0
  }
  return Math.round((value / dashboard.value.totalActivities) * 100)
}

async function loadDashboard(): Promise<void> {
  loading.value = true
  try {
    const response = await getAdminDashboardApi()
    dashboard.value = {
      ...response.data,
      recentActivities: response.data.recentActivities || [],
    }
  } catch {
    dashboard.value = null
  } finally {
    loading.value = false
  }
}

onMounted(loadDashboard)
</script>
