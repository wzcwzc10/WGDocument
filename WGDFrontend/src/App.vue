<script setup lang="ts">
import { onMounted } from 'vue';
import { useUserStore } from './stores/userStore';

const userStore = useUserStore();

// 应用启动时获取当前用户信息
onMounted(() => {
  userStore.fetchCurrentUser();
});
</script>

<template>
  <div class="app-container">
    <router-view />
  </div>
</template>

<style>
/* CSS 变量定义 */
:root {
  /* 主色调 */
  --color-deep-blue-1: #1a1a2e;
  --color-deep-blue-2: #16213e;
  --color-purple: #533483;
  --color-pink: #e94560;
  --color-orange: #f39c12;
  --color-yellow: #ffd700;
  
  /* 辅助色 */
  --color-white: #ffffff;
  --color-light-gray: #f5f5f5;
  --color-medium-gray: #666666;
  --color-dark-gray: #333333;
  
  /* 渐变定义 */
  --gradient-primary: linear-gradient(135deg, var(--color-deep-blue-1) 0%, var(--color-purple) 50%, var(--color-pink) 100%);
  --gradient-secondary: linear-gradient(135deg, var(--color-deep-blue-2) 0%, var(--color-orange) 100%);
  --gradient-button: linear-gradient(135deg, var(--color-purple) 0%, var(--color-pink) 100%);
  --gradient-hero: linear-gradient(135deg, #1a1a2e 0%, #16213e 25%, #533483 50%, #e94560 75%, #f39c12 100%);
  
  /* 间距 */
  --spacing-xs: 8px;
  --spacing-sm: 16px;
  --spacing-md: 24px;
  --spacing-lg: 40px;
  --spacing-xl: 60px;
  
  /* 圆角 */
  --radius-sm: 8px;
  --radius-md: 12px;
  --radius-lg: 20px;
  --radius-full: 50%;
  
  /* 阴影 */
  --shadow-sm: 0 2px 8px rgba(0, 0, 0, 0.08);
  --shadow-md: 0 4px 12px rgba(0, 0, 0, 0.12);
  --shadow-lg: 0 6px 20px rgba(0, 0, 0, 0.16);
  
  /* 过渡 */
  --transition-fast: 0.2s ease;
  --transition-normal: 0.3s ease;
  --transition-slow: 0.5s ease;
}

/* 全局样式重置 */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  font-size: 16px;
  line-height: 1.6;
  color: var(--color-dark-gray);
  background-color: var(--color-white);
  overflow-x: hidden;
}

/* 应用容器 */
.app-container {
  min-height: 100vh;
  background-color: var(--color-light-gray);
}

/* 全局渐变背景类 */
.gradient-bg {
  background: var(--gradient-primary);
}

.gradient-bg-secondary {
  background: var(--gradient-secondary);
}

.gradient-bg-button {
  background: var(--gradient-button);
}

.gradient-bg-hero {
  background: var(--gradient-hero);
}

/* 文本渐变 */
.gradient-text {
  background: var(--gradient-button);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

/* 全局按钮样式重置 */
button {
  border: none;
  outline: none;
  cursor: pointer;
  font-family: inherit;
  transition: all var(--transition-normal);
}

/* 全局链接样式 */
a {
  text-decoration: none;
  color: var(--color-purple);
  transition: color var(--transition-normal);
}

a:hover {
  color: var(--color-pink);
}

/* 全局标题样式 */
h1, h2, h3, h4, h5, h6 {
  font-weight: 600;
  line-height: 1.3;
  color: var(--color-dark-gray);
}

h1 {
  font-size: 36px;
}

h2 {
  font-size: 28px;
}

h3 {
  font-size: 24px;
}

h4 {
  font-size: 20px;
}

/* 响应式调整 */
@media (max-width: 768px) {
  h1 {
    font-size: 28px;
  }
  
  h2 {
    font-size: 24px;
  }
  
  h3 {
    font-size: 20px;
  }
  
  body {
    font-size: 14px;
  }
}
</style>