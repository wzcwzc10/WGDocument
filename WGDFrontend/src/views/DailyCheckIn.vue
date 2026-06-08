<template>
  <div class="daily-checkin-container">
    <div class="checkin-header">
      <h1>每日签到</h1>
      <p>每日签到即可获得10次免费使用配额</p>
    </div>
    
    <div class="checkin-content">
      <div class="quota-info">
        <div class="quota-label">当前剩余配额</div>
        <div class="quota-value">{{ userQuota }}</div>
      </div>
      
      <div class="checkin-section">
        <div class="checkin-status" :class="{ 'checked-in': isCheckedIn }">
          <div class="status-icon">{{ isCheckedIn ? '✅' : '⏰' }}</div>
          <div class="status-text">
            {{ isCheckedIn ? '今日已签到' : '今日未签到' }}
          </div>
        </div>
        
        <button 
          class="checkin-btn" 
          :disabled="isCheckedIn" 
          @click="handleCheckIn"
        >
          {{ isCheckedIn ? '已签到' : '立即签到' }}
        </button>
      </div>
      
      <div class="checkin-tips">
        <h3>签到规则</h3>
        <ul>
          <li>每日只能签到一次</li>
          <li>签到成功后立即获得10次使用配额</li>
          <li>配额可用于文档分析和其他功能</li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import request from '../request';

const isCheckedIn = ref(false);
const userQuota = ref(0);
const loading = ref(false);

// 获取用户签到状态和配额
const getUserCheckInStatus = async () => {
  try {
    const response = await request.get('/api/user/checkin/status');
    isCheckedIn.value = response.data.isCheckedIn;
    userQuota.value = response.data.remainingQuota;
  } catch (error) {
    console.error('获取签到状态失败:', error);
  }
};

// 处理签到
const handleCheckIn = async () => {
  if (isCheckedIn.value || loading.value) return;
  
  loading.value = true;
  try {
    const response = await request.post('/api/user/checkin');
    if (response.data.success) {
      isCheckedIn.value = true;
      userQuota.value += 10;
      alert('签到成功！获得10次使用配额');
    } else {
      alert('签到失败：' + response.data.message);
    }
  } catch (error) {
    console.error('签到失败:', error);
    alert('签到失败，请稍后重试');
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  getUserCheckInStatus();
});
</script>

<style scoped>
.daily-checkin-container {
  max-width: 600px;
  margin: 0 auto;
  padding: 20px;
  background-color: #f9f9f9;
  border-radius: 10px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
}

.checkin-header {
  text-align: center;
  margin-bottom: 30px;
}

.checkin-header h1 {
  color: #333;
  margin-bottom: 10px;
}

.checkin-header p {
  color: #666;
  font-size: 14px;
}

.checkin-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.quota-info {
  text-align: center;
  padding: 20px;
  background-color: #fff;
  border-radius: 10px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.05);
}

.quota-label {
  color: #666;
  font-size: 14px;
  margin-bottom: 10px;
}

.quota-value {
  font-size: 48px;
  font-weight: bold;
  color: #409eff;
}

.checkin-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
  padding: 20px;
  background-color: #fff;
  border-radius: 10px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.05);
}

.checkin-status {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 20px;
  background-color: #f0f9ff;
  border: 1px solid #e0f2fe;
  border-radius: 20px;
  color: #3b82f6;
}

.checkin-status.checked-in {
  background-color: #f0fff4;
  border-color: #dcfce7;
  color: #22c55e;
}

.status-icon {
  font-size: 24px;
}

.status-text {
  font-size: 16px;
  font-weight: 500;
}

.checkin-btn {
  padding: 12px 40px;
  font-size: 16px;
  font-weight: bold;
  color: #fff;
  background-color: #409eff;
  border: none;
  border-radius: 25px;
  cursor: pointer;
  transition: all 0.3s;
}

.checkin-btn:hover:not(:disabled) {
  background-color: #66b1ff;
  transform: translateY(-2px);
}

.checkin-btn:disabled {
  background-color: #90caf9;
  cursor: not-allowed;
}

.checkin-tips {
  padding: 20px;
  background-color: #fff;
  border-radius: 10px;
  box-shadow: 0 1px 5px rgba(0, 0, 0, 0.05);
}

.checkin-tips h3 {
  color: #333;
  margin-bottom: 15px;
  font-size: 16px;
}

.checkin-tips ul {
  list-style-type: disc;
  padding-left: 20px;
}

.checkin-tips li {
  color: #666;
  margin-bottom: 8px;
  font-size: 14px;
}
</style>