<template>
  <section class="page-section">
    <el-skeleton v-if="loading" animated :rows="8" />

    <EmptyState
      v-else-if="!registration"
      title="报名记录不存在"
      description="该记录可能不存在，或不属于当前登录用户。"
    >
      <el-button type="primary" @click="router.push('/registrations/my')">返回我的报名</el-button>
    </EmptyState>

    <template v-else>
      <div class="page-heading">
        <div>
          <h1>报名凭证</h1>
          <p>{{ registration.activityTitle }}</p>
        </div>
        <el-button @click="router.push('/registrations/my')">返回我的报名</el-button>
      </div>

      <div class="credential-layout">
        <article class="credential-main">
          <div class="registration-card-title">
            <h2>{{ registration.activityTitle }}</h2>
            <el-tag :type="registrationStatusType(registration.registrationStatus)">
              {{ registration.registrationStatusText }}
            </el-tag>
          </div>

          <div class="registration-meta-grid detail-meta">
            <span>活动地点：{{ registration.location }}</span>
            <span>活动时间：{{ formatDateTimeRange(registration.activityStartTime, registration.activityEndTime) }}</span>
            <span>报名编号：{{ registration.registrationNo }}</span>
            <span>报名时间：{{ formatDateTime(registration.registrationTime) }}</span>
            <span>主办方：{{ registration.organizerName }}</span>
            <span>分类：{{ registration.categoryName || '未分类' }}</span>
          </div>

          <el-divider />

          <section>
            <h3>签到状态</h3>
            <div v-if="checkInStatus?.checkedIn" class="checkin-status success">
              <strong>已签到</strong>
              <span>签到时间：{{ formatDateTime(checkInStatus.checkInTime) }}</span>
              <span>签到方式：{{ checkInStatus.checkInTypeText || '现场签到' }}</span>
            </div>
            <div v-else class="checkin-status">
              <strong>暂未签到</strong>
              <span>到达活动现场后，请向工作人员出示二维码。</span>
            </div>
          </section>

          <template v-if="registration.registrationStatus === REGISTRATION_STATUS.CANCELLED">
            <el-divider />
            <section>
              <h3>取消信息</h3>
              <p class="muted-text">取消时间：{{ formatDateTime(registration.cancelTime) }}</p>
              <p class="muted-text">取消原因：{{ registration.cancelReason || '未填写' }}</p>
            </section>
          </template>
        </article>

        <aside class="qr-card">
          <template v-if="registration.registrationStatus === REGISTRATION_STATUS.REGISTERED">
            <h2>现场验票二维码</h2>
            <div class="qr-box">
              <el-skeleton v-if="qrLoading" animated :rows="4" />
              <img v-else-if="qrImageUrl" :src="qrImageUrl" alt="报名二维码">
              <EmptyState
                v-else
                title="二维码暂不可用"
                description="请稍后重试，或联系活动工作人员。"
              />
            </div>
            <p>请在活动现场向工作人员出示此二维码。</p>
          </template>

          <template v-else>
            <h2>凭证不可用</h2>
            <p>当前报名状态不是报名成功，二维码凭证暂不可用。</p>
          </template>
        </aside>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import {
  getCheckInStatusApi,
  getRegistrationDetailApi,
  getRegistrationQrCodeApi,
} from '@/api/registration'
import EmptyState from '@/components/EmptyState.vue'
import { REGISTRATION_STATUS, type MyCheckInStatus, type RegistrationDetail } from '@/types/registration'
import { formatDateTime, formatDateTimeRange, registrationStatusType } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const qrLoading = ref(false)
const registration = ref<RegistrationDetail | null>(null)
const checkInStatus = ref<MyCheckInStatus | null>(null)
const qrImageUrl = ref('')

function revokeQrImageUrl(): void {
  if (qrImageUrl.value) {
    URL.revokeObjectURL(qrImageUrl.value)
    qrImageUrl.value = ''
  }
}

async function loadQrCode(registrationId: string): Promise<void> {
  if (!registration.value || registration.value.registrationStatus !== REGISTRATION_STATUS.REGISTERED) {
    revokeQrImageUrl()
    return
  }

  qrLoading.value = true
  try {
    const blob = await getRegistrationQrCodeApi(registrationId)
    revokeQrImageUrl()
    qrImageUrl.value = URL.createObjectURL(blob)
  } catch {
    ElMessage.error('二维码加载失败')
  } finally {
    qrLoading.value = false
  }
}

async function loadDetail(): Promise<void> {
  const registrationId = String(route.params.id)
  loading.value = true
  try {
    const [detailResponse, checkInResponse] = await Promise.all([
      getRegistrationDetailApi(registrationId),
      getCheckInStatusApi(registrationId),
    ])
    registration.value = detailResponse.data
    checkInStatus.value = checkInResponse.data
    await loadQrCode(registrationId)
  } catch {
    registration.value = null
    checkInStatus.value = null
    revokeQrImageUrl()
  } finally {
    loading.value = false
  }
}

onMounted(loadDetail)
onBeforeUnmount(revokeQrImageUrl)
</script>
