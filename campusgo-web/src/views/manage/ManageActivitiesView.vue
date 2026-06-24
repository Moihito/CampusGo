<template>
  <section class="page-section">
    <div class="page-heading">
      <div>
        <h1>活动管理</h1>
        <p>管理你有权限查看的活动草稿、审核状态和现场签到。</p>
      </div>
      <el-button type="primary" @click="router.push('/manage/activities/create')">创建活动</el-button>
    </div>

    <div class="manage-filter">
      <el-segmented v-model="query.status" :options="statusSegments" @change="search" />
    </div>

    <div v-if="loading" class="manage-list">
      <el-skeleton v-for="item in 4" :key="item" animated class="manage-card" />
    </div>

    <EmptyState
      v-else-if="activities.length === 0"
      title="暂无活动"
      description="创建活动草稿后，会在这里进行提交审核和管理。"
    >
      <el-button type="primary" @click="router.push('/manage/activities/create')">创建活动</el-button>
    </EmptyState>

    <div v-else class="manage-list">
      <article v-for="activity in activities" :key="activity.id" class="manage-card">
        <div class="manage-card-main">
          <div class="manage-card-head">
            <div>
              <h2>{{ activity.title }}</h2>
              <p>{{ activity.summary || '暂无简介' }}</p>
            </div>
            <el-tag :type="activityStatusType(activity.status)">
              {{ activityStatusText(activity.status, activity.statusText) }}
            </el-tag>
          </div>

          <div class="manage-meta-grid">
            <span>分类：{{ activity.categoryName || '未分类' }}</span>
            <span>主办方：{{ activity.organizerName || '未填写' }}</span>
            <span>活动时间：{{ formatDateTimeRange(activity.activityStartTime, activity.activityEndTime) }}</span>
            <span>报名人数：{{ activity.registrationCount }}</span>
            <span>签到人数：{{ activity.checkInCount }}</span>
            <span>创建时间：{{ formatDateTime(activity.createTime) }}</span>
          </div>

          <p v-if="activity.auditRemark" class="audit-remark">审核意见：{{ activity.auditRemark }}</p>
        </div>

        <div class="manage-card-actions">
          <el-button @click="router.push(`/manage/activities/${activity.id}`)">管理详情</el-button>
          <el-button
            v-if="canEdit(activity)"
            @click="router.push(`/manage/activities/${activity.id}/edit`)"
          >
            编辑
          </el-button>
          <el-button
            v-if="canSubmit(activity)"
            type="primary"
            :loading="submittingId === activity.id"
            @click="submitActivity(activity.id)"
          >
            提交审核
          </el-button>
          <el-button @click="router.push(`/manage/activities/${activity.id}/check-ins`)">
            查看签到
          </el-button>
          <el-button @click="router.push(`/manage/activities/${activity.id}/statistics`)">
            数据统计
          </el-button>
        </div>
      </article>
    </div>

    <div v-if="page.total > 0" class="pagination-row">
      <el-pagination
        v-model:current-page="page.pageNum"
        v-model:page-size="page.pageSize"
        :page-sizes="[10, 20, 30, 50]"
        :total="page.total"
        background
        layout="total, sizes, prev, pager, next"
        @current-change="loadActivities"
        @size-change="handleSizeChange"
      />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { getMyActivitiesApi, submitActivityApi } from '@/api/manageActivity'
import EmptyState from '@/components/EmptyState.vue'
import { ACTIVITY_STATUS, ACTIVITY_STATUS_OPTIONS, type MyActivity } from '@/types/manageActivity'
import { activityStatusText, activityStatusType, formatDateTime, formatDateTimeRange } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const submittingId = ref<number | null>(null)
const activities = ref<MyActivity[]>([])

const statusSegments = [
  { label: '全部', value: -1 },
  ...ACTIVITY_STATUS_OPTIONS,
]

const query = reactive({
  status: -1,
})

const page = reactive({
  total: 0,
  pageNum: 1,
  pageSize: 10,
})

function canEdit(activity: MyActivity): boolean {
  return activity.status === ACTIVITY_STATUS.DRAFT || activity.status === ACTIVITY_STATUS.REJECTED
}

function canSubmit(activity: MyActivity): boolean {
  return activity.status === ACTIVITY_STATUS.DRAFT || activity.status === ACTIVITY_STATUS.REJECTED
}

async function loadActivities(): Promise<void> {
  loading.value = true
  try {
    const response = await getMyActivitiesApi({
      status: query.status >= 0 ? query.status : undefined,
      pageNum: page.pageNum,
      pageSize: page.pageSize,
    })
    activities.value = response.data.records
    page.total = response.data.total
    page.pageNum = response.data.pageNum
    page.pageSize = response.data.pageSize
  } finally {
    loading.value = false
  }
}

function search(): void {
  page.pageNum = 1
  loadActivities()
}

function handleSizeChange(): void {
  page.pageNum = 1
  loadActivities()
}

async function submitActivity(activityId: number): Promise<void> {
  try {
    await ElMessageBox.confirm('提交后活动将进入待审核状态，确认提交吗？', '提交审核', {
      confirmButtonText: '确认提交',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }

  submittingId.value = activityId
  try {
    await submitActivityApi(activityId)
    ElMessage.success('已提交审核')
    await loadActivities()
  } finally {
    submittingId.value = null
  }
}

onMounted(loadActivities)
</script>
