#!/usr/bin/env node

/**
 * 动态构建脚本 - 支持运行时指定后端地址
 *
 * 使用方法:
 * npm run build:with-backend -- --backend-url=https://api.example.com
 * 或
 * node scripts/build-with-backend.js --backend-url=https://api.example.com
 */

const { execSync } = require('child_process')
const path = require('path')

// 解析命令行参数
function parseArgs() {
  const args = process.argv.slice(2)
  const options = {}

  for (let i = 0; i < args.length; i++) {
    const arg = args[i]
    if (arg.startsWith('--backend-url=')) {
      options.backendUrl = arg.split('=')[1]
    } else if (arg.startsWith('--mode=')) {
      options.mode = arg.split('=')[1]
    } else if (arg === '--help' || arg === '-h') {
      showHelp()
      process.exit(0)
    }
  }

  return options
}

function showHelp() {
  console.log(`
🚀 动态构建脚本

使用方法:
  npm run build:with-backend -- --backend-url=https://api.example.com
  或
  node scripts/build-with-backend.js --backend-url=https://api.example.com

参数:
  --backend-url=<url>    指定后端API地址 (必需)
  --mode=<mode>          构建模式 (可选, 默认: production)
                         可选值: development, test, staging, production

示例:
  # 生产环境构建
  npm run build:with-backend -- --backend-url=https://api.production.com

  # 测试环境构建
  npm run build:with-backend -- --backend-url=https://api.test.com --mode=test

  # 本地开发构建
  npm run build:with-backend -- --backend-url=http://localhost:8188 --mode=development
`)
}

function main() {
  const options = parseArgs()

  if (!options.backendUrl) {
    console.error('❌ 错误: 必须指定 --backend-url 参数')
    showHelp()
    process.exit(1)
  }

  const mode = options.mode || 'production'
  const backendUrl = options.backendUrl

  console.log(`🚀 开始构建...`)
  console.log(`🔗 后端地址: ${backendUrl}`)
  console.log(`📦 构建模式: ${mode}`)
  console.log()

  try {
    // 设置环境变量并执行构建
    const env = {
      ...process.env,
      BACKEND_URL: backendUrl,
      NODE_ENV: mode === 'development' ? 'development' : 'production'
    }

    const buildCommand = `vite build --mode ${mode}`

    console.log(`执行命令: ${buildCommand}`)
    console.log()

    execSync(buildCommand, {
      stdio: 'inherit',
      cwd: path.join(__dirname, '..'),
      env
    })

    console.log()
    console.log('✅ 构建完成!')
    console.log(`🔗 后端地址已配置为: ${backendUrl}`)

  } catch (error) {
    console.error('❌ 构建失败:', error.message)
    process.exit(1)
  }
}

// 检查是否直接运行此脚本
if (require.main === module) {
  main()
}

module.exports = { parseArgs, showHelp }