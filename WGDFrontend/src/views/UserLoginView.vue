<template>
  <div class="login-container">
    <div class="login-box">
      <div class="login-header">
        <h2>欢迎登录</h2>
        <p>智能文档分析与管理系统</p>
      </div>
      
      <el-form
        ref="loginFormRef"
        :model="loginForm"
        :rules="loginRules"
        label-width="80px"
        class="login-form"
      >
        <el-form-item label="账号" prop="userAccount">
          <el-input
            v-model="loginForm.userAccount"
            placeholder="请输入账号"
            prefix-icon="User"
            clearable
          />
        </el-form-item>
        
        <el-form-item label="密码" prop="userPassword">
          <el-input
            v-model="loginForm.userPassword"
            placeholder="请输入密码"
            prefix-icon="Lock"
            type="password"
            show-password
            clearable
          />
        </el-form-item>
        
        <el-form-item>
          <div class="login-actions">
            <el-button
              type="primary"
              @click="handleLogin"
              :loading="loading"
              class="login-btn"
            >
              <el-icon v-if="!loading"><CircleCheck /></el-icon>
              <el-icon v-else class="is-loading"><loading /></el-icon>
              登录
            </el-button>
            <router-link to="/user/register" class="register-link">
              <el-button type="text">还没有账号？立即注册</el-button>
            </router-link>
          </div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { UserFilled, Lock, CircleCheck } from '@element-plus/icons-vue';
import { userLogin } from '../api/user';
import type { UserLoginRequest } from '../api/user';
import { useUserStore } from '../stores/userStore';

const router = useRouter();
const route = useRoute();
const loginFormRef = ref<FormInstance | null>(null);
const loading = ref(false);
const userStore = useUserStore();

const loginForm = ref<UserLoginRequest>({
  userAccount: '',
  userPassword: '',
});

const loginRules = ref<FormRules>({
  userAccount: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 4, max: 20, message: '账号长度在 4 到 20 个字符', trigger: 'blur' },
  ],
  userPassword: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度在 6 到 32 个字符', trigger: 'blur' },
  ],
});

const handleLogin = async () => {
  if (!loginFormRef.value) return;
  
  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true;
      try {
        const response = await userLogin(loginForm.value);
        if (response.data.code === 0) {
          // 登录成功
          const userData = response.data.data;
          userStore.setUser(userData);
          localStorage.setItem('user', JSON.stringify(userData));
          // 存储token到localStorage
          if (userData.token) {
            localStorage.setItem('token', userData.token);
          }
          ElMessage.success('登录成功');
          
          // 跳转到之前的页面或首页
          const redirect = route.query.redirect as string;
          router.push(redirect || '/');
        } else {
          ElMessage.error(response.data.message || '登录失败');
        }
      } catch (error) {
        ElMessage.error('登录失败，请稍后重试');
      } finally {
        loading.value = false;
      }
    }
  });
};
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: var(--gradient-primary);
  padding: var(--spacing-md);
}

.login-box {
  background: var(--color-white);
  padding: var(--spacing-xl);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-lg);
  width: 100%;
  max-width: 420px;
  transform: translateY(-10px);
  animation: fadeInUp 0.6s ease-out forwards;
}

@keyframes fadeInUp {
  to {
    transform: translateY(0);
    opacity: 1;
  }
}

.login-header {
  text-align: center;
  margin-bottom: var(--spacing-lg);
}

.login-header h2 {
  margin: 0 0 var(--spacing-xs) 0;
  font-size: 28px;
  font-weight: 700;
  background: var(--gradient-button);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.login-header p {
  margin: 0;
  color: var(--color-medium-gray);
  font-size: 16px;
  opacity: 0.8;
}

/* 表单样式 */
.login-form {
  margin-top: var(--spacing-md);
}

:deep(.el-form-item) {
  margin-bottom: var(--spacing-md);
}

:deep(.el-form-item__label) {
  color: var(--color-dark-gray);
  font-weight: 600;
  font-size: 14px;
}

/* 输入框样式 */
:deep(.el-input) {
  --el-input-border-radius: var(--radius-sm);
  --el-input-border-color: rgba(0, 0, 0, 0.1);
  --el-input-focus-border-color: var(--color-purple);
}

:deep(.el-input__inner) {
  border-radius: var(--radius-sm);
  border: 1px solid rgba(0, 0, 0, 0.1);
  transition: all var(--transition-normal);
  height: 44px;
  font-size: 15px;
}

:deep(.el-input__inner:focus) {
  border-color: var(--color-purple);
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.1);
}

:deep(.el-input__prefix-inner .el-icon) {
  color: var(--color-purple);
  font-size: 18px;
}

/* 登录操作区 */
.login-actions {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
  margin-top: var(--spacing-lg);
}

/* 登录按钮 */
.login-btn {
  width: 100%;
  background: var(--gradient-button);
  border: none;
  color: var(--color-white);
  border-radius: var(--radius-sm);
  padding: 12px;
  font-size: 16px;
  font-weight: 600;
  box-shadow: var(--shadow-sm);
  transition: all var(--transition-normal);
}

.login-btn:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

:deep(.login-btn .is-loading) {
  color: var(--color-white);
}

/* 注册链接 */
.register-link {
  text-align: center;
  width: 100%;
}

:deep(.register-link .el-button--text) {
  color: var(--color-purple);
  font-weight: 500;
  font-size: 14px;
}

:deep(.register-link .el-button--text:hover) {
  color: var(--color-pink);
  background: transparent;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .login-box {
    padding: var(--spacing-lg);
  }
  
  .login-header h2 {
    font-size: 24px;
  }
  
  .login-header p {
    font-size: 14px;
  }
}

@media (max-width: 480px) {
  .login-box {
    padding: var(--spacing-md);
  }
  
  .login-form {
    margin-top: var(--spacing-sm);
  }
}
</style>