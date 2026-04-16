<template>
  <section>
    <header class="page-header">
      <h2>官网管理</h2>
      <p>上传并发布最新安装包，官网会自动读取最新版本下载链接</p>
    </header>

    <p v-if="error" class="error-text">{{ error }}</p>
    <p v-if="success" class="success-text">{{ success }}</p>

    <div class="platform-switch">
      <button
        v-for="p in platforms"
        :key="p"
        class="btn"
        :class="selectedPlatform === p ? 'btn-primary' : 'btn-light'"
        type="button"
        @click="switchPlatform(p)"
      >
        {{ platformLabel(p) }}
      </button>
    </div>

    <div class="panel-grid website-grid">
      <article class="chart-card">
        <div class="card-head">
          <h3>当前最新 {{ platformLabel(selectedPlatform) }} 版本</h3>
          <span v-if="latest">已发布</span>
          <span v-else>暂无</span>
        </div>
        <div v-if="latest" class="latest-box">
          <p><strong>版本：</strong>{{ latest.version }} <span v-if="latest.buildNumber">({{ latest.buildNumber }})</span></p>
          <p><strong>文件：</strong>{{ latest.fileName }}</p>
          <p><strong>大小：</strong>{{ formatSize(latest.fileSize) }}</p>
          <p><strong>发布时间：</strong>{{ latest.publishedAt }}</p>
          <p><strong>下载地址：</strong><a :href="downloadUrl(latest.downloadPath)" target="_blank" rel="noreferrer">{{ downloadUrl(latest.downloadPath) }}</a></p>
          <p v-if="latest.changelog"><strong>更新说明：</strong>{{ latest.changelog }}</p>
        </div>
        <div v-else class="latest-empty">还没有发布 {{ platformLabel(selectedPlatform) }} 安装包</div>
      </article>

      <article class="chart-card">
        <div class="card-head">
          <h3>发布新安装包</h3>
          <span>仅管理员可操作</span>
        </div>
        <form class="upload-form" @submit.prevent="submit">
          <label>
            版本号
            <input v-model.trim="form.version" class="search-input full" placeholder="例如 1.0.8" required />
          </label>
          <label>
            构建号
            <input v-model.trim="form.buildNumber" class="search-input full" placeholder="例如 20260415" />
          </label>
          <label>
            更新说明
            <textarea v-model.trim="form.changelog" class="search-input full textarea" placeholder="本次更新内容" />
          </label>
          <label>
            安装包文件
            <input type="file" @change="onFileChange" required />
          </label>
          <button class="btn btn-primary" type="submit" :disabled="uploading">
            {{ uploading ? '发布中...' : `上传并发布 ${platformLabel(selectedPlatform)} 版本` }}
          </button>
        </form>
      </article>
    </div>

    <article class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>平台</th>
            <th>版本</th>
            <th>构建号</th>
            <th>文件</th>
            <th>大小</th>
            <th>发布时间</th>
            <th>状态</th>
            <th>下载</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in items" :key="item.id">
            <td>{{ platformLabel(item.platform) }}</td>
            <td>{{ item.version }}</td>
            <td>{{ item.buildNumber || '-' }}</td>
            <td>{{ item.fileName }}</td>
            <td>{{ formatSize(item.fileSize) }}</td>
            <td>{{ item.publishedAt }}</td>
            <td>
              <span class="status-pill" :class="item.isLatest ? 'status-online' : 'status-offline'">
                {{ item.isLatest ? '最新' : '历史' }}
              </span>
            </td>
            <td><a :href="downloadUrl(item.downloadPath)" target="_blank" rel="noreferrer">下载</a></td>
          </tr>
          <tr v-if="items.length === 0">
            <td colspan="8">暂无记录</td>
          </tr>
        </tbody>
      </table>
    </article>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { fullDownloadUrl, getWebsiteLatest, getWebsitePackages, uploadWebsitePackage } from '../services/admin'

const platforms = ['macos', 'windows']
const selectedPlatform = ref('macos')
const latest = ref(null)
const items = ref([])
const error = ref('')
const success = ref('')
const uploading = ref(false)
const selectedFile = ref(null)

const form = ref({
  version: '',
  buildNumber: '',
  changelog: '',
})

function platformLabel(platform = '') {
  if (platform === 'windows') return 'Windows'
  if (platform === 'macos') return 'macOS'
  return platform || '-'
}

function formatSize(size = 0) {
  const n = Number(size)
  if (!Number.isFinite(n) || n <= 0) return '-'
  if (n < 1024) return `${n} B`
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`
  return `${(n / (1024 * 1024)).toFixed(1)} MB`
}

function onFileChange(e) {
  const file = e.target.files?.[0]
  selectedFile.value = file || null
}

function downloadUrl(path) {
  return fullDownloadUrl(path || '')
}

async function load() {
  error.value = ''
  const [latestResp, listResp] = await Promise.all([
    getWebsiteLatest(selectedPlatform.value),
    getWebsitePackages(selectedPlatform.value),
  ])
  latest.value = latestResp?.item || null
  items.value = listResp?.items || []
}

async function switchPlatform(platform) {
  if (selectedPlatform.value === platform) return
  selectedPlatform.value = platform
  success.value = ''
  selectedFile.value = null
  await load()
}

async function submit() {
  error.value = ''
  success.value = ''

  if (!form.value.version) {
    error.value = '请填写版本号'
    return
  }
  if (!selectedFile.value) {
    error.value = '请选择安装包文件'
    return
  }

  uploading.value = true
  try {
    await uploadWebsitePackage({
      platform: selectedPlatform.value,
      version: form.value.version,
      buildNumber: form.value.buildNumber,
      changelog: form.value.changelog,
      file: selectedFile.value,
    })
    success.value = `发布成功，官网 ${platformLabel(selectedPlatform.value)} 下载链接已更新`
    form.value = { version: '', buildNumber: '', changelog: '' }
    selectedFile.value = null
    await load()
  } catch (e) {
    error.value = e.message || '发布失败'
  } finally {
    uploading.value = false
  }
}

onMounted(async () => {
  try {
    await load()
  } catch (e) {
    error.value = e.message || '加载失败'
  }
})
</script>

<style scoped>
.website-grid {
  grid-template-columns: 1fr 1fr;
}

.platform-switch {
  margin-top: 14px;
  display: flex;
  gap: 8px;
}

.latest-box p {
  margin: 8px 0;
  color: #334155;
}

.latest-empty {
  margin-top: 16px;
  color: #6b7280;
}

.upload-form {
  display: grid;
  gap: 12px;
  margin-top: 14px;
}

.upload-form label {
  display: grid;
  gap: 6px;
  font-size: 14px;
  color: #374151;
}

.full {
  width: 100%;
}

.textarea {
  min-height: 90px;
  resize: vertical;
}
</style>
