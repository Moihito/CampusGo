<template>
  <section class="page-section">
    <div class="page-heading">
      <div>
        <h1>{{ isEdit ? '编辑活动' : '创建活动' }}</h1>
        <p>{{ isEdit ? '仅草稿或审核驳回状态可编辑。' : '先保存为草稿，再提交审核。' }}</p>
      </div>
      <el-button @click="goBack">返回</el-button>
    </div>

    <el-skeleton v-if="loading" animated :rows="10" />

    <div v-else class="form-shell">
      <el-alert
        v-if="detail?.auditRemark"
        class="form-alert"
        type="warning"
        show-icon
        :closable="false"
        :title="`审核意见：${detail.auditRemark}`"
      />

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-grid">
          <el-form-item label="活动标题" prop="title">
            <el-input v-model.trim="form.title" maxlength="150" show-word-limit />
          </el-form-item>
          <el-form-item label="活动分类" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="请选择分类" filterable>
              <el-option
                v-for="category in categories"
                :key="category.id"
                :label="category.categoryName"
                :value="category.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="主办方名称" prop="organizerName">
            <el-input v-model.trim="form.organizerName" maxlength="100" />
          </el-form-item>
          <el-form-item label="活动地点" prop="location">
            <el-input v-model.trim="form.location" maxlength="200" show-word-limit />
          </el-form-item>
          <el-form-item label="报名开始时间" prop="registrationStartTime">
            <el-date-picker
              v-model="form.registrationStartTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="请选择报名开始时间"
            />
          </el-form-item>
          <el-form-item label="报名截止时间" prop="registrationEndTime">
            <el-date-picker
              v-model="form.registrationEndTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="请选择报名截止时间"
            />
          </el-form-item>
          <el-form-item label="活动开始时间" prop="activityStartTime">
            <el-date-picker
              v-model="form.activityStartTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="请选择活动开始时间"
            />
          </el-form-item>
          <el-form-item label="活动结束时间" prop="activityEndTime">
            <el-date-picker
              v-model="form.activityEndTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="请选择活动结束时间"
            />
          </el-form-item>
          <el-form-item label="人数上限" prop="maxParticipants">
            <el-input-number v-model="form.maxParticipants" :min="0" :step="10" controls-position="right" />
          </el-form-item>
          <el-form-item label="封面图片 URL" prop="coverImage">
            <el-input v-model.trim="form.coverImage" maxlength="255" placeholder="可留空" />
          </el-form-item>
        </div>

        <el-form-item label="活动简介" prop="summary">
          <el-input v-model.trim="form.summary" maxlength="300" show-word-limit type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="活动详情" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="8" />
        </el-form-item>

        <div class="form-actions">
          <el-button @click="goBack">取消</el-button>
          <el-button type="primary" :loading="saving" @click="submitForm">
            {{ isEdit ? '保存修改' : '保存草稿' }}
          </el-button>
        </div>
      </el-form>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { getCategoriesApi } from '@/api/activity'
import { createActivityDraftApi, getMyActivityDetailApi, updateActivityApi } from '@/api/manageActivity'
import type { ActivityCategory } from '@/types/activity'
import type { ActivityFormPayload, MyActivityDetail } from '@/types/manageActivity'

const router = useRouter()
const route = useRoute()

const formRef = ref<FormInstance>()
const loading = ref(false)
const saving = ref(false)
const categories = ref<ActivityCategory[]>([])
const detail = ref<MyActivityDetail | null>(null)

const isEdit = computed(() => Boolean(route.params.id))
const activityId = computed(() => String(route.params.id || ''))

const form = reactive<ActivityFormPayload>({
  title: '',
  summary: '',
  content: '',
  coverImage: '',
  categoryId: null,
  organizerName: '',
  location: '',
  registrationStartTime: '',
  registrationEndTime: '',
  activityStartTime: '',
  activityEndTime: '',
  maxParticipants: 0,
})

const requiredMessage = '请填写完整信息'

const rules: FormRules<ActivityFormPayload> = {
  title: [{ required: true, message: '请输入活动标题', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择活动分类', trigger: 'change' }],
  location: [{ required: true, message: '请输入活动地点', trigger: 'blur' }],
  registrationStartTime: [{ required: true, message: requiredMessage, trigger: 'change' }],
  registrationEndTime: [{ required: true, message: requiredMessage, trigger: 'change' }],
  activityStartTime: [{ required: true, message: requiredMessage, trigger: 'change' }],
  activityEndTime: [{ required: true, message: requiredMessage, trigger: 'change' }],
  maxParticipants: [{ required: true, message: '请输入人数上限', trigger: 'change' }],
}

function fillForm(activity: MyActivityDetail): void {
  form.title = activity.title
  form.summary = activity.summary || ''
  form.content = activity.content || ''
  form.coverImage = activity.coverImage || ''
  form.categoryId = activity.categoryId
  form.organizerName = activity.organizerName || ''
  form.location = activity.location
  form.registrationStartTime = activity.registrationStartTime
  form.registrationEndTime = activity.registrationEndTime
  form.activityStartTime = activity.activityStartTime
  form.activityEndTime = activity.activityEndTime
  form.maxParticipants = activity.maxParticipants
}

function validateTimeRange(): boolean {
  const registrationStart = Date.parse(form.registrationStartTime)
  const registrationEnd = Date.parse(form.registrationEndTime)
  const activityStart = Date.parse(form.activityStartTime)
  const activityEnd = Date.parse(form.activityEndTime)

  if (!(registrationStart < registrationEnd && registrationEnd <= activityStart && activityStart < activityEnd)) {
    ElMessage.error('时间需满足：报名开始 < 报名截止 <= 活动开始 < 活动结束')
    return false
  }

  return true
}

function payload(): ActivityFormPayload {
  return {
    title: form.title,
    summary: form.summary || undefined,
    content: form.content || undefined,
    coverImage: form.coverImage || undefined,
    categoryId: form.categoryId,
    organizerName: form.organizerName || undefined,
    location: form.location,
    registrationStartTime: form.registrationStartTime,
    registrationEndTime: form.registrationEndTime,
    activityStartTime: form.activityStartTime,
    activityEndTime: form.activityEndTime,
    maxParticipants: form.maxParticipants,
  }
}

function goBack(): void {
  if (isEdit.value) {
    router.push(`/manage/activities/${activityId.value}`)
    return
  }
  router.push('/manage/activities')
}

async function submitForm(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid || !validateTimeRange()) {
    return
  }

  saving.value = true
  try {
    const response = isEdit.value
      ? await updateActivityApi(activityId.value, payload())
      : await createActivityDraftApi(payload())
    ElMessage.success(isEdit.value ? '活动已保存' : '草稿已创建')
    router.push(`/manage/activities/${response.data.id}`)
  } finally {
    saving.value = false
  }
}

async function loadCategories(): Promise<void> {
  const response = await getCategoriesApi()
  categories.value = response.data
}

async function loadDetail(): Promise<void> {
  if (!isEdit.value) {
    return
  }
  const response = await getMyActivityDetailApi(activityId.value)
  detail.value = response.data
  fillForm(response.data)
}

onMounted(async () => {
  loading.value = true
  try {
    await Promise.all([loadCategories(), loadDetail()])
  } finally {
    loading.value = false
  }
})
</script>
