<template>
  <header class="app-header">
    <div class="header-inner">
      <RouterLink class="brand" to="/">
        <span class="brand-mark">CG</span>
        <span>CampusGo</span>
      </RouterLink>

      <nav class="main-nav" aria-label="主导航">
        <RouterLink to="/">首页</RouterLink>
        <RouterLink to="/activities">活动广场</RouterLink>
        <RouterLink v-if="canManageActivities" to="/manage/activities">活动管理</RouterLink>
        <RouterLink v-if="canViewAdminDashboard" to="/admin/dashboard">平台概览</RouterLink>
      </nav>

      <div class="header-actions">
        <template v-if="userStore.isLoggedIn && userStore.currentUser">
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="user-trigger" type="button">
              <el-avatar :size="30">{{ displayName.slice(0, 1) }}</el-avatar>
              <span class="user-name">{{ displayName }}</span>
              <el-tag v-if="primaryRole" size="small" effect="plain">{{ roleText(primaryRole) }}</el-tag>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="registrations">我的报名</el-dropdown-item>
                <el-dropdown-item v-if="canManageActivities" command="manage">活动管理</el-dropdown-item>
                <el-dropdown-item v-if="canViewAdminDashboard" command="dashboard">平台概览</el-dropdown-item>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>

        <template v-else>
          <el-button text @click="goLogin">登录</el-button>
          <el-button type="primary" @click="router.push('/register')">注册</el-button>
        </template>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ArrowDown } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { computed } from 'vue'
import { useRouter } from 'vue-router'

import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const displayName = computed(() => userStore.currentUser?.realName || userStore.currentUser?.username || '用户')
const primaryRole = computed(() => userStore.currentUser?.roles[0] || '')
const canManageActivities = computed(() => userStore.hasAnyRole(['ORGANIZER', 'ADMIN']))
const canViewAdminDashboard = computed(() => userStore.hasRole('ADMIN'))

function roleText(role: string): string {
  const roleMap: Record<string, string> = {
    STUDENT: '学生',
    ORGANIZER: '主办方',
    ADMIN: '管理员',
  }
  return roleMap[role] || role
}

function goLogin(): void {
  router.push('/login')
}

function handleCommand(command: string): void {
  if (command === 'registrations') {
    router.push('/registrations/my')
    return
  }

  if (command === 'manage') {
    router.push('/manage/activities')
    return
  }

  if (command === 'dashboard') {
    router.push('/admin/dashboard')
    return
  }

  if (command === 'logout') {
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/')
    return
  }

  ElMessage.info('个人中心即将上线')
}
</script>
