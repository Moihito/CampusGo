<template>
  <section class="page-section">
    <div class="page-heading">
      <div>
        <h1>现场验票</h1>
        <p>{{ activity?.title || '扫码枪或文本输入二维码内容完成签到。' }}</p>
      </div>
      <el-button @click="router.push(`/manage/activities/${activityId}`)">返回活动详情</el-button>
    </div>

    <div class="checkin-stats">
      <div>
        <span>已签到</span>
        <strong>{{ activity?.checkInCount || 0 }}</strong>
      </div>
      <div>
        <span>报名人数</span>
        <strong>{{ activity?.registrationCount || 0 }}</strong>
      </div>
      <div>
        <span>签到率</span>
        <strong>{{ checkInRate }}</strong>
      </div>
    </div>

    <div class="checkin-layout">
      <section class="checkin-panel">
        <h2>扫码签到</h2>
        <p>请将扫码枪光标保持在输入框中，扫码后按回车自动提交。本阶段不接入摄像头扫码。</p>
        <el-input
          ref="scanInputRef"
          v-model.trim="scanText"
          class="scan-input"
          clearable
          placeholder="扫码枪输入或粘贴二维码内容"
          :disabled="scanLoading"
          @keyup.enter="submitScan"
        />
        <el-button class="full-button" type="primary" :loading="scanLoading" @click="submitScan">
          提交扫码签到
        </el-button>

        <div v-if="lastResult" class="checkin-result">
          <el-tag type="success">{{ lastResult.message || '签到成功' }}</el-tag>
          <span>学生：{{ lastResult.attendeeName }}</span>
          <span>学号：{{ lastResult.studentNo }}</span>
          <span>报名编号：{{ lastResult.registrationNo }}</span>
          <span>签到时间：{{ formatDateTime(lastResult.checkInTime) }}</span>
          <span>签到方式：{{ lastResult.checkInTypeText }}</span>
        </div>
      </section>

      <section class="checkin-panel">
        <h2>手动签到</h2>
        <p>后端当前支持通过报名记录 ID 手动签到，请勿输入报名编号。</p>
        <el-form label-position="top">
          <el-form-item label="报名记录 ID">
            <el-input-number v-model="manualForm.registrationId" :min="1" :step="1" controls-position="right" />
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model.trim="manualForm.remark" maxlength="255" show-word-limit type="textarea" :rows="3" />
          </el-form-item>
          <el-button class="full-button" type="primary" :loading="manualLoading" @click="submitManual">
            手动签到
          </el-button>
        </el-form>
      </section>
    </div>

    <section class="records-section">
      <div class="section-title">
        <div>
          <h2>签到记录</h2>
          <p>按关键词和签到方式筛选现场记录。</p>
        </div>
      </div>

      <div class="filter-bar records-filter">
        <el-input v-model="query.keyword" clearable placeholder="姓名、学号或报名编号" @keyup.enter="search">
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-select v-model="query.checkInType" clearable placeholder="全部方式">
          <el-option
            v-for="option in CHECK_IN_TYPE_OPTIONS"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
        <el-button type="primary" @click="search">搜索</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table v-loading="recordsLoading" :data="records" class="records-table">
        <el-table-column prop="attendeeName" label="学生姓名" min-width="120" />
        <el-table-column prop="studentNo" label="学号" min-width="120" />
        <el-table-column prop="registrationNo" label="报名编号" min-width="180" />
        <el-table-column prop="checkInTypeText" label="签到方式" min-width="110" />
        <el-table-column label="签到时间" min-width="170">
          <template #default="{ row }">
            {{ formatDateTime(row.checkInTime) }}
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" min-width="120" />
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
      </el-table>

      <div v-if="page.total > 0" class="pagination-row">
        <el-pagination
          v-model:current-page="page.pageNum"
          v-model:page-size="page.pageSize"
          :page-sizes="[10, 20, 30, 50]"
          :total="page.total"
          background
          layout="total, sizes, prev, pager, next"
          @current-change="loadRecords"
          @size-change="handleSizeChange"
        />
      </div>
    </section>
  </section>
</template>

<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { getCheckInRecordsApi, manualCheckInApi, scanCheckInApi } from '@/api/checkin'
import { getMyActivityDetailApi } from '@/api/manageActivity'
import { CHECK_IN_TYPE_OPTIONS, type CheckInRecord, type CheckInResult } from '@/types/checkin'
import type { MyActivityDetail } from '@/types/manageActivity'
import { formatDateTime, percent } from '@/utils/format'

interface FocusableInput {
  focus: () => void
}

const route = useRoute()
const router = useRouter()

const activityId = computed(() => String(route.params.id))
const scanInputRef = ref<FocusableInput>()
const activity = ref<MyActivityDetail | null>(null)
const scanText = ref('')
const scanLoading = ref(false)
const manualLoading = ref(false)
const recordsLoading = ref(false)
const lastResult = ref<CheckInResult | null>(null)
const records = ref<CheckInRecord[]>([])

const manualForm = reactive<{
  registrationId?: number
  remark: string
}>({
  registrationId: undefined,
  remark: '',
})

const query = reactive<{
  keyword: string
  checkInType?: number
}>({
  keyword: '',
  checkInType: undefined,
})

const page = reactive({
  total: 0,
  pageNum: 1,
  pageSize: 10,
})

const checkInRate = computed(() => {
  const registered = activity.value?.registrationCount || 0
  if (registered === 0) {
    return '0%'
  }
  return percent((activity.value?.checkInCount || 0) / registered)
})

function focusScanInput(): void {
  nextTick(() => scanInputRef.value?.focus())
}

async function refreshAll(): Promise<void> {
  await Promise.all([loadActivity(), loadRecords()])
}

async function loadActivity(): Promise<void> {
  const response = await getMyActivityDetailApi(activityId.value)
  activity.value = response.data
}

async function loadRecords(): Promise<void> {
  recordsLoading.value = true
  try {
    const response = await getCheckInRecordsApi(activityId.value, {
      keyword: query.keyword || undefined,
      checkInType: query.checkInType,
      pageNum: page.pageNum,
      pageSize: page.pageSize,
    })
    records.value = response.data.records
    page.total = response.data.total
    page.pageNum = response.data.pageNum
    page.pageSize = response.data.pageSize
  } finally {
    recordsLoading.value = false
  }
}

async function submitScan(): Promise<void> {
  const qrContent = scanText.value.trim()
  if (!qrContent) {
    ElMessage.warning('请先输入二维码内容')
    focusScanInput()
    return
  }

  scanLoading.value = true
  try {
    const response = await scanCheckInApi(activityId.value, { qrContent })
    lastResult.value = response.data
    ElMessage.success(response.data.message || '签到成功')
    await refreshAll()
  } finally {
    scanText.value = ''
    scanLoading.value = false
    focusScanInput()
  }
}

async function submitManual(): Promise<void> {
  if (!manualForm.registrationId) {
    ElMessage.warning('请填写报名记录 ID')
    return
  }

  try {
    await ElMessageBox.confirm(`确认对报名记录 ID ${manualForm.registrationId} 手动签到吗？`, '手动签到', {
      confirmButtonText: '确认签到',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }

  manualLoading.value = true
  try {
    const response = await manualCheckInApi(activityId.value, {
      registrationId: manualForm.registrationId,
      remark: manualForm.remark || undefined,
    })
    lastResult.value = response.data
    ElMessage.success(response.data.message || '签到成功')
    manualForm.registrationId = undefined
    manualForm.remark = ''
    await refreshAll()
  } finally {
    manualLoading.value = false
    focusScanInput()
  }
}

function search(): void {
  page.pageNum = 1
  loadRecords()
}

function reset(): void {
  query.keyword = ''
  query.checkInType = undefined
  page.pageNum = 1
  loadRecords()
}

function handleSizeChange(): void {
  page.pageNum = 1
  loadRecords()
}

onMounted(async () => {
  await refreshAll()
  focusScanInput()
})
</script>
