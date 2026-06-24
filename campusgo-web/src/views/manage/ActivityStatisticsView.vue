<template>
  <section class="page-section">
    <el-skeleton v-if="loading" animated :rows="10" />

    <EmptyState
      v-else-if="!statistics"
      title="统计数据不可访问"
      description="活动不存在，或当前账号没有查看该活动统计的权限。"
    >
      <el-button type="primary" @click="router.push('/manage/activities')">返回活动管理</el-button>
    </EmptyState>

    <template v-else>
      <div class="page-heading">
        <div>
          <h1>{{ statistics.activityTitle }}</h1>
          <p>报名、签到和最近入场记录统计</p>
        </div>
        <div class="heading-actions">
          <el-button @click="router.push(`/manage/activities/${activityId}`)">管理详情</el-button>
          <el-button type="primary" @click="router.push(`/manage/activities/${activityId}/check-ins`)">
            查看签到
          </el-button>
        </div>
      </div>

      <div class="stats-grid">
        <div class="stat-tile">
          <span>报名人数</span>
          <strong>{{ statistics.registrationCount }}</strong>
          <small>上限 {{ participantLimitText }}</small>
        </div>
        <div class="stat-tile">
          <span>签到人数</span>
          <strong>{{ statistics.checkInCount }}</strong>
          <small>签到率 {{ formatRate(statistics.checkInRate) }}</small>
        </div>
        <div class="stat-tile">
          <span>剩余名额</span>
          <strong>{{ remainingSlotsText }}</strong>
          <small>活动状态 {{ activityStatusText(statistics.activityStatus) }}</small>
        </div>
        <div class="stat-tile">
          <span>报名率</span>
          <strong>{{ formatRate(statistics.registrationRate) }}</strong>
          <small>按名额上限计算</small>
        </div>
      </div>

      <div class="statistics-layout">
        <article class="statistics-panel">
          <div class="panel-head">
            <h2>报名状态</h2>
            <el-tag :type="activityStatusType(statistics.activityStatus)">
              {{ activityStatusText(statistics.activityStatus) }}
            </el-tag>
          </div>
          <div class="status-counts">
            <div>
              <span>有效报名</span>
              <strong>{{ statistics.registeredCount }}</strong>
            </div>
            <div>
              <span>已取消</span>
              <strong>{{ statistics.cancelledCount }}</strong>
            </div>
            <div>
              <span>候补</span>
              <strong>{{ statistics.waitlistedCount }}</strong>
            </div>
            <div>
              <span>无效</span>
              <strong>{{ statistics.invalidCount }}</strong>
            </div>
          </div>
          <el-progress :percentage="clampRate(statistics.registrationRate)" :stroke-width="12" />
        </article>

        <article class="statistics-panel">
          <div class="panel-head">
            <h2>签到方式</h2>
            <span class="muted-text">扫码与手动签到汇总</span>
          </div>
          <div class="status-counts two-columns">
            <div>
              <span>扫码签到</span>
              <strong>{{ statistics.scanCheckInCount }}</strong>
            </div>
            <div>
              <span>手动签到</span>
              <strong>{{ statistics.manualCheckInCount }}</strong>
            </div>
          </div>
          <el-progress :percentage="clampRate(statistics.checkInRate)" :stroke-width="12" color="#1f7a8c" />
        </article>
      </div>

      <section class="records-section">
        <div class="panel-head">
          <h2>最近签到</h2>
          <span class="muted-text">最多显示 5 条</span>
        </div>

        <el-table v-if="statistics.recentCheckIns.length" :data="statistics.recentCheckIns" class="records-table">
          <el-table-column prop="attendeeName" label="姓名" min-width="110" />
          <el-table-column prop="studentNo" label="学号" min-width="120" />
          <el-table-column prop="registrationNo" label="报名编号" min-width="180" show-overflow-tooltip />
          <el-table-column prop="checkInTypeText" label="签到方式" width="120" />
          <el-table-column label="签到时间" min-width="170">
            <template #default="{ row }">
              {{ formatDateTime(row.checkInTime) }}
            </template>
          </el-table-column>
        </el-table>

        <p v-else class="inline-empty">该活动还没有学生完成签到。</p>
      </section>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { getActivityStatisticsApi } from '@/api/statistics'
import EmptyState from '@/components/EmptyState.vue'
import type { ActivityStatistics } from '@/types/statistics'
import { activityStatusText, activityStatusType, formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const statistics = ref<ActivityStatistics | null>(null)
const activityId = computed(() => String(route.params.id))

const participantLimitText = computed(() => {
  if (!statistics.value || statistics.value.maxParticipants === 0) {
    return '不限'
  }
  return `${statistics.value.maxParticipants} 人`
})

const remainingSlotsText = computed(() => {
  if (!statistics.value || statistics.value.remainingSlots === null || statistics.value.remainingSlots === undefined) {
    return '不限'
  }
  return String(statistics.value.remainingSlots)
})

function clampRate(value?: number | null): number {
  if (value === null || value === undefined || Number.isNaN(value)) {
    return 0
  }
  return Math.max(0, Math.min(100, Number(value)))
}

function formatRate(value?: number | null): string {
  if (value === null || value === undefined) {
    return '-'
  }
  return `${clampRate(value).toFixed(2)}%`
}

async function loadStatistics(): Promise<void> {
  loading.value = true
  try {
    const response = await getActivityStatisticsApi(activityId.value)
    statistics.value = {
      ...response.data,
      recentCheckIns: response.data.recentCheckIns || [],
    }
  } catch {
    statistics.value = null
  } finally {
    loading.value = false
  }
}

onMounted(loadStatistics)
</script>
