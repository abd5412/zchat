<template>
  <section>
    <header class="page-header">
      <h2>ZChat 运营看板</h2>
      <p>在线人数与业务统计总览</p>
    </header>

    <p v-if="error" class="error-text">{{ error }}</p>

    <div class="stats-grid">
      <article class="stat-card">
        <p>当前在线人数</p>
        <h3>{{ stats.onlineUsers ?? '-' }}</h3>
      </article>
      <article class="stat-card">
        <p>今日峰值在线</p>
        <h3>{{ stats.peakOnlineUsers ?? '-' }}</h3>
      </article>
      <article class="stat-card">
        <p>今日消息量</p>
        <h3>{{ stats.dailyMessages ?? '-' }}</h3>
      </article>
      <article class="stat-card">
        <p>今日新增用户</p>
        <h3>{{ stats.newUsersToday ?? '-' }}</h3>
      </article>
    </div>

    <div class="panel-grid">
      <SimpleLineChart :trend="trend" />

      <article class="chart-card">
        <div class="card-head">
          <h3>在线来源占比</h3>
          <span>实时</span>
        </div>
        <div class="bar-list">
          <div v-for="item in sourceStats" :key="item.name" class="bar-item">
            <div class="bar-title">
              <span>{{ item.name }}</span>
              <span>{{ item.percent }}%</span>
            </div>
            <div class="bar-track">
              <div class="bar-fill" :style="{ width: `${item.percent}%` }" />
            </div>
          </div>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import SimpleLineChart from '../components/SimpleLineChart.vue'
import { getDashboard } from '../services/admin'

const stats = ref({})
const trend = ref([])
const sourceStats = ref([])
const error = ref('')

onMounted(async () => {
  try {
    const data = await getDashboard()
    stats.value = data || {}
    trend.value = data?.trend || []
    sourceStats.value = data?.sourceStats || []
  } catch (e) {
    error.value = e.message || '加载看板失败'
  }
})
</script>
