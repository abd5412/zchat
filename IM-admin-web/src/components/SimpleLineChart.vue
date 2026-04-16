<template>
  <div class="chart-card">
    <div class="card-head">
      <h3>在线人数趋势</h3>
      <span>今日</span>
    </div>

    <svg viewBox="0 0 620 210" class="line-chart" preserveAspectRatio="none">
      <polyline :points="points" fill="none" stroke="#0ea5e9" stroke-width="4" stroke-linecap="round" />
      <g v-for="(item, index) in trend" :key="item.hour">
        <circle :cx="x(index)" :cy="y(item.online)" r="5" fill="#0ea5e9" />
      </g>
    </svg>

    <div class="x-axis">
      <span v-for="item in trend" :key="item.hour">{{ item.hour }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  trend: {
    type: Array,
    required: true,
  },
})

const min = computed(() => Math.min(...props.trend.map((i) => i.online)))
const max = computed(() => Math.max(...props.trend.map((i) => i.online)))

const x = (index) => 40 + index * 90
const y = (value) => 180 - ((value - min.value) / (max.value - min.value || 1)) * 120

const points = computed(() => props.trend.map((item, index) => `${x(index)},${y(item.online)}`).join(' '))
</script>
