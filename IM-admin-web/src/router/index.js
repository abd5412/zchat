import { createRouter, createWebHistory } from 'vue-router'
import { getAdminToken } from '../services/request'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { public: true },
  },
  {
    path: '/',
    redirect: '/dashboard',
  },
  {
    path: '/dashboard',
    name: 'dashboard',
    component: () => import('../views/DashboardView.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/users',
    name: 'users',
    component: () => import('../views/UsersView.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/website',
    name: 'website',
    component: () => import('../views/WebsiteManageView.vue'),
    meta: { requiresAuth: true },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const token = getAdminToken()
  if (to.meta.public) {
    if (token && to.path === '/login') {
      return '/dashboard'
    }
    return true
  }

  if (to.meta.requiresAuth && !token) {
    return '/login'
  }
  return true
})

export default router
