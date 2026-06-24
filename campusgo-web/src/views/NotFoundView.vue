<template>
  <section class="page-section">
    <EmptyState title="页面不存在" description="你访问的页面可能已移动或不存在。">
      <el-button type="primary" @click="router.push('/')">返回首页</el-button>
    </EmptyState>
  </section>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

import EmptyState from '@/components/EmptyState.vue'

const router = useRouter()
</script>
