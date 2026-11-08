import { createRouter, createWebHistory } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { guestOnly: true },
    },
    {
      path: '/sso/callback',
      name: 'sso-callback',
      component: () => import('@/views/SsoCallbackView.vue'),
      meta: { guestOnly: true },
    },
    {
      path: '/',
      component: () => import('@/layouts/AppShell.vue'),
      meta: { requiresAuth: true },
      children: [
        { path: 'users', name: 'users', component: () => import('@/views/UserManagementView.vue'), meta: { title: '用户管理', adminOnly: true } },
        {
          path: '',
          redirect: '/overview',
        },
        {
          path: 'overview',
          name: 'overview',
          component: () => import('@/views/OverviewView.vue'),
          meta: { title: '业务一览' },
        },
        {
          path: 'system-status',
          name: 'system-status',
          component: () => import('@/views/SystemStatusView.vue'),
          meta: { title: '系统状态' },
        },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const authStore = useAuthStore()

  if (to.meta.requiresAuth && !authStore.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (to.meta.adminOnly && (import.meta.env.VITE_USER_MANAGEMENT !== 'true' || !authStore.user?.roles?.includes('ADMIN'))) return { name: 'overview' }

  if (to.meta.guestOnly && authStore.isAuthenticated) {
    return { name: 'overview' }
  }

  return true
})

export default router
