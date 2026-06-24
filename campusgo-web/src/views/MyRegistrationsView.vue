<template>
  <section class="page-section">
    <div class="page-heading">
      <div>
        <h1>我的报名</h1>
        <p>查看已报名、已取消和其他报名状态记录。</p>
      </div>
    </div>

    <div class="filter-bar registration-filter">
      <el-input
        v-model="query.keyword"
        clearable
        placeholder="搜索活动标题"
        @keyup.enter="search"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-select v-model="query.status" clearable placeholder="全部状态">
        <el-option label="报名成功" :value="REGISTRATION_STATUS.REGISTERED" />
        <el-option label="已取消" :value="REGISTRATION_STATUS.CANCELLED" />
        <el-option label="候补中" :value="REGISTRATION_STATUS.WAITLISTED" />
        <el-option label="已失效" :value="REGISTRATION_STATUS.INVALID" />
      </el-select>
      <el-button type="primary" @click="search">搜索</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div v-if="loading" class="registration-list">
      <el-skeleton v-for="item in 3" :key="item" animated class="registration-card" />
    </div>

    <EmptyState
      v-else-if="registrations.length === 0"
      title="暂无报名记录"
      description="报名活动后，会在这里看到凭证和状态。"
    >
      <el-button type="primary" @click="router.push('/activities')">去活动广场</el-button>
    </EmptyState>

    <div v-else class="registration-list">
      <article v-for="item in registrations" :key="item.id" class="registration-card">
        <div class="registration-card-main">
          <div class="registration-card-title">
            <h2>{{ item.activityTitle }}</h2>
            <el-tag :type="registrationStatusType(item.registrationStatus)">
              {{ item.registrationStatusText }}
            </el-tag>
          </div>
          <div class="registration-meta-grid">
            <span>分类：{{ item.categoryName || '未分类' }}</span>
            <span>主办方：{{ item.organizerName }}</span>
            <span>地点：{{ item.location }}</span>
            <span>活动开始：{{ formatDateTime(item.activityStartTime) }}</span>
            <span>报名编号：{{ item.registrationNo }}</span>
            <span>报名时间：{{ formatDateTime(item.registrationTime) }}</span>
          </div>
        </div>

        <div class="registration-card-actions">
          <el-button @click="router.push(`/activities/${item.activityId}`)">查看活动</el-button>
          <el-button
            v-if="item.registrationStatus === REGISTRATION_STATUS.REGISTERED"
            type="primary"
            @click="router.push(`/registrations/${item.id}`)"
          >
            查看凭证
          </el-button>
          <el-button
            v-if="item.registrationStatus === REGISTRATION_STATUS.REGISTERED && item.canCancel"
            :loading="cancelingId === item.id"
            @click="cancelItem(item)"
          >
            取消报名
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
        @current-change="loadRegistrations"
        @size-change="handleSizeChange"
      />
    </div>
  </section>
</template>

<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { cancelRegistrationApi, getMyRegistrationsApi } from '@/api/registration'
import EmptyState from '@/components/EmptyState.vue'
import { REGISTRATION_STATUS, type Registration } from '@/types/registration'
import { formatDateTime, registrationStatusType } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const cancelingId = ref<number | null>(null)
const registrations = ref<Registration[]>([])

const query = reactive<{
  status?: number
  keyword: string
}>({
  status: undefined,
  keyword: '',
})

const page = reactive({
  total: 0,
  pageNum: 1,
  pageSize: 10,
})

async function loadRegistrations(): Promise<void> {
  loading.value = true
  try {
    const response = await getMyRegistrationsApi({
      status: query.status,
      keyword: query.keyword || undefined,
      pageNum: page.pageNum,
      pageSize: page.pageSize,
    })
    registrations.value = response.data.records
    page.total = response.data.total
    page.pageNum = response.data.pageNum
    page.pageSize = response.data.pageSize
  } finally {
    loading.value = false
  }
}

function search(): void {
  page.pageNum = 1
  loadRegistrations()
}

function reset(): void {
  query.status = undefined
  query.keyword = ''
  page.pageNum = 1
  loadRegistrations()
}

function handleSizeChange(): void {
  page.pageNum = 1
  loadRegistrations()
}

async function cancelItem(item: Registration): Promise<void> {
  try {
    await ElMessageBox.confirm(`确定取消「${item.activityTitle}」的报名吗？`, '取消报名', {
      confirmButtonText: '确定取消',
      cancelButtonText: '再想想',
      type: 'warning',
    })
  } catch {
    return
  }

  cancelingId.value = item.id
  try {
    await cancelRegistrationApi(item.id, { reason: '用户在前端取消报名' })
    ElMessage.success('已取消报名')
    await loadRegistrations()
  } finally {
    cancelingId.value = null
  }
}

onMounted(loadRegistrations)
</script>
