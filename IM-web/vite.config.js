import { fileURLToPath, URL } from 'node:url'

import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  // 加载环境变量
  const env = loadEnv(mode, process.cwd(), '')

  // 后端地址配置优先级：
  // 1. 命令行参数 --backend-url
  // 2. 环境变量 VITE_BACKEND_URL
  // 3. 环境变量 BACKEND_URL (CI/CD使用)
  // 4. 默认值
  const backendUrl = process.env.BACKEND_URL ||
                    env.VITE_BACKEND_URL ||
                    'http://localhost:8188'

  // API基础路径
  const apiBaseUrl = env.VITE_API_BASE_URL || '/api'

  console.log(`🚀 构建模式: ${mode}`)
  console.log(`🔗 后端地址: ${backendUrl}`)
  console.log(`📡 API基础路径: ${apiBaseUrl}`)

  return {
    plugins: [
      vue(),
      vueDevTools(),
    ],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      },
    },
    server: {
      proxy: {
        [apiBaseUrl]: {
          target: backendUrl,
          changeOrigin: true,
          rewrite: (path) => path.replace(new RegExp(`^${apiBaseUrl}`), ''),
          configure: (proxy, options) => {
            proxy.on('error', (err, req, res) => {
              console.error('代理错误:', err)
            })
            proxy.on('proxyReq', (proxyReq, req, res) => {
              console.log(`代理请求: ${req.method} ${req.url} -> ${backendUrl}${proxyReq.path}`)
            })
          }
        },
      },
    },
    build: {
      // 根据环境设置构建配置
      sourcemap: mode === 'development',
      minify: mode === 'production' ? 'terser' : false,
      rollupOptions: {
        output: {
          manualChunks: {
            vendor: ['vue', 'vue-router'],
            ui: ['pinia']
          }
        }
      }
    },
    define: {
      // 在代码中可以通过 import.meta.env.VITE_* 访问
      __APP_ENV__: JSON.stringify(env.VITE_APP_ENV || mode),
      __APP_TITLE__: JSON.stringify(env.VITE_APP_TITLE || '即时通讯系统'),
    }
  }
})