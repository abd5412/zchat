<script setup>
import { ElMessage } from 'element-plus'

// 全局消息提示对象
window.$notify = {
  success: (msg) => ElMessage({ message: msg, type: 'success', duration: 3000 }),
  error: (msg) => ElMessage({ message: msg, type: 'error', duration: 4000 }),
  info: (msg) => ElMessage({ message: msg, type: 'info', duration: 3000 }),
  warning: (msg) => ElMessage({ message: msg, type: 'warning', duration: 3500 }),
}
</script>

<template>
  <RouterView />
</template>
