#!/usr/bin/env node

/**
 * 配置验证脚本
 *
 * 验证环境变量和构建配置是否正确设置
 */

const fs = require('fs')
const path = require('path')

function validateEnvFiles() {
  console.log('🔍 验证环境配置文件...\n')

  const envFiles = [
    '.env.development',
    '.env.test',
    '.env.staging',
    '.env.production'
  ]

  const projectRoot = path.join(__dirname, '..')

  envFiles.forEach(file => {
    const filePath = path.join(projectRoot, file)
    if (fs.existsSync(filePath)) {
      console.log(`✅ ${file} 存在`)

      // 检查是否包含必要的变量
      const content = fs.readFileSync(filePath, 'utf8')
      const hasBackendUrl = content.includes('VITE_BACKEND_URL=')
      const hasApiBase = content.includes('VITE_API_BASE_URL=')

      if (hasBackendUrl) {
        console.log(`   ✅ 包含 VITE_BACKEND_URL`)
      } else {
        console.log(`   ❌ 缺少 VITE_BACKEND_URL`)
      }

      if (hasApiBase) {
        console.log(`   ✅ 包含 VITE_API_BASE_URL`)
      } else {
        console.log(`   ℹ️  使用默认 VITE_API_BASE_URL`)
      }
    } else {
      console.log(`❌ ${file} 不存在`)
    }
    console.log()
  })
}

function validateViteConfig() {
  console.log('🔍 验证 Vite 配置...\n')

  const configPath = path.join(__dirname, '..', 'vite.config.js')
  if (fs.existsSync(configPath)) {
    const content = fs.readFileSync(configPath, 'utf8')

    const checks = [
      { name: '环境变量加载', pattern: /loadEnv\(mode, process\.cwd\(\), ''\)/ },
      { name: 'BACKEND_URL 环境变量', pattern: /process\.env\.BACKEND_URL/ },
      { name: 'VITE_BACKEND_URL 环境变量', pattern: /env\.VITE_BACKEND_URL/ },
      { name: '代理配置', pattern: /proxy:\s*\{/ },
      { name: 'API 基础路径配置', pattern: /VITE_API_BASE_URL/ }
    ]

    checks.forEach(check => {
      if (check.pattern.test(content)) {
        console.log(`✅ ${check.name}`)
      } else {
        console.log(`❌ ${check.name}`)
      }
    })
  } else {
    console.log('❌ vite.config.js 不存在')
  }
  console.log()
}

function validatePackageJson() {
  console.log('🔍 验证 package.json 脚本...\n')

  const packagePath = path.join(__dirname, '..', 'package.json')
  if (fs.existsSync(packagePath)) {
    const content = fs.readFileSync(packagePath, 'utf8')
    const packageJson = JSON.parse(content)

    const requiredScripts = [
      'build:with-backend',
      'build:dev',
      'build:test',
      'build:staging',
      'build:prod'
    ]

    requiredScripts.forEach(script => {
      if (packageJson.scripts && packageJson.scripts[script]) {
        console.log(`✅ ${script} 脚本存在`)
      } else {
        console.log(`❌ ${script} 脚本不存在`)
      }
    })
  } else {
    console.log('❌ package.json 不存在')
  }
  console.log()
}

function main() {
  console.log('🚀 zchat-web 配置验证工具\n')
  console.log('=' .repeat(50))
  console.log()

  validateEnvFiles()
  validateViteConfig()
  validatePackageJson()

  console.log('=' .repeat(50))
  console.log('✅ 配置验证完成!')
  console.log()
  console.log('💡 使用提示:')
  console.log('  - 开发环境: npm run dev')
  console.log('  - 生产构建: npm run build:with-backend -- --backend-url=https://your-api.com')
  console.log('  - 查看帮助: npm run build:with-backend -- --help')
}

// 检查是否直接运行此脚本
if (require.main === module) {
  main()
}

module.exports = { validateEnvFiles, validateViteConfig, validatePackageJson }