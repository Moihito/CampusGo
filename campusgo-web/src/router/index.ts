import type { RouteRecordRaw } from 'vue-router'
import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'

import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: () => import('@/layouts/DefaultLayout.vue'),
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/views/HomeView.vue'),
      },
      {
        path: 'activities',
        name: 'activities',
        component: () => import('@/views/ActivityListView.vue'),
      },
      {
        path: 'activities/:id',
        name: 'activity-detail',
        component: () => import('@/views/ActivityDetailView.vue'),
        props: true,
      },
      {
        path: 'registrations/my',
        name: 'my-registrations',
        component: () => import('@/views/MyRegistrationsView.vue'),
        meta: { requiresAuth: true },
      },
      {
        path: 'registrations/:id',
        name: 'registration-detail',
        component: () => import('@/views/RegistrationDetailView.vue'),
        props: true,
        meta: { requiresAuth: true },
      },
      {
        path: 'manage/activities',
        name: 'manage-activities',
        component: () => import('@/views/manage/ManageActivitiesView.vue'),
        meta: { requiresAuth: true, roles: ['ORGANIZER', 'ADMIN'] },
      },
      {
        path: 'manage/activities/create',
        name: 'manage-activity-create',
        component: () => import('@/views/manage/ActivityFormView.vue'),
        meta: { requiresAuth: true, roles: ['ORGANIZER', 'ADMIN'] },
      },
      {
        path: 'manage/activities/:id/edit',
        name: 'manage-activity-edit',
        component: () => import('@/views/manage/ActivityFormView.vue'),
        props: true,
        meta: { requiresAuth: true, roles: ['ORGANIZER', 'ADMIN'] },
      },
      {
        path: 'manage/activities/:id',
        name: 'manage-activity-detail',
        component: () => import('@/views/manage/ManageActivityDetailView.vue'),
        props: true,
        meta: { requiresAuth: true, roles: ['ORGANIZER', 'ADMIN'] },
      },
      {
        path: 'manage/activities/:id/check-ins',
        name: 'manage-activity-check-ins',
        component: () => import('@/views/manage/CheckInView.vue'),
        props: true,
        meta: { requiresAuth: true, roles: ['ORGANIZER', 'ADMIN'] },
      },
      {
        path: 'manage/activities/:id/statistics',
        name: 'manage-activity-statistics',
        component: () => import('@/views/manage/ActivityStatisticsView.vue'),
        props: true,
        meta: { requiresAuth: true, roles: ['ORGANIZER', 'ADMIN'] },
      },
      {
        path: 'admin/dashboard',
        name: 'admin-dashboard',
        component: () => import('@/views/admin/AdminDashboardView.vue'),
        meta: { requiresAuth: true, roles: ['ADMIN'] },
      },
      {
        path: 'login',
        name: 'login',
        component: () => import('@/views/LoginView.vue'),
        meta: { guestOnly: true },
      },
      {
        path: 'register',
        name: 'register',
        component: () => import('@/views/RegisterView.vue'),
        meta: { guestOnly: true },
      },
      {
        path: '404',
        name: 'not-found',
        component: () => import('@/views/NotFoundView.vue'),
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/404',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach(async (to) => {
  const userStore = useUserStore()
  await userStore.restoreLoginState()

  if (to.meta.guestOnly && userStore.isLoggedIn) {
    return { path: '/' }
  }

  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    return {
      path: '/login',
      query: { redirect: to.fullPath },
    }
  }

  const roles = to.meta.roles as string[] | undefined
  if (roles?.length && !userStore.hasAnyRole(roles)) {
    ElMessage.error('暂无权限访问该功能')
    return { path: '/' }
  }

  return true
})

export default router
