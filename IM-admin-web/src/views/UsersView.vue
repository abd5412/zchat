<template>
  <section>
    <header class="page-header users-head">
      <div>
        <h2>用户管理</h2>
        <p>查询与管理 ZChat 用户状态</p>
      </div>
      <input
        v-model.trim="keyword"
        class="search-input"
        placeholder="输入昵称 / 手机号 / 邮箱 / 用户ID"
        @keyup.enter="loadUsers"
      />
    </header>

    <p v-if="error" class="error-text">{{ error }}</p>

    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>用户ID</th>
            <th>昵称</th>
            <th>邮箱</th>
            <th>手机号</th>
            <th>角色</th>
            <th>状态</th>
            <th>最后活跃</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="user in users" :key="user.id">
            <td>{{ user.id }}</td>
            <td>{{ user.name || '-' }}</td>
            <td>{{ user.email || '-' }}</td>
            <td>{{ user.mobile || '-' }}</td>
            <td>{{ user.role }}</td>
            <td>
              <span :class="['status-pill', `status-${statusClass(user.status)}`]">{{ user.status }}</span>
            </td>
            <td>{{ user.lastActiveAt || '-' }}</td>
            <td class="action-cell">
              <button type="button" class="btn btn-light" @click="viewUser(user)">详情</button>
              <button
                v-if="user.statusCode === 1"
                type="button"
                class="btn btn-danger"
                @click="changeStatus(user, 0)"
              >
                封禁
              </button>
              <button v-else type="button" class="btn btn-success" @click="changeStatus(user, 1)">解封</button>
              <button
                v-if="!user.isAdmin"
                type="button"
                class="btn btn-primary"
                @click="changeAdmin(user, true)"
              >
                设为管理员
              </button>
              <button
                v-else
                type="button"
                class="btn btn-light"
                @click="changeAdmin(user, false)"
              >
                取消管理员
              </button>
            </td>
          </tr>
          <tr v-if="!loading && users.length === 0">
            <td colspan="8">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { ElMessageBox } from 'element-plus'
import { getUsers, updateAdminRole, updateUserStatus } from '../services/admin'

const users = ref([])
const keyword = ref('')
const loading = ref(false)
const error = ref('')
let searchTimer = null

const statusClass = (status) => {
  if (status === '在线') return 'online'
  if (status === '封禁') return 'banned'
  return 'offline'
}

function viewUser(user) {
  const content = [
    `ID: ${user.id}`,
    `昵称: ${user.name || '-'}`,
    `邮箱: ${user.email || '-'}`,
    `状态: ${user.status}`,
    `角色: ${user.role}`,
  ].join('<br/>')

  ElMessageBox.alert(content, '用户信息', {
    confirmButtonText: '知道了',
    dangerouslyUseHTMLString: true,
  })
}

async function loadUsers() {
  loading.value = true
  error.value = ''
  try {
    const data = await getUsers(keyword.value)
    users.value = data?.items || []
  } catch (e) {
    error.value = e.message || '加载用户失败'
  } finally {
    loading.value = false
  }
}

async function changeStatus(user, status) {
  try {
    await updateUserStatus(user.id, status)
    await loadUsers()
  } catch (e) {
    error.value = e.message || '更新用户状态失败'
  }
}

async function changeAdmin(user, isAdmin) {
  try {
    await updateAdminRole(user.id, isAdmin, isAdmin ? 1 : undefined)
    await loadUsers()
  } catch (e) {
    error.value = e.message || '更新管理员角色失败'
  }
}

watch(keyword, () => {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
  searchTimer = setTimeout(() => {
    loadUsers()
  }, 350)
})

onMounted(loadUsers)
</script>
