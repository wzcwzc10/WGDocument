<template>
  <div class="notice-detail">
    <div class="page-header">
      <h1>公告详情</h1>
      <router-link to="/notice/list" class="back-btn">
        <el-icon><arrow-left /></el-icon>
        返回列表
      </router-link>
    </div>

    <el-card class="notice-detail-card" v-if="notice">
      <template #header>
        <div class="notice-header">
          <h2 class="notice-title">{{ notice.title }}</h2>
          <span class="notice-status" :class="{ active: notice.status === 1 }">
            {{ notice.status === 1 ? '已发布' : '已下架' }}
          </span>
        </div>
      </template>

      <div class="notice-meta">
        <div class="meta-item">
          <el-icon><calendar /></el-icon>
          <span>发布时间：{{ formatDate(notice.createTime) }}</span>
        </div>
        <div class="meta-item">
          <el-icon><user /></el-icon>
          <span>发布者：管理员</span>
        </div>
        <div class="meta-item" v-if="notice.updateTime">
          <el-icon><timer /></el-icon>
          <span>更新时间：{{ formatDate(notice.updateTime) }}</span>
        </div>
      </div>

      <div class="notice-content">
        <div class="content-html">
          <!-- 确保content是字符串，处理各种数据类型 -->
          <template v-if="notice.content">
            <div v-html="String(notice.content)"></div>
          </template>
          <!-- 空内容，显示默认提示 -->
          <div v-else class="default-content">该公告暂无内容</div>
        </div>
      </div>

      <div class="notice-actions">
        <router-link to="/notice/list" class="action-btn">
          <el-icon><list /></el-icon>
          返回公告列表
        </router-link>
      </div>
    </el-card>

    <el-skeleton :rows="10" animated v-else>
      <template #template>
        <el-skeleton-item variant="h1" style="margin-bottom: 20px;"></el-skeleton-item>
        <div style="display: flex; gap: 20px; margin-bottom: 20px;">
          <el-skeleton-item variant="text"></el-skeleton-item>
          <el-skeleton-item variant="text"></el-skeleton-item>
        </div>
        <el-skeleton-item variant="p" style="margin-bottom: 20px;"></el-skeleton-item>
        <el-skeleton-item variant="p"></el-skeleton-item>
        <el-skeleton-item variant="p"></el-skeleton-item>
        <el-skeleton-item variant="p"></el-skeleton-item>
        <el-skeleton-item variant="p"></el-skeleton-item>
      </template>
    </el-skeleton>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { ArrowLeft, Calendar, User, Timer, List } from '@element-plus/icons-vue';
import { getNoticeDetail } from '../api/notice';
import type { Notice } from '../api/notice';

const route = useRoute();
const router = useRouter();
const notice = ref<Notice | null>(null);
const loading = ref(true);

// 格式化日期
const formatDate = (date: Date) => {
  return new Date(date).toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  });
};

// 加载公告详情
const loadNoticeDetail = async () => {
  const id = Number(route.params.id);
  if (!id) {
    router.push('/notice/list');
    return;
  }

  loading.value = true;
  try {
    const response = await getNoticeDetail(id);
    // 正确处理API响应，获取嵌套的data数据
    notice.value = response.data?.data || response.data;
    // 如果公告不存在，跳回列表
    if (!notice.value) {
      router.push('/notice/list');
    }
  } catch (error) {
    console.error('Failed to load notice detail:', error);
    // 错误处理，显示错误信息
    ElMessage.error('加载公告详情失败，请稍后重试');
    router.push('/notice/list');
  } finally {
    loading.value = false;
  }
};

// 页面挂载时加载数据
onMounted(() => {
  loadNoticeDetail();
});
</script>

<style scoped>
.notice-detail {
  max-width: 1000px;
  margin: 0 auto;
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 40px;
}

.page-header h1 {
  font-size: 32px;
  color: #333;
  margin: 0;
}

.back-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  background-color: #f5f7fa;
  color: #606266;
  border-radius: 6px;
  text-decoration: none;
  transition: all 0.3s ease;
  font-size: 14px;
}

.back-btn:hover {
  background-color: #ecf5ff;
  color: #409eff;
}

.notice-detail-card {
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.notice-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 16px;
}

.notice-title {
  font-size: 24px;
  font-weight: bold;
  color: #333;
  margin: 0;
  line-height: 1.4;
}

.notice-status {
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 12px;
  background-color: #f5f7fa;
  color: #909399;
  align-self: center;
}

.notice-status.active {
  background-color: #ecf5ff;
  color: #409eff;
}

.notice-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  padding: 20px 0;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 20px;
  color: #909399;
  font-size: 14px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.notice-content {
  padding: 20px 0;
  line-height: 1.8;
  color: #303133;
}

.content-html {
  font-size: 16px;
  white-space: pre-wrap;
}

.content-html h1,
.content-html h2,
.content-html h3,
.content-html h4,
.content-html h5,
.content-html h6 {
  margin: 20px 0 10px 0;
  color: #333;
}

.content-html p {
  margin-bottom: 16px;
}

.content-html ul,
.content-html ol {
  margin-bottom: 16px;
  padding-left: 24px;
}

.content-html li {
  margin-bottom: 8px;
}

.content-html img {
  max-width: 100%;
  height: auto;
  margin: 16px 0;
  border-radius: 8px;
}

/* 默认内容样式 */
.default-content {
  color: #909399;
  font-size: 16px;
  text-align: center;
  padding: 40px 0;
  background-color: #f5f7fa;
  border-radius: 8px;
}

.notice-actions {
  display: flex;
  justify-content: center;
  margin-top: 40px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}

.action-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 30px;
  background-color: #667eea;
  color: white;
  border-radius: 6px;
  text-decoration: none;
  transition: all 0.3s ease;
  font-size: 14px;
}

.action-btn:hover {
  background-color: #764ba2;
  transform: translateY(-2px);
}
</style>
