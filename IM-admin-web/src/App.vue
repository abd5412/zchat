<template>
  <RouterView v-if="isLoginPage" />

  <div v-else class="layout">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-icon">
          <img :src="projectIcon" alt="ZChat" class="brand-icon-image" />
        </span>
        <div>
          <h1>管理后台</h1>
          <p>Realtime Console</p>
        </div>
      </div>

      <nav class="nav">
        <RouterLink to="/dashboard" class="nav-item">首页统计</RouterLink>
        <RouterLink to="/users" class="nav-item">用户管理</RouterLink>
        <RouterLink to="/website" class="nav-item">官网管理</RouterLink>
        <button class="nav-item nav-logout" type="button" @click="handleLogout">
          退出登录
        </button>
      </nav>
    </aside>

    <main class="content">
      <header class="topbar">
        <span>{{ adminName }}</span>
      </header>
      <RouterView />
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { ElMessageBox } from 'element-plus'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import projectIcon from '../../IM-web/public/im-icon.png'
import { getAdminProfile, logout } from './services/admin'

const route = useRoute()
const router = useRouter()

const isLoginPage = computed(() => route.path === '/login')
const adminName = computed(() => getAdminProfile()?.displayName || getAdminProfile()?.email || '管理员')

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确定要退出当前管理员账号吗？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
    logout()
    router.replace('/login')
  } catch {
    // User canceled the confirmation dialog.
  }
}
</script>
