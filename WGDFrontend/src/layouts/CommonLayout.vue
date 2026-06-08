<template>
  <div class="common-layout">
    <header class="header">
      <div class="header-content">
        <div class="logo">
          <router-link to="/">
            <h1>WGDocument</h1>
          </router-link>
        </div>
        <nav class="nav">
          <router-link to="/" class="nav-item">首页</router-link>
          <router-link to="/document/list" class="nav-item">文档管理</router-link>
          <router-link to="/upload" class="nav-item">上传文档</router-link>
          <router-link to="/bi" class="nav-item">智能 BI</router-link>
          <router-link to="/knowledgebase/list" class="nav-item">知识库</router-link>
          <router-link to="/notice/list" class="nav-item">系统公告</router-link>
          <router-link to="/about" class="nav-item">关于</router-link>
        </nav>
        <div class="user-info">
          <template v-if="userStore.isLoggedIn">
            <el-dropdown>
              <span class="user-dropdown">
                <img 
                  v-if="userStore.user?.avatarUrl" 
                  :src="userStore.user.avatarUrl" 
                  class="avatar"
                >
                <span v-else class="avatar-placeholder">{{ userStore.user?.userName?.[0] || 'U' }}</span>
                {{ userStore.user?.userName }} <el-icon class="el-icon--right"><arrow-down /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item><router-link to="/user/profile">个人中心</router-link></el-dropdown-item>
                  <el-dropdown-item><router-link to="/category/manage">分类管理</router-link></el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <router-link to="/user/login" class="login-btn">登录</router-link>
            <router-link to="/user/register" class="register-btn">注册</router-link>
          </template>
        </div>
      </div>
    </header>
    <main class="main-content">
      <router-view />
    </main>
    <footer class="footer">
      <p>&copy; 2026 WGDocument. All rights reserved.</p>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { ElDropdown, ElDropdownMenu, ElDropdownItem, ElIcon } from 'element-plus';
import { ArrowDown } from '@element-plus/icons-vue';
import { useUserStore } from '../stores/userStore';
import { userLogout } from '../api/user';
import { useRouter } from 'vue-router';
import { onMounted } from 'vue';

const userStore = useUserStore();
const router = useRouter();

// 组件挂载时获取用户信息
onMounted(async () => {
  if (userStore.isLoggedIn) {
    await userStore.fetchCurrentUser();
  }
});

// 处理用户登出
const handleLogout = async () => {
  try {
    await userLogout();
    userStore.clearUser();
    router.push('/user/login');
  } catch (error) {
    console.error('Logout failed:', error);
  }
};
</script>

<style scoped>
.common-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.header {
  background-color: var(--color-white);
  box-shadow: var(--shadow-sm);
  position: sticky;
  top: 0;
  z-index: 100;
  backdrop-filter: blur(10px);
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 var(--spacing-sm);
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 60px;
}

.logo h1 {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  background: var(--gradient-button);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  cursor: pointer;
  transition: transform var(--transition-normal);
}

.logo h1:hover {
  transform: scale(1.05);
}

.nav {
  display: flex;
  gap: var(--spacing-md);
}

.nav-item {
  text-decoration: none;
  color: var(--color-dark-gray);
  font-size: 16px;
  font-weight: 500;
  padding: var(--spacing-xs) var(--spacing-sm);
  border-radius: var(--radius-sm);
  transition: all var(--transition-normal);
  position: relative;
  overflow: hidden;
}

.nav-item::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  width: 0;
  height: 2px;
  background: var(--gradient-button);
  transition: width var(--transition-normal);
}

.nav-item:hover {
  color: var(--color-purple);
  background-color: rgba(83, 52, 131, 0.05);
}

.nav-item:hover::after {
  width: 100%;
}

.user-info {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
}

.user-dropdown {
  display: flex;
  align-items: center;
  gap: var(--spacing-xs);
  cursor: pointer;
  padding: var(--spacing-xs) var(--spacing-sm);
  border-radius: var(--radius-sm);
  transition: background-color var(--transition-normal);
}

.user-dropdown:hover {
  background-color: rgba(83, 52, 131, 0.05);
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-full);
  object-fit: cover;
  border: 2px solid var(--color-purple);
}

.avatar-placeholder {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-full);
  background: var(--gradient-button);
  color: var(--color-white);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 600;
  border: 2px solid var(--color-white);
  box-shadow: var(--shadow-sm);
}

.login-btn, .register-btn {
  padding: var(--spacing-xs) var(--spacing-md);
  border-radius: var(--radius-sm);
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
  transition: all var(--transition-normal);
  border: none;
  outline: none;
}

.login-btn {
  color: var(--color-purple);
  background-color: transparent;
  border: 2px solid var(--color-purple);
}

.login-btn:hover {
  background-color: var(--color-purple);
  color: var(--color-white);
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.register-btn {
  color: var(--color-white);
  background: var(--gradient-button);
  box-shadow: var(--shadow-sm);
}

.register-btn:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.main-content {
  flex: 1;
  max-width: 1200px;
  margin: 0 auto;
  padding: var(--spacing-md);
  width: 100%;
  box-sizing: border-box;
}

.footer {
  text-align: center;
  padding: var(--spacing-md);
  background: var(--gradient-primary);
  color: var(--color-white);
  font-size: 14px;
  margin-top: auto;
  font-weight: 500;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .nav {
    display: none;
  }
  
  .header-content {
    padding: 0 var(--spacing-xs);
  }
  
  .user-info {
    gap: var(--spacing-xs);
  }
  
  .login-btn, .register-btn {
    padding: var(--spacing-xs) var(--spacing-sm);
    font-size: 13px;
  }
}
</style>