import { createRouter, createWebHistory } from 'vue-router'
import Login from '@/views/Login.vue'
import Dashboard from '@/views/Dashboard.vue'
import Friend from '@/views/Friend.vue'
import Group from '@/views/Group.vue'
import Profile from '@/views/Profile.vue'
import OfficialSite from '@/views/OfficialSite.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'official',
      component: OfficialSite,
      meta: { public: true },
    },
    {
      path: '/app',
      redirect: () => (localStorage.getItem('token') ? '/dashboard' : '/login'),
    },
    {
      path: '/login',
      name: 'login',
      component: Login,
      meta: { public: true },
    },
    {
      path: '/dashboard',
      name: 'dashboard',
      component: Dashboard,
    },
    {
      path: '/profile',
      name: 'profile',
      component: Profile,
    },
    {
      path: '/friends',
      name: 'friends',
      component: Friend,
    },
    {
      path: '/groups',
      name: 'groups',
      component: Group,
    },
  ],
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.path === '/login' && token) {
    next('/dashboard')
    return
  }
  if (!to.meta.public && !token) {
    next('/login')
    return
  }
  next()
})

export default router
