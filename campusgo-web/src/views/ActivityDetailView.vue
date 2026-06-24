<template>
  <section class="detail-page">
    <el-skeleton v-if="loading" animated :rows="8" />

    <EmptyState
      v-else-if="!activity"
      title="活动不存在"
      description="该活动可能尚未发布或已被移除。"
    >
      <el-button type="primary" @click="router.push('/activities')">返回活动广场</el-button>
    </EmptyState>

    <template v-else>
      <div class="detail-cover" :style="coverStyle">
        <span>{{ activity.categoryName || '校园活动' }}</span>
      </div>

      <div class="detail-layout">
        <article class="detail-content">
          <div class="detail-title">
            <el-tag effect="plain">{{ activity.statusText }}</el-tag>
            <h1>{{ activity.title }}</h1>
            <p>{{ activity.summary }}</p>
          </div>

          <el-divider />

          <h2>活动详情</h2>
          <p class="content-text">{{ activity.content }}</p>
        </article>

        <aside class="detail-side">
          <div class="info-list">
            <div>
              <span>主办方</span>
              <strong>{{ activity.organizerName }}</strong>
            </div>
            <div>
              <span>地点</span>
              <strong>{{ activity.location }}</strong>
            </div>
            <div>
              <span>报名时间</span>
              <strong>{{ formatDateTimeRange(activity.registrationStartTime, activity.registrationEndTime) }}</strong>
            </div>
            <div>
              <span>活动时间</span>
              <strong>{{ formatDateTimeRange(activity.activityStartTime, activity.activityEndTime) }}</strong>
            </div>
            <div>
              <span>名额</span>
              <strong>{{ quotaText }}</strong>
            </div>
          </div>

          <div v-if="registrationLoading" class="registration-panel">
            <el-skeleton animated :rows="3" />
          </div>

          <div v-else-if="registration" class="registration-panel">
            <div class="registration-panel-head">
              <span>我的报名</span>
              <el-tag :type="registrationStatusType(registration.registrationStatus)">
                {{ registration.registrationStatusText }}
              </el-tag>
            </div>
            <p class="registration-no">编号：{{ registration.registrationNo }}</p>
            <p class="registration-time">报名时间：{{ formatDateTime(registration.registrationTime) }}</p>

            <div class="registration-actions">
              <el-button
                v-if="registration.registrationStatus === REGISTRATION_STATUS.REGISTERED"
                type="primary"
                @click="router.push(`/registrations/${registration.id}`)"
              >
                查看报名凭证
              </el-button>
              <el-button
                v-if="registration.registrationStatus === REGISTRATION_STATUS.REGISTERED && registration.canCancel"
                :loading="actionLoading"
                @click="cancelCurrentRegistration"
              >
                取消报名
              </el-button>
              <el-button
                v-if="registration.registrationStatus === REGISTRATION_STATUS.CANCELLED"
                type="primary"
                :loading="actionLoading"
                @click="submitRegistration"
              >
                重新报名
              </el-button>
              <el-button @click="router.push('/registrations/my')">查看我的报名</el-button>
            </div>
          </div>

          <el-button
            v-else
            class="signup-button"
            type="primary"
            size="large"
            :loading="actionLoading"
            @click="handleSignup"
          >
            {{ userStore.isLoggedIn ? '报名活动' : '登录后报名' }}
          </el-button>
        </aside>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { getActivityDetailApi } from '@/api/activity'
import {
  cancelRegistrationApi,
  getActivityRegistrationApi,
  registerActivityApi,
} from '@/api/registration'
import EmptyState from '@/components/EmptyState.vue'
import { useUserStore } from '@/stores/user'
import type { ActivityDetail } from '@/types/activity'
import { REGISTRATION_STATUS, type Registration } from '@/types/registration'
import { formatDateTime, formatDateTimeRange, registrationStatusType } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const registrationLoading = ref(false)
const actionLoading = ref(false)
const activity = ref<ActivityDetail | null>(null)
const registration = ref<Registration | null>(null)

const activityId = computed(() => String(route.params.id))

const coverStyle = computed(() => {
  if (activity.value?.coverImage) {
    return { backgroundImage: `url(${activity.value.coverImage})` }
  }
  return {}
})

const quotaText = computed(() => {
  if (!activity.value) {
    return ''
  }
  if (!activity.value.maxParticipants || activity.value.maxParticipants <= 0) {
    return `已报名 ${activity.value.registrationCount} 人`
  }
  return `${activity.value.registrationCount} / ${activity.value.maxParticipants} 人`
})

function handleSignup(): void {
  if (!userStore.isLoggedIn) {
    router.push({
      path: '/login',
      query: { redirect: route.fullPath },
    })
    return
  }

  submitRegistration()
}

async function submitRegistration(): Promise<void> {
  actionLoading.value = true
  try {
    await registerActivityApi(activityId.value)
    ElMessage.success('报名成功')
    await refreshAfterAction()
  } finally {
    actionLoading.value = false
  }
}

async function cancelCurrentRegistration(): Promise<void> {
  if (!registration.value) {
    return
  }

  try {
    await ElMessageBox.confirm('取消后如活动仍可报名，可以重新报名。确定取消吗？', '取消报名', {
      confirmButtonText: '确定取消',
      cancelButtonText: '再想想',
      type: 'warning',
    })
  } catch {
    return
  }

  actionLoading.value = true
  try {
    await cancelRegistrationApi(registration.value.id, { reason: '用户在前端取消报名' })
    ElMessage.success('已取消报名')
    await refreshAfterAction()
  } finally {
    actionLoading.value = false
  }
}

async function refreshAfterAction(): Promise<void> {
  await Promise.all([loadDetail(), loadRegistration()])
}

async function loadRegistration(): Promise<void> {
  if (!userStore.isLoggedIn) {
    registration.value = null
    return
  }

  registrationLoading.value = true
  try {
    const response = await getActivityRegistrationApi(activityId.value)
    registration.value = response.data
  } finally {
    registrationLoading.value = false
  }
}

async function loadDetail(): Promise<void> {
  loading.value = true
  try {
    const response = await getActivityDetailApi(activityId.value)
    activity.value = response.data
  } catch {
    activity.value = null
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await loadDetail()
  await loadRegistration()
})
</script>
