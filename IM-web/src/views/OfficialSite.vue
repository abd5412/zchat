<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { buildDownloadUrl, getLatestPackage } from '@/services/website'

const router = useRouter()
const latestMac = ref(null)
const latestWindows = ref(null)
const loading = ref(false)
const error = ref('')

const highlights = [
  {
    title: '轻盈沟通',
    text: '把单聊、群聊、已读回执和在线状态放在同一个体验里，让沟通更直接。',
  },
  {
    title: '桌面协同',
    text: '支持 Web 与桌面端同步使用，消息记录和团队节奏自然衔接。',
  },
  {
    title: '后台可控',
    text: '管理员可以查看运行概览、控制账号状态，并统一发布最新安装包。',
  },
]

const capabilityRows = [
  {
    title: '为团队沟通而设计',
    text: '从联系人、会话、群组到消息流转，首页先把最常用的能力清晰地展示出来。',
  },
  {
    title: '安装包随时可得',
    text: '桌面版本在首页直接可下载，减少成员找版本、传文件、重复确认的成本。',
  },
  {
    title: '体验保持克制',
    text: '页面信息不过载，交互也尽量简单，让用户一眼知道产品是什么、怎么开始使用。',
  },
]

const desktopReleases = computed(() => {
  return [
    {
      label: 'macOS 版',
      platform: 'mac',
      release: latestMac.value,
    },
    {
      label: 'Windows 版',
      platform: 'win',
      release: latestWindows.value,
    },
  ]
})

function formatSize(size = 0) {
  const n = Number(size)
  if (!Number.isFinite(n) || n <= 0) return '-'
  if (n < 1024) return `${n} B`
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`
  return `${(n / (1024 * 1024)).toFixed(1)} MB`
}

function goWebApp() {
  const token = localStorage.getItem('token')
  router.push(token ? '/dashboard' : '/login')
}

function goLogin() {
  router.push('/login')
}

async function loadReleases() {
  loading.value = true
  error.value = ''
  try {
    const [macRes, winRes] = await Promise.all([
      getLatestPackage('macos'),
      getLatestPackage('windows'),
    ])
    latestMac.value = macRes?.item || null
    latestWindows.value = winRes?.item || null
  } catch (e) {
    error.value = e.message || '版本信息加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(loadReleases)
</script>

<template>
  <div class="official-page">
    <header class="topbar">
      <div class="brand">
        <span class="brand-mark">
          <img class="brand-mark-image" src="/im-icon.png" alt="ZChat" />
        </span>
        <div>
          <strong>ZChat</strong>
          <p>团队即时沟通平台</p>
        </div>
      </div>

      <nav class="nav">
        <a href="#hero">首页</a>
        <a href="#downloads">下载</a>
        <a href="#features">功能</a>
        <a href="#scenes">场景</a>
      </nav>

      <div class="nav-actions">
        <button class="text-btn" @click="goLogin">登录</button>
        <button class="solid-btn" @click="goWebApp">打开应用</button>
      </div>
    </header>

    <main>
      <section id="hero" class="hero-section">
        <div class="hero-copy">
          <p class="eyebrow">连接团队的每一次沟通</p>
          <h1>像聊天一样自然，像协作一样高效。</h1>
          <p class="hero-text">
            ZChat 让消息、联系人、群组和后台管理保持在同一条工作流里，
            首页即可进入应用或下载桌面版本，开始方式更简单。
          </p>

          <div class="hero-actions">
            <button class="solid-btn large" @click="goWebApp">立即进入 Web 版</button>
            <a
              v-if="latestWindows"
              class="outline-btn large"
              :href="buildDownloadUrl(latestWindows.downloadPath)"
            >
              下载 Windows 版
            </a>
            <a
              v-else-if="latestMac"
              class="outline-btn large"
              :href="buildDownloadUrl(latestMac.downloadPath)"
            >
              下载 macOS 版
            </a>
            <button v-else class="muted-btn large" disabled>
              {{ loading ? '正在读取版本信息' : '桌面安装包即将上线' }}
            </button>
          </div>

          <div class="hero-notes">
            <span>消息同步</span>
            <span>在线状态</span>
            <span>后台管理</span>
            <span>安装包分发</span>
          </div>
          <p v-if="error" class="error-text">{{ error }}</p>
        </div>

        <div class="hero-visual">
          <div class="device-window main-window">
            <div class="window-bar">
              <span></span>
              <span></span>
              <span></span>
            </div>
            <div class="window-body">
              <aside class="window-sidebar">
                <div class="mini-profile">
                  <div class="mini-avatar">周</div>
                  <div>
                    <strong>产品团队</strong>
                    <p>实时在线</p>
                  </div>
                </div>
                <div class="mini-chat active">
                  <strong>项目推进群</strong>
                  <p>今晚发布前再确认一轮安装包</p>
                </div>
                <div class="mini-chat">
                  <strong>设计评审</strong>
                  <p>首页视觉已完成，待联调</p>
                </div>
                <div class="mini-chat">
                  <strong>运维通知</strong>
                  <p>服务运行稳定，峰值正常</p>
                </div>
              </aside>
              <div class="window-content">
                <div class="conversation-head">
                  <strong>项目推进群</strong>
                  <span>18 人在线</span>
                </div>
                <div class="chat-bubble incoming">
                  新首页已经上线测试环境，文案全部切换为中文。
                </div>
                <div class="chat-bubble incoming soft">
                  桌面端安装包也同步更新到下载区了。
                </div>
                <div class="chat-bubble outgoing">
                  好的，确认无误后我们今晚推正式环境。
                </div>
                <div class="metrics-panel">
                  <div>
                    <strong>98%</strong>
                    <span>消息送达率</span>
                  </div>
                  <div>
                    <strong>4端</strong>
                    <span>多端覆盖</span>
                  </div>
                  <div>
                    <strong>24h</strong>
                    <span>持续在线监测</span>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="floating-card stats-card">
            <p>今日概览</p>
            <strong>在线沟通更顺滑</strong>
            <span>成员状态、消息流转、版本更新一页掌握</span>
          </div>

          <div class="floating-card badge-card">
            <span class="badge-dot"></span>
            桌面版本可直接下载
          </div>
        </div>
      </section>

      <section id="downloads" class="download-section">
        <div class="section-heading">
          <p class="eyebrow">下载客户端</p>
          <h2>在桌面上继续保持顺畅沟通</h2>
          <p>
            如果你的团队更习惯使用桌面客户端，可以直接从这里获取当前最新版本。
          </p>
        </div>

        <div class="download-grid">
          <article
            v-for="item in desktopReleases"
            :key="item.platform"
            class="download-card"
          >
            <div class="download-top">
              <div>
                <p class="platform-tag">{{ item.label }}</p>
                <h3>{{ item.release ? `V ${item.release.version}` : '暂未发布' }}</h3>
              </div>
              <span class="platform-icon">{{ item.platform === 'mac' ? 'mac' : 'win' }}</span>
            </div>

            <template v-if="item.release">
              <ul class="meta-list">
                <li>构建号：{{ item.release.buildNumber || '-' }}</li>
                <li>文件名：{{ item.release.fileName }}</li>
                <li>文件大小：{{ formatSize(item.release.fileSize) }}</li>
                <li>发布时间：{{ item.release.publishedAt || '-' }}</li>
              </ul>
              <a class="outline-btn full" :href="buildDownloadUrl(item.release.downloadPath)">
                下载 {{ item.label }}
              </a>
            </template>

            <template v-else>
              <p class="empty-release">
                {{ loading ? '正在同步版本信息…' : `${item.label} 暂无可用安装包` }}
              </p>
              <button class="muted-btn full" disabled>敬请期待</button>
            </template>
          </article>
        </div>
      </section>

      <section id="features" class="feature-section">
        <div class="section-heading compact">
          <p class="eyebrow">核心特点</p>
          <h2>把高频沟通能力放在最前面</h2>
        </div>

        <div class="feature-grid">
          <article v-for="item in highlights" :key="item.title" class="feature-card">
            <span class="feature-index">0{{ highlights.indexOf(item) + 1 }}</span>
            <h3>{{ item.title }}</h3>
            <p>{{ item.text }}</p>
          </article>
        </div>
      </section>

      <section id="scenes" class="story-section">
        <div class="story-copy">
          <p class="eyebrow">使用场景</p>
          <h2>从首次访问首页，到真正开始协作，只需要更短的路径。</h2>
        </div>

        <div class="story-list">
          <article v-for="item in capabilityRows" :key="item.title" class="story-item">
            <h3>{{ item.title }}</h3>
            <p>{{ item.text }}</p>
          </article>
        </div>
      </section>
    </main>
  </div>
</template>

<style scoped>
.official-page {
  min-height: 100vh;
  background:
    radial-gradient(circle at top left, rgba(100, 195, 120, 0.18), transparent 28%),
    radial-gradient(circle at right 20%, rgba(228, 255, 207, 0.9), transparent 30%),
    linear-gradient(180deg, #f8fbf4 0%, #f4f7ef 36%, #ffffff 100%);
  color: #111111;
  font-family: 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif;
}

.topbar {
  max-width: 1240px;
  margin: 0 auto;
  padding: 24px 24px 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
}

.brand-mark {
  width: 42px;
  height: 42px;
  border-radius: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: #ffffff;
  box-shadow: 0 16px 28px rgba(7, 193, 96, 0.18);
  overflow: hidden;
}

.brand-mark-image {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}

.brand strong {
  display: block;
  font-size: 20px;
  line-height: 1;
}

.brand p {
  margin: 4px 0 0;
  color: #6b6b6b;
  font-size: 13px;
}

.nav {
  display: flex;
  align-items: center;
  gap: 30px;
}

.nav a {
  color: #202020;
  text-decoration: none;
  font-size: 14px;
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.text-btn,
.solid-btn,
.outline-btn,
.muted-btn {
  border-radius: 999px;
  padding: 11px 20px;
  font-size: 14px;
  border: 1px solid transparent;
  cursor: pointer;
  text-decoration: none;
  transition: transform 0.18s ease, box-shadow 0.18s ease, background 0.18s ease;
}

.text-btn {
  background: transparent;
  color: #1f1f1f;
}

.solid-btn {
  background: #111111;
  color: #ffffff;
  box-shadow: 0 14px 26px rgba(17, 17, 17, 0.14);
}

.outline-btn {
  background: rgba(255, 255, 255, 0.9);
  color: #161616;
  border-color: rgba(17, 17, 17, 0.12);
}

.muted-btn {
  background: #e8ebe2;
  color: #73806f;
}

.solid-btn:hover,
.outline-btn:hover,
.text-btn:hover {
  transform: translateY(-1px);
}

.large {
  padding: 14px 24px;
  font-size: 15px;
}

.full {
  width: 100%;
  justify-content: center;
  display: inline-flex;
  box-sizing: border-box;
}

.hero-section,
.download-section,
.feature-section,
.story-section {
  max-width: 1240px;
  margin: 0 auto;
  padding-left: 24px;
  padding-right: 24px;
}

.hero-section {
  padding-top: 38px;
  padding-bottom: 60px;
  display: grid;
  grid-template-columns: minmax(0, 1.02fr) minmax(0, 1fr);
  gap: 34px;
  align-items: center;
}

.eyebrow {
  margin: 0 0 14px;
  font-size: 13px;
  letter-spacing: 0.12em;
  color: #07a652;
}

.hero-copy h1 {
  margin: 0;
  font-size: clamp(42px, 6vw, 72px);
  line-height: 1.02;
  letter-spacing: -0.04em;
}

.hero-text {
  margin: 24px 0 0;
  max-width: 620px;
  color: #525252;
  font-size: 17px;
  line-height: 1.8;
}

.hero-actions {
  margin-top: 32px;
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
}

.hero-notes {
  margin-top: 28px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.hero-notes span {
  padding: 8px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(17, 17, 17, 0.08);
  color: #525252;
  font-size: 13px;
}

.error-text {
  margin-top: 14px;
  color: #c33c2d;
  font-size: 14px;
}

.hero-visual {
  position: relative;
  min-height: 580px;
}

.device-window {
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.92);
  border-radius: 34px;
  box-shadow: 0 34px 80px rgba(77, 84, 63, 0.18);
  backdrop-filter: blur(18px);
}

.main-window {
  position: relative;
  padding: 16px;
  min-height: 560px;
}

.window-bar {
  display: flex;
  gap: 8px;
  padding: 6px 4px 16px;
}

.window-bar span {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: rgba(17, 17, 17, 0.14);
}

.window-body {
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr);
  gap: 18px;
}

.window-sidebar,
.window-content {
  border-radius: 24px;
  padding: 18px;
}

.window-sidebar {
  background: linear-gradient(180deg, rgba(244, 247, 239, 0.92), rgba(236, 242, 231, 0.88));
}

.window-content {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.9), rgba(247, 249, 244, 0.92));
}

.mini-profile {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(17, 17, 17, 0.08);
}

.mini-avatar {
  width: 42px;
  height: 42px;
  border-radius: 14px;
  background: linear-gradient(135deg, #07c160, #81d977);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
}

.mini-profile p,
.mini-chat p,
.conversation-head span,
.floating-card span,
.section-heading p,
.feature-card p,
.story-item p,
.meta-list,
.empty-release {
  color: #656565;
}

.mini-profile p {
  margin: 4px 0 0;
  font-size: 12px;
}

.mini-chat {
  padding: 14px 14px 13px;
  border-radius: 18px;
  margin-bottom: 10px;
  background: rgba(255, 255, 255, 0.68);
}

.mini-chat.active {
  background: #ffffff;
  box-shadow: inset 0 0 0 1px rgba(7, 193, 96, 0.18);
}

.mini-chat strong,
.conversation-head strong,
.feature-card h3,
.story-item h3,
.download-card h3 {
  display: block;
  color: #141414;
}

.mini-chat p {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.5;
}

.conversation-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.conversation-head strong {
  font-size: 18px;
}

.conversation-head span {
  font-size: 12px;
}

.chat-bubble {
  max-width: 78%;
  padding: 16px 18px;
  border-radius: 22px;
  margin-bottom: 12px;
  line-height: 1.7;
  font-size: 14px;
}

.chat-bubble.incoming {
  background: #ffffff;
  border-top-left-radius: 8px;
  box-shadow: 0 14px 30px rgba(15, 23, 42, 0.06);
}

.chat-bubble.incoming.soft {
  background: #f2f6ee;
}

.chat-bubble.outgoing {
  margin-left: auto;
  background: linear-gradient(135deg, #ddf8d1, #d0f0c0);
  border-top-right-radius: 8px;
}

.metrics-panel {
  margin-top: 26px;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.metrics-panel div {
  padding: 16px;
  border-radius: 18px;
  background: rgba(17, 17, 17, 0.03);
}

.metrics-panel strong {
  display: block;
  font-size: 24px;
}

.metrics-panel span {
  display: block;
  margin-top: 6px;
  color: #656565;
  font-size: 12px;
}

.floating-card {
  position: absolute;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(17, 17, 17, 0.06);
  box-shadow: 0 18px 38px rgba(17, 17, 17, 0.08);
  backdrop-filter: blur(14px);
}

.stats-card {
  right: -12px;
  bottom: 96px;
  width: 220px;
  padding: 18px;
}

.stats-card p {
  margin: 0;
  font-size: 12px;
  color: #07a652;
  letter-spacing: 0.08em;
}

.stats-card strong {
  display: block;
  margin-top: 10px;
  font-size: 18px;
}

.stats-card span {
  display: block;
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.6;
}

.badge-card {
  left: -18px;
  top: 92px;
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 14px 18px;
  font-size: 13px;
}

.badge-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #07c160;
  box-shadow: 0 0 0 6px rgba(7, 193, 96, 0.12);
}

.download-section {
  padding-top: 48px;
  padding-bottom: 34px;
}

.section-heading {
  max-width: 720px;
}

.section-heading h2,
.story-copy h2 {
  margin: 0;
  font-size: clamp(28px, 4vw, 44px);
  line-height: 1.15;
}

.section-heading p,
.story-copy p {
  margin-top: 14px;
  font-size: 16px;
  line-height: 1.8;
}

.compact {
  max-width: 620px;
}

.download-grid,
.feature-grid,
.story-list {
  display: grid;
  gap: 20px;
}

.download-grid {
  margin-top: 28px;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.download-card,
.feature-card,
.story-item {
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid rgba(17, 17, 17, 0.08);
  border-radius: 28px;
  padding: 26px;
  box-shadow: 0 18px 40px rgba(58, 63, 46, 0.06);
}

.download-top {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: flex-start;
}

.platform-tag {
  margin: 0 0 10px;
  color: #07a652;
  font-size: 12px;
  letter-spacing: 0.08em;
}

.platform-icon {
  padding: 7px 12px;
  border-radius: 999px;
  background: #f2f5ec;
  color: #55624a;
  font-size: 12px;
  text-transform: uppercase;
}

.download-card h3 {
  margin: 0;
  font-size: 28px;
}

.meta-list {
  margin: 18px 0 24px;
  padding-left: 18px;
  line-height: 2;
  font-size: 14px;
}

.empty-release {
  min-height: 88px;
  margin: 18px 0 24px;
  font-size: 14px;
  line-height: 1.8;
}

.feature-section {
  padding-top: 42px;
  padding-bottom: 34px;
}

.feature-grid {
  margin-top: 26px;
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.feature-index {
  display: inline-block;
  margin-bottom: 16px;
  color: #07a652;
  font-size: 12px;
  letter-spacing: 0.1em;
}

.feature-card h3 {
  margin: 0;
  font-size: 22px;
}

.feature-card p,
.story-item p {
  margin: 14px 0 0;
  font-size: 15px;
  line-height: 1.9;
}

.story-section {
  padding-top: 34px;
  padding-bottom: 80px;
  display: grid;
  grid-template-columns: minmax(0, 0.95fr) minmax(0, 1.05fr);
  gap: 24px;
  align-items: start;
}

.story-copy {
  position: sticky;
  top: 24px;
}

.story-list {
  grid-template-columns: 1fr;
}

.story-item h3 {
  margin: 0;
  font-size: 22px;
}

@media (max-width: 1100px) {
  .hero-section,
  .story-section {
    grid-template-columns: 1fr;
  }

  .hero-visual {
    min-height: auto;
  }

  .story-copy {
    position: static;
  }

  .stats-card {
    right: 18px;
    bottom: 18px;
  }

  .badge-card {
    left: 18px;
  }
}

@media (max-width: 900px) {
  .nav {
    display: none;
  }

  .download-grid,
  .feature-grid {
    grid-template-columns: 1fr;
  }

  .window-body {
    grid-template-columns: 1fr;
  }

  .window-sidebar {
    display: none;
  }

  .main-window {
    min-height: auto;
  }
}

@media (max-width: 640px) {
  .topbar,
  .hero-section,
  .download-section,
  .feature-section,
  .story-section {
    padding-left: 16px;
    padding-right: 16px;
  }

  .topbar {
    padding-top: 18px;
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .nav-actions {
    width: 100%;
    justify-content: flex-start;
  }

  .hero-section {
    padding-top: 28px;
    gap: 22px;
  }

  .hero-copy h1 {
    font-size: 42px;
  }

  .hero-text,
  .section-heading p,
  .story-copy p {
    font-size: 15px;
  }

  .floating-card {
    position: static;
    margin-top: 12px;
    width: auto;
  }

  .chat-bubble {
    max-width: 100%;
  }

  .metrics-panel {
    grid-template-columns: 1fr;
  }
}
</style>
