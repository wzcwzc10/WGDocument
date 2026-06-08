<template>
  <div class="register-container">
    <div class="register-box">
      <div class="register-header">
        <h2>用户注册</h2>
        <p>智能文档分析与管理系统</p>
      </div>
      
      <el-form
        ref="registerFormRef"
        :model="registerForm"
        :rules="registerRules"
        label-width="100px"
        class="register-form"
      >
        <el-form-item label="账号" prop="userAccount">
          <el-input
            v-model="registerForm.userAccount"
            placeholder="请输入账号"
            prefix-icon="User"
            clearable
          />
        </el-form-item>
        
        <el-form-item label="密码" prop="userPassword">
          <el-input
            v-model="registerForm.userPassword"
            placeholder="请输入密码"
            prefix-icon="Lock"
            type="password"
            show-password
            clearable
          />
        </el-form-item>
        
        <el-form-item label="确认密码" prop="checkPassword">
          <el-input
            v-model="registerForm.checkPassword"
            placeholder="请再次输入密码"
            prefix-icon="Lock"
            type="password"
            show-password
            clearable
          />
        </el-form-item>
        
        <el-form-item>
          <div class="register-actions">
            <el-button
              type="primary"
              @click="handleRegister"
              :loading="loading"
              class="register-btn"
            >
              <el-icon v-if="!loading"><CirclePlus /></el-icon>
              <el-icon v-else class="is-loading"><loading /></el-icon>
              注册
            </el-button>
            <router-link to="/user/login" class="login-link">
              <el-button type="text">已有账号？立即登录</el-button>
            </router-link>
          </div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { User, Lock, CirclePlus, Loading } from '@element-plus/icons-vue';
import { userRegister } from '../api/user';
import type { UserRegisterRequest } from '../api/user';

const router = useRouter();
const registerFormRef = ref<FormInstance | null>(null);
const loading = ref(false);

const registerForm = ref<UserRegisterRequest>({
  userAccount: '',
  userPassword: '',
  checkPassword: '',
});

const registerRules = ref<FormRules>({
  userAccount: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 4, max: 20, message: '账号长度在 4 到 20 个字符', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '账号只能包含字母、数字和下划线', trigger: 'blur' },
  ],
  userPassword: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度在 6 到 32 个字符', trigger: 'blur' },
  ],
  checkPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { 
      validator: (rule, value, callback) => {
        if (value !== registerForm.value.userPassword) {
          callback(new Error('两次输入密码不一致'));
        } else {
          callback();
        }
      }, 
      trigger: 'blur' 
    },
  ],
});

const handleRegister = async () => {
  if (!registerFormRef.value) return;
  
  await registerFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true;
      try {
        const response = await userRegister(registerForm.value);
        if (response.data.code === 0) {
          // 注册成功
          ElMessage.success('注册成功，请登录');
          router.push('/user/login');
        } else {
          ElMessage.error(response.data.message || '注册失败');
        }
      } catch (error) {
        ElMessage.error('注册失败，请稍后重试');
      } finally {
        loading.value = false;
      }
    }
  });
};
</script>

<style scoped>
.register-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: var(--gradient-primary);
  padding: var(--spacing-md);
}

.register-box {
  background: var(--color-white);
  padding: var(--spacing-xl);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-lg);
  width: 100%;
  max-width: 500px;
  transform: translateY(-10px);
  animation: fadeInUp 0.6s ease-out forwards;
}

@keyframes fadeInUp {
  to {
    transform: translateY(0);
    opacity: 1;
  }
}

.register-header {
  text-align: center;
  margin-bottom: var(--spacing-lg);
}

.register-header h2 {
  margin: 0 0 var(--spacing-xs) 0;
  font-size: 28px;
  font-weight: 700;
  background: var(--gradient-button);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.register-header p {
  margin: 0;
  color: var(--color-medium-gray);
  font-size: 16px;
  opacity: 0.8;
}

/* 表单样式 */
.register-form {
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

/* 注册操作区 */
.register-actions {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
  margin-top: var(--spacing-lg);
}

/* 注册按钮 */
.register-btn {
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

.register-btn:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

:deep(.register-btn .is-loading) {
  color: var(--color-white);
}

/* 登录链接 */
.login-link {
  text-align: center;
  width: 100%;
}

:deep(.login-link .el-button--text) {
  color: var(--color-purple);
  font-weight: 500;
  font-size: 14px;
}

:deep(.login-link .el-button--text:hover) {
  color: var(--color-pink);
  background: transparent;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .register-box {
    padding: var(--spacing-lg);
  }
  
  .register-header h2 {
    font-size: 24px;
  }
  
  .register-header p {
    font-size: 14px;
  }
}

@media (max-width: 480px) {
  .register-box {
    padding: var(--spacing-md);
  }
  
  .register-form {
    margin-top: var(--spacing-sm);
  }
}
</style>