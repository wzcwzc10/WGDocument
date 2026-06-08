<template>
  <div class="profile-container">
    <div class="profile-header">
      <h2>个人中心</h2>
      <div class="header-buttons">
        <el-button
          type="primary"
          @click="handleSave"
          :loading="saving"
          v-if="editMode"
        >
          <el-icon v-if="!saving"><Check /></el-icon>
          <el-icon v-else class="is-loading"><loading /></el-icon>
          保存
        </el-button>
        <el-button
          type="warning"
          @click="handleEdit"
          v-else
        >
          <el-icon><EditPen /></el-icon>
          编辑资料
        </el-button>
        <el-button
          type="info"
          @click="showChangePasswordDialog = true"
        >
          <el-icon><Lock /></el-icon>
          修改密码
        </el-button>
        <el-button
          type="default"
          @click="handleBack"
        >
          <el-icon><ArrowLeft /></el-icon>
          返回
        </el-button>
      </div>
    </div>    
    <div class="profile-content">
      <div class="profile-left">
        <div class="avatar-section">
          <el-upload
            v-model:file-list="avatarFileList"
            class="avatar-uploader"
            action="#"
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handleAvatarChange"
            accept="image/*"
          >
            <template #trigger>
              <div class="avatar-wrapper">
                <img v-if="userStore.user?.avatarUrl" :src="userStore.user.avatarUrl" class="avatar" />
                <el-icon v-else class="avatar-placeholder"><Avatar /></el-icon>
                <div v-if="editMode" class="avatar-upload-text">
                  <el-icon><Plus /></el-icon> 更换头像
                </div>
              </div>
            </template>
          </el-upload>
          <h3>{{ userStore.user?.userName }}</h3>
          <p class="user-role">{{ userStore.isAdmin ? '管理员' : '普通用户' }}</p>
        </div>
        
        <div class="stats-section">
            <div class="stat-item">
              <div class="stat-number">{{ documentCount }}</div>
              <div class="stat-label">上传文档</div>
            </div>
            <div class="stat-item">
              <div class="stat-number">{{ userStore.isAdmin || userStore.isVip ? '无限' : userStore.quota?.usedQuota || 0 }}</div>
              <div class="stat-label">提问次数</div>
            </div>
            <div class="stat-item">
              <div class="stat-number">{{ monthCheckinCount }}</div>
              <div class="stat-label">本月签到</div>
            </div>
          </div>

          <!-- 签到功能 -->
          <div class="checkin-section">
            <h3>每日签到</h3>
            <div class="checkin-content">
              <div class="checkin-info">
                <p class="checkin-desc">每日签到可获得 <strong>10次</strong> 提问配额</p>
                <p v-if="hasCheckedInToday" class="checkin-status checked">今日已签到</p>
                <p v-else class="checkin-status">今日未签到</p>
              </div>
              <el-button
                type="primary"
                :disabled="hasCheckedInToday"
                @click="handleCheckin"
                :loading="checkinLoading"
                class="checkin-button"
              >
                <el-icon><Calendar /></el-icon>
                {{ hasCheckedInToday ? '已签到' : '立即签到' }}
              </el-button>
            </div>
          </div>
        
        

        <!-- 配额信息 -->
        <div class="quota-section">
          <h3>配额信息</h3>
          <div class="quota-details">
            <div class="quota-item">
              <div class="quota-label">总配额</div>
              <div class="quota-value">{{ userStore.isAdmin || userStore.isVip ? '无限' : userStore.quota?.totalQuota || 100 }}</div>
            </div>
            <div class="quota-item">
              <div class="quota-label">已使用</div>
              <div class="quota-value">{{ userStore.isAdmin || userStore.isVip ? '0' : userStore.quota?.usedQuota || 0 }}</div>
            </div>
            <div class="quota-item">
              <div class="quota-label">剩余配额</div>
              <div class="quota-value">{{ userStore.isAdmin || userStore.isVip ? '无限' : userStore.quota?.remainingQuota || 100 }}</div>
            </div>
            <div class="quota-progress">
              <div class="progress-label">配额使用情况</div>
              <el-progress 
                v-if="!userStore.isAdmin && !userStore.isVip" 
                :percentage="calculateQuotaPercentage()" 
                :color="getProgressColor()"
              />
              <div v-else class="unlimited-quota">{{ userStore.isAdmin ? '管理员无限配额' : 'VIP用户无限配额' }}</div>
            </div>
          </div>
        </div>
      </div>
      
      <div class="profile-right">
        <el-form
          ref="profileFormRef"
          :model="profileForm"
          :rules="profileRules"
          label-width="100px"
          class="profile-form"
        >
          <el-form-item label="用户名" prop="userName">
            <el-input
              v-model="profileForm.userName"
              placeholder="请输入用户名"
              :disabled="!editMode"
              clearable
            />
          </el-form-item>
          
          <el-form-item label="账号" prop="userAccount">
            <el-input
              v-model="profileForm.userAccount"
              placeholder="请输入账号"
              disabled
              clearable
            />
          </el-form-item>
          
          <el-form-item label="性别" prop="gender">
            <el-select
              v-if="editMode"
              v-model="profileForm.gender"
              placeholder="请选择性别"
            >
              <el-option label="女" :value="0" />
              <el-option label="男" :value="1" />
            </el-select>
            <el-input
              v-else
              v-model="genderDisplay"
              disabled
            />
          </el-form-item>
          
          <el-form-item label="注册时间">
            <el-input
              v-model="registerTime"
              disabled
            />
          </el-form-item>
          
          <el-form-item label="更新时间">
            <el-input
              v-model="lastLoginTime"
              disabled
            />
          </el-form-item>
        </el-form>
      </div>
    </div>
    
    <!-- 修改密码对话框 -->
    <el-dialog
      v-model="showChangePasswordDialog"
      title="修改密码"
      width="400px"
    >
      <el-form
        ref="passwordFormRef"
        :model="passwordForm"
        :rules="passwordRules"
        label-width="100px"
      >
        <el-form-item label="原密码" prop="oldPassword">
          <el-input
            v-model="passwordForm.oldPassword"
            type="password"
            placeholder="请输入原密码"
            show-password
          />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="passwordForm.newPassword"
            type="password"
            placeholder="请输入新密码"
            show-password
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            placeholder="请确认新密码"
            show-password
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showChangePasswordDialog = false">取消</el-button>
          <el-button type="primary" @click="handleChangePassword" :loading="changingPassword">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { Check, EditPen, Avatar, Plus, Loading, ArrowLeft, Lock, Calendar } from '@element-plus/icons-vue';
import { useUserStore } from '../stores/userStore';
import { updateUser, doCheckin, checkTodayCheckin, getMonthCheckinCount } from '../api/user';
import { queryDocumentList } from '../api/document';

const router = useRouter();
const userStore = useUserStore();
const profileFormRef = ref<FormInstance | null>(null);
const passwordFormRef = ref<FormInstance | null>(null);
const saving = ref(false);
const changingPassword = ref(false);
const editMode = ref(false);
const showChangePasswordDialog = ref(false);
const avatarFileList = ref<Array<any>>([]);
const documentCount = ref(0); // 上传文档数量

// 签到相关变量
const hasCheckedInToday = ref(false);
const checkinLoading = ref(false);
const monthCheckinCount = ref(0);

// 获取用户上传的文档数量
const fetchDocumentCount = async () => {
  try {
    const response = await queryDocumentList({ page: 1, pageSize: 1 });
    if (response.data.code === 0) {
      documentCount.value = response.data.data.total || 0;
    }
  } catch (error) {
    console.error('Failed to fetch document count:', error);
    documentCount.value = 0;
  }
};

// 获取用户签到状态
const fetchCheckinStatus = async () => {
  try {
    // 检查今天是否已签到
    const todayResponse = await checkTodayCheckin();
    hasCheckedInToday.value = todayResponse.data.data;
    
    // 获取本月签到次数
    const monthResponse = await getMonthCheckinCount();
    monthCheckinCount.value = monthResponse.data.data;
  } catch (error) {
    console.error('Failed to fetch checkin status:', error);
  }
};

// 执行签到
const handleCheckin = async () => {
  checkinLoading.value = true;
  try {
    const response = await doCheckin();
    if (response.data.code === 0) {
      if (response.data.data === 0) {
        ElMessage.info('今日已签到');
      } else {
        ElMessage.success(`签到成功，获得${response.data.data}次配额`);
        // 更新用户配额信息
        await userStore.fetchUserQuota();
        // 更新签到状态
        await fetchCheckinStatus();
      }
    } else {
      ElMessage.error(response.data.message || '签到失败');
    }
  } catch (error) {
    console.error('Checkin failed:', error);
    ElMessage.error('签到失败，请稍后重试');
  } finally {
    checkinLoading.value = false;
  }
};

// 密码表单数据
const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
});

// 密码表单规则
const passwordRules = ref<FormRules>({
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: 'blur' },
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6个字符', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordForm.value.newPassword) {
          callback(new Error('两次输入的密码不一致'));
        } else {
          callback();
        }
      },
      trigger: 'blur',
    },
  ],
});

// 格式化日期
const formatDate = (date?: Date | string | number) => {
  if (!date) return '';
  try {
    // 确保能处理各种日期格式，包括时间戳
    const parsedDate = new Date(date);
    if (isNaN(parsedDate.getTime())) {
      return '';
    }
    return parsedDate.toLocaleString();
  } catch (error) {
    return '';
  }
};

// 计算属性
const registerTime = computed(() => formatDate(userStore.user?.createTime));
const lastLoginTime = computed(() => formatDate(userStore.user?.updateTime));
const genderDisplay = computed(() => {
  const gender = userStore.user?.gender;
  if (gender === null || gender === undefined) {
    return '保密';
  }
  return gender === 1 ? '男' : '女';
});

// 计算配额使用百分比
const calculateQuotaPercentage = () => {
  const total = userStore.quota?.totalQuota || 100;
  const used = userStore.quota?.usedQuota || 0;
  if (total === 0) return 0;
  return Math.min(Math.round((used / total) * 100), 100);
};

// 获取进度条颜色
const getProgressColor = () => {
  const percentage = calculateQuotaPercentage();
  if (percentage < 70) return '#67C23A';
  if (percentage < 90) return '#E6A23C';
  return '#F56C6C';
};

// 添加调试信息，方便查看后端返回的用户数据
console.log('UserStore user data:', userStore.user);



// 表单数据
const profileForm = ref({
  userName: '',
  userAccount: '',
  gender: null as number | null,
});

// 表单规则
const profileRules = ref<FormRules>({
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度在 2 到 20 个字符', trigger: 'blur' },
  ],
});

// 监听用户信息变化，更新表单数据
watch(() => userStore.user, (newUser) => {
  if (newUser) {
    // 添加调试信息
    console.log('User info updated:', newUser);
    profileForm.value = {
      userName: newUser.userName || '',
      // 确保userAccount不为空
      userAccount: newUser.userAccount || '',
      gender: newUser.gender !== null && newUser.gender !== undefined ? newUser.gender : null,
    };
  }
}, { immediate: true });

// 返回上一页
const handleBack = () => {
  router.back();
};

// 编辑资料
const handleEdit = () => {
  editMode.value = true;
};

// 保存资料
const handleSave = async () => {
  if (!profileFormRef.value) return;
  
  await profileFormRef.value.validate(async (valid) => {
    if (valid) {
      saving.value = true;
      try {
        // 调用更新用户信息的API
        const response = await updateUser(profileForm.value);
        if (response.data.code === 0) {
          // 更新用户信息
          if (userStore.user) {
            userStore.user = {
              ...userStore.user,
              ...profileForm.value,
            };
          }
          ElMessage.success('保存成功');
          editMode.value = false;
        } else {
          ElMessage.error(response.data.message || '保存失败');
        }
      } catch (error) {
        ElMessage.error('保存失败，请稍后重试');
      } finally {
        saving.value = false;
      }
    }
  });
};

// 处理头像变化
const handleAvatarChange = (file: any) => {
  // 这里应该上传头像到服务器
  console.log('Avatar changed:', file);
  ElMessage.success('头像上传功能开发中');
};

// 处理修改密码
const handleChangePassword = async () => {
  if (!passwordFormRef.value) return;
  
  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      changingPassword.value = true;
      try {
        // 调用修改密码API
        const response = await request.post('/api/user/update/password', passwordForm.value);
        if (response.data.code === 0) {
          ElMessage.success('密码修改成功');
          showChangePasswordDialog.value = false;
          passwordForm.value = {
            oldPassword: '',
            newPassword: '',
            confirmPassword: '',
          };
        } else {
          ElMessage.error(response.data.message || '密码修改失败');
        }
      } catch (error) {
        ElMessage.error('密码修改失败，请稍后重试');
      } finally {
        changingPassword.value = false;
      }
    }
  });
};

// 初始加载
onMounted(async () => {
  // 如果用户未登录，应该跳转到登录页
  if (!userStore.isLoggedIn) {
    router.push('/user/login');
  } else {
    // 确保获取最新的用户信息
    await userStore.fetchCurrentUser();
    // 获取用户上传的文档数量
    await fetchDocumentCount();
    // 获取用户签到状态
    await fetchCheckinStatus();
    // 添加调试信息
    console.log('Current user info:', userStore.user);
    // 手动初始化表单数据，确保账号显示
    profileForm.value = {
      userName: userStore.user?.userName || '',
      // 确保userAccount不为空
      userAccount: userStore.user?.userAccount || '',
      gender: userStore.user?.gender || 0,
    };
  }
});
</script>

<style scoped>
/* 全局容器样式 */
.profile-container {
  background-color: var(--color-light-gray);
  min-height: calc(100vh - 64px);
  padding: var(--spacing-md);
  margin: -24px;
}

/* 页面标题栏 */
.profile-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-md);
  padding: 20px var(--spacing-md);
  background-color: var(--color-white);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
}

.profile-header h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
  color: var(--color-dark-gray);
}

.header-buttons {
  display: flex;
  gap: var(--spacing-sm);
}



/* 主内容区域 */
.profile-content {
  display: grid;
  grid-template-columns: 320px 1fr;
  gap: var(--spacing-md);
}

/* 左侧区域 */
.profile-left {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

/* 右侧区域 */
.profile-right {
  background-color: var(--color-white);
  padding: var(--spacing-md);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
}

/* 头像区域 */
.avatar-section {
  background-color: var(--color-white);
  padding: var(--spacing-md);
  border-radius: var(--radius-md);
  text-align: center;
  box-shadow: var(--shadow-sm);
}

.avatar-uploader {
  display: inline-block;
}

.avatar-wrapper {
  position: relative;
  width: 120px;
  height: 120px;
  margin: 0 auto 16px;
  border-radius: var(--radius-full);
  overflow: hidden;
  border: 3px solid var(--color-light-gray);
  transition: all var(--transition-normal);
  cursor: pointer;
}

.avatar-wrapper:hover {
  border-color: var(--color-purple);
  box-shadow: 0 0 12px rgba(83, 52, 131, 0.3);
}

.avatar {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48px;
  color: var(--color-medium-gray);
  background-color: var(--color-light-gray);
}

.avatar-upload-text {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  background-color: rgba(0, 0, 0, 0.5);
  color: var(--color-white);
  padding: 8px 0;
  font-size: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.avatar-section h3 {
  margin: 0 0 8px 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--color-dark-gray);
}

.user-role {
  margin: 0;
  color: var(--color-white);
  font-size: 14px;
  background: var(--gradient-button);
  padding: 4px 12px;
  border-radius: 12px;
  display: inline-block;
  font-weight: 500;
}

/* 统计信息区域 */
.stats-section {
  background-color: var(--color-white);
  padding: var(--spacing-md);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
  display: flex;
  justify-content: space-around;
}

.stat-item {
  text-align: center;
  padding: 12px;
  background-color: var(--color-light-gray);
  border-radius: var(--radius-sm);
  transition: all var(--transition-normal);
}

.stat-item:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.stat-number {
  font-size: 28px;
  font-weight: bold;
  background: var(--gradient-button);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin-bottom: 4px;
}

.stat-label {
  color: var(--color-medium-gray);
  font-size: 14px;
  font-weight: 500;
}

/* 签到功能样式 */
.checkin-section {
  background-color: var(--color-white);
  padding: var(--spacing-md);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
}

.checkin-section h3 {
  margin: 0 0 16px 0;
  color: var(--color-dark-gray);
  font-size: 16px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}

.checkin-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background-color: var(--color-light-gray);
  border-radius: var(--radius-sm);
}

.checkin-info {
  text-align: center;
}

.checkin-desc {
  margin: 0 0 8px 0;
  color: var(--color-medium-gray);
  font-size: 14px;
}

.checkin-desc strong {
  color: var(--color-purple);
  font-weight: 600;
}

.checkin-status {
  margin: 0;
  font-size: 14px;
  font-weight: 500;
}

.checkin-status.checked {
  color: var(--color-purple);
}

.checkin-button {
  min-width: 140px;
  height: 40px;
  font-size: 14px;
  font-weight: 500;
  border-radius: 20px;
}

.checkin-section :deep(.el-button:disabled) {
  background-color: var(--color-medium-gray);
  border-color: var(--color-medium-gray);
}

/* 配额信息样式 */
.quota-section {
  background-color: var(--color-white);
  padding: var(--spacing-md);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
}

.quota-section h3 {
  margin: 0 0 16px 0;
  color: var(--color-dark-gray);
  font-size: 16px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}

.quota-details {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 16px;
  background-color: var(--color-light-gray);
  border-radius: var(--radius-sm);
}

.quota-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  background-color: var(--color-white);
  border-radius: var(--radius-sm);
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}

.quota-label {
  color: var(--color-medium-gray);
  font-size: 14px;
  font-weight: 500;
}

.quota-value {
  font-size: 18px;
  font-weight: bold;
  background: var(--gradient-button);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.quota-progress {
  margin-top: 8px;
  background-color: var(--color-white);
  padding: 16px;
  border-radius: var(--radius-sm);
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}

.progress-label {
  color: var(--color-medium-gray);
  font-size: 14px;
  margin-bottom: 12px;
  font-weight: 500;
}

.unlimited-quota {
  color: var(--color-purple);
  font-size: 14px;
  font-weight: 600;
  text-align: center;
  margin-top: 8px;
  padding: 12px;
  background-color: rgba(83, 52, 131, 0.05);
  border-radius: var(--radius-sm);
}

/* 右侧表单区域 */
.profile-form {
  max-width: 100%;
}

.profile-form :deep(.el-form-item) {
  margin-bottom: 20px;
}

.profile-form :deep(.el-form-item__label) {
  font-weight: 500;
  color: var(--color-dark-gray);
  font-size: 14px;
}

.profile-form :deep(.el-input__wrapper),
.profile-form :deep(.el-select__wrapper) {
  border-radius: var(--radius-sm);
  transition: all var(--transition-normal);
}

.profile-form :deep(.el-input__wrapper:hover),
.profile-form :deep(.el-select__wrapper:hover) {
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.2);
}

.profile-form :deep(.el-input__wrapper.is-focus),
.profile-form :deep(.el-select__wrapper.is-focus) {
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.3);
}



/* 响应式设计 */
@media (max-width: 1200px) {
  .profile-content {
    grid-template-columns: 1fr;
    gap: var(--spacing-sm);
  }
  
  .profile-left {
    flex-direction: row;
    flex-wrap: wrap;
    justify-content: space-between;
  }
  
  .avatar-section, .stats-section, .checkin-section, .quota-section {
    flex: 0 0 calc(50% - 8px);
    min-height: 200px;
  }
}

@media (max-width: 768px) {
  .profile-container {
    padding: var(--spacing-sm);
    margin: -16px;
  }
  
  .profile-header {
    flex-direction: column;
    gap: var(--spacing-sm);
    align-items: flex-start;
  }
  
  .header-buttons {
    width: 100%;
    justify-content: flex-start;
    flex-wrap: wrap;
  }
  
  .profile-left {
    flex-direction: column;
  }
  
  .avatar-section, .stats-section, .checkin-section, .quota-section {
    flex: 1;
    min-height: auto;
  }
}

@media (max-width: 480px) {
  .stats-section {
    flex-direction: column;
    gap: var(--spacing-sm);
  }
  
  .stat-item {
    width: 100%;
  }
}
</style>