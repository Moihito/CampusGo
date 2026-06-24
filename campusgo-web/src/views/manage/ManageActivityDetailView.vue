<template>
  <section class="page-section">
    <el-skeleton v-if="loading" animated :rows="10" />

    <EmptyState
      v-else-if="!activity"
      title="活动不存在或无权访问"
      description="请返回活动管理列表重新选择。"
    >
      <el-button type="primary" @click="router.push('/manage/activities')">返回活动管理</el-button>
    </EmptyState>

    <template v-else>
      <div class="page-heading">
        <div>
          <h1>{{ activity.title }}</h1>
          <p>管理活动信息、审核状态和现场签到入口。</p>
        </div>
        <div class="heading-actions">
          <el-button @click="router.push('/manage/activities')">返回列表</el-button>
          <el-button type="primary" @click="router.push(`/manage/activities/${activity.id}/check-ins`)">
            查看签到
          </el-button>
          <el-button @click="router.push(`/manage/activities/${activity.id}/statistics`)">
            数据统计
          </el-button>
        </div>
      </div>

      <div class="detail-cover manage-detail-cover" :style="coverStyle">
        <span>{{ activity.categoryName || '校园活动' }}</span>
      </div>

      <div class="manage-detail-layout">
        <article class="credential-main">
          <div class="manage-card-head">
            <div>
              <h2>活动信息</h2>
              <p>{{ activity.summary || '暂无简介' }}</p>
            </div>
            <el-tag :type="activityStatusType(activity.status)">
              {{ activityStatusText(activity.status, activity.statusText) }}
            </el-tag>
          </div>

          <div class="registration-meta-grid detail-meta">
            <span>主办方：{{ activity.organizerName || '未填写' }}</span>
            <span>地点：{{ activity.location }}</span>
            <span>报名时间：{{ formatDateTimeRange(activity.registrationStartTime, activity.registrationEndTime) }}</span>
            <span>活动时间：{{ formatDateTimeRange(activity.activityStartTime, activity.activityEndTime) }}</span>
            <span>人数上限：{{ activity.maxParticipants || '不限' }}</span>
            <span>报名人数：{{ activity.registrationCount }}</span>
            <span>签到人数：{{ activity.checkInCount }}</span>
            <span>创建时间：{{ formatDateTime(activity.createTime) }}</span>
            <span>发布时间：{{ formatDateTime(activity.publishTime) }}</span>
            <span>更新时间：{{ formatDateTime(activity.updateTime) }}</span>
          </div>

          <el-alert
            v-if="activity.auditRemark"
            class="form-alert"
            type="warning"
            show-icon
            :closable="false"
            :title="`审核备注：${activity.auditRemark}`"
          />

          <el-divider />

          <h2>活动详情</h2>
          <p class="content-text">{{ activity.content || '暂无详情' }}</p>
        </article>

        <aside class="detail-side">
          <h2>管理操作</h2>
          <div class="registration-actions">
            <el-button
              v-if="activity.canEdit"
              @click="router.push(`/manage/activities/${activity.id}/edit`)"
            >
              编辑活动
            </el-button>
            <el-button
              v-if="activity.canSubmit"
              type="primary"
              :loading="actionLoading"
              @click="submitForReview"
            >
              提交审核
            </el-button>
            <el-button @click="router.push(`/manage/activities/${activity.id}/check-ins`)">
              查看签到
            </el-button>
            <el-button @click="router.push(`/manage/activities/${activity.id}/statistics`)">
              数据统计
            </el-button>
            <template v-if="activity.canAudit && userStore.hasRole('ADMIN')">
              <el-button type="success" :loading="actionLoading" @click="approve">
                审核通过
              </el-button>
              <el-button type="danger" :loading="actionLoading" @click="reject">
                驳回
              </el-button>
            </template>
          </div>
        </aside>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { auditActivityApi, getMyActivityDetailApi, submitActivityApi } from '@/api/manageActivity'
import EmptyState from '@/components/EmptyState.vue'
import { useUserStore } from '@/stores/user'
import type { MyActivityDetail } from '@/types/manageActivity'
import { activityStatusText, activityStatusType, formatDateTime, formatDateTimeRange } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const actionLoading = ref(false)
const activity = ref<MyActivityDetail | null>(null)

const activityId = computed(() => String(route.params.id))
const coverStyle = computed(() => {
  if (activity.value?.coverImage) {
    return { backgroundImage: `url(${activity.value.coverImage})` }
  }
  return {}
})

async function loadDetail(): Promise<void> {
  loading.value = true
  try {
    const response = await getMyActivityDetailApi(activityId.value)
    activity.value = response.data
  } catch {
    activity.value = null
  } finally {
    loading.value = false
  }
}

async function submitForReview(): Promise<void> {
  try {
    await ElMessageBox.confirm('确认提交审核吗？提交后需等待管理员审核。', '提交审核', {
      confirmButtonText: '确认提交',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }

  actionLoading.value = true
  try {
    await submitActivityApi(activityId.value)
    ElMessage.success('已提交审核')
    await loadDetail()
  } finally {
    actionLoading.value = false
  }
}

async function approve(): Promise<void> {
  try {
    await ElMessageBox.confirm('确认审核通过该活动吗？', '审核通过', {
      confirmButtonText: '通过',
      cancelButtonText: '取消',
      type: 'success',
    })
  } catch {
    return
  }

  actionLoading.value = true
  try {
    await auditActivityApi(activityId.value, { approved: true })
    ElMessage.success('已审核通过')
    await loadDetail()
  } finally {
    actionLoading.value = false
  }
}

async function reject(): Promise<void> {
  let remark = ''
  try {
    const result = await ElMessageBox.prompt('请输入驳回原因，最多 255 字。', '审核驳回', {
      confirmButtonText: '确认驳回',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputValidator: (value) => Boolean(value.trim()) || '请填写审核意见',
    })
    remark = result.value.trim()
  } catch {
    return
  }

  actionLoading.value = true
  try {
    await auditActivityApi(activityId.value, { approved: false, remark })
    ElMessage.success('已驳回')
    await loadDetail()
  } finally {
    actionLoading.value = false
  }
}

onMounted(loadDetail)
</script>
