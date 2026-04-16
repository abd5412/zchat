# zchat-web

This template should help get you started developing with Vue 3 in Vite.

## Recommended IDE Setup

[VS Code](https://code.visualstudio.com/) + [Vue (Official)](https://marketplace.visualstudio.com/items?itemName=Vue.volar) (and disable Vetur).

## Recommended Browser Setup

- Chromium-based browsers (Chrome, Edge, Brave, etc.):
  - [Vue.js devtools](https://chromewebstore.google.com/detail/vuejs-devtools/nhdogjmejiglipccpnnnanhbledajbpd)
  - [Turn on Custom Object Formatter in Chrome DevTools](http://bit.ly/object-formatters)
- Firefox:
  - [Vue.js devtools](https://addons.mozilla.org/en-US/firefox/addon/vue-js-devtools/)
  - [Turn on Custom Object Formatter in Firefox DevTools](https://fxdx.dev/firefox-devtools-custom-object-formatters/)

## Environment Configuration

This project supports flexible backend URL configuration for different deployment environments.

### Environment Variables

- `VITE_BACKEND_URL`: Backend API base URL (used in .env files)
- `VITE_API_BASE_URL`: Frontend API proxy path (default: `/api`)

### Environment Files

Create the following files in the project root for different environments:

- `.env.development` - Development environment
- `.env.test` - Test environment
- `.env.staging` - Staging environment
- `.env.production` - Production environment

Example `.env.production`:
```
VITE_BACKEND_URL=https://api.production.com
VITE_API_BASE_URL=/api
```

### Build Commands

#### Standard Builds (using .env files)
```sh
# Development
npm run build:dev

# Test
npm run build:test

# Staging
npm run build:staging

# Production
npm run build:prod
```

#### Dynamic Backend URL Builds
For CI/CD pipelines or custom deployments, use the dynamic build script:

```sh
# Build with custom backend URL
npm run build:with-backend -- --backend-url=https://api.production.com

# Build with custom backend URL and mode
npm run build:with-backend -- --backend-url=https://api.test.com --mode=test

# Show help
npm run build:with-backend -- --help
```

## Customize configuration

See [Vite Configuration Reference](https://vite.dev/config/).

## Project Setup

```sh
npm install
```

### Compile and Hot-Reload for Development

```sh
npm run dev
```

### Compile and Minify for Production

```sh
npm run build
```
