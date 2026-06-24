<template>
  <section class="page-section">
    <div class="page-heading">
      <div>
        <h1>活动广场</h1>
        <p>按关键词和分类筛选校园活动。</p>
      </div>
    </div>

    <div class="filter-bar">
      <el-input
        v-model="query.keyword"
        clearable
        placeholder="搜索活动标题、简介关键词"
        @keyup.enter="search"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-select v-model="query.categoryId" clearable placeholder="全部分类">
        <el-option
          v-for="category in categories"
          :key="category.id"
          :label="category.categoryName"
          :value="category.id"
        />
      </el-select>
      <el-button type="primary" @click="search">搜索</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div v-if="loading" class="activity-grid">
      <el-skeleton v-for="item in 6" :key="item" animated class="skeleton-card" />
    </div>

    <EmptyState
      v-else-if="activities.length === 0"
      title="没有找到活动"
      description="换个关键词或分类再试试。"
    />

    <div v-else class="activity-grid">
      <ActivityCard v-for="activity in activities" :key="activity.id" :activity="activity" />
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
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { onMounted, reactive, ref, watch } from 'vue'

import { getActivitiesApi, getCategoriesApi } from '@/api/activity'
import ActivityCard from '@/components/ActivityCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import type { ActivityCategory, ActivityListItem } from '@/types/activity'

const loading = ref(false)
const activities = ref<ActivityListItem[]>([])
const categories = ref<ActivityCategory[]>([])

const query = reactive<{
  keyword: string
  categoryId?: number
}>({
  keyword: '',
  categoryId: undefined,
})

const page = reactive({
  total: 0,
  pageNum: 1,
  pageSize: 10,
})

async function loadCategories(): Promise<void> {
  try {
    const response = await getCategoriesApi()
    categories.value = response.data
  } catch {
    ElMessage.error('活动分类加载失败')
  }
}

async function loadActivities(): Promise<void> {
  loading.value = true
  try {
    const response = await getActivitiesApi({
      keyword: query.keyword || undefined,
      categoryId: query.categoryId,
      pageNum: page.pageNum,
      pageSize: page.pageSize,
    })
    activities.value = response.data.records
    page.total = response.data.total
    page.pageNum = response.data.pageNum
    page.pageSize = response.data.pageSize
  } catch {
    activities.value = []
  } finally {
    loading.value = false
  }
}

function search(): void {
  page.pageNum = 1
  loadActivities()
}

function reset(): void {
  query.keyword = ''
  query.categoryId = undefined
  page.pageNum = 1
  loadActivities()
}

function handleSizeChange(): void {
  page.pageNum = 1
  loadActivities()
}

watch(
  () => query.categoryId,
  () => search(),
)

onMounted(() => {
  loadCategories()
  loadActivities()
})
</script>
