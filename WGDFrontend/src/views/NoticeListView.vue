<template>
  <div class="notice-list">
    <div class="page-header">
      <h1>系统公告</h1>
      <p>查看最新的系统公告和通知</p>
    </div>

    <div class="notice-container">
      <el-card v-for="notice in noticeList" :key="notice.id" class="notice-card">
        <template #header>
          <div class="notice-header">
            <h3 class="notice-title">
              <router-link :to="`/notice/detail/${notice.id}`">{{ notice.title }}</router-link>
            </h3>
            <span class="notice-status" :class="{ active: notice.status === 1 }">
              {{ notice.status === 1 ? '已发布' : '已下架' }}
            </span>
          </div>
        </template>
        <div class="notice-content">
          <p>{{ truncateContent(notice.content, 150) }}</p>
        </div>
        <div class="notice-footer">
          <span class="notice-meta">
            <el-icon><calendar /></el-icon>
            {{ formatDate(notice.createTime) }}
          </span>
          <span class="notice-meta">
            <el-icon><user /></el-icon>
            管理员
          </span>
          <router-link :to="`/notice/detail/${notice.id}`" class="view-detail-btn">
            查看详情
            <el-icon><arrow-right /></el-icon>
          </router-link>
        </div>
      </el-card>

      <div v-if="noticeList.length === 0" class="empty-state">
        <el-empty description="暂无公告" />
      </div>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[5, 10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
import { Calendar, User, ArrowRight } from '@element-plus/icons-vue';
import { getNoticePage } from '../api/notice';
import type { Notice } from '../api/notice';

// 状态管理
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);
const noticeList = ref<Notice[]>([]);
const loading = ref(false);

// 格式化日期
const formatDate = (date: Date) => {
  return new Date(date).toLocaleString('zh-CN');
};

// 截断内容
const truncateContent = (content: any, maxLength: number) => {
  // 确保content是字符串类型
  const strContent = String(content || '');
  if (strContent.length <= maxLength) {
    return strContent;
  }
  return strContent.slice(0, maxLength) + '...';
};

// 加载公告列表
const loadNoticeList = async () => {
  loading.value = true;
  try {
    const response = await getNoticePage(currentPage.value, pageSize.value, 1);
    // 确保返回数据格式正确，兼容不同的后端返回结构
    const data = response.data;
    noticeList.value = Array.isArray(data?.records) ? data.records : 
                      Array.isArray(data) ? data : 
                      Array.isArray(data?.data?.records) ? data.data.records : [];
    total.value = Number(data?.total) || Number(data?.data?.total) || 0;
  } catch (error) {
    console.error('Failed to load notice list:', error);
    noticeList.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
};

// 分页大小变化
const handleSizeChange = (newSize: number) => {
  pageSize.value = newSize;
  currentPage.value = 1;
  loadNoticeList();
};

// 当前页码变化
const handleCurrentChange = (newPage: number) => {
  currentPage.value = newPage;
  loadNoticeList();
};

// 页面挂载时加载数据
onMounted(() => {
  loadNoticeList();
});
</script>

<style scoped>
.notice-list {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.page-header {
  text-align: center;
  margin-bottom: 40px;
}

.page-header h1 {
  font-size: 32px;
  color: #333;
  margin-bottom: 8px;
}

.page-header p {
  font-size: 16px;
  color: #666;
}

.notice-container {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.notice-card {
  transition: all 0.3s ease;
}

.notice-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.12);
}

.notice-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.notice-title {
  font-size: 18px;
  font-weight: bold;
  margin: 0;
  color: #333;
}

.notice-title a {
  color: #333;
  text-decoration: none;
  transition: color 0.3s ease;
}

.notice-title a:hover {
  color: #667eea;
}

.notice-status {
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 12px;
  background-color: #f5f7fa;
  color: #909399;
}

.notice-status.active {
  background-color: #ecf5ff;
  color: #409eff;
}

.notice-content {
  margin: 16px 0;
  color: #606266;
  line-height: 1.6;
}

.notice-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
  color: #909399;
  font-size: 14px;
}

.notice-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-right: 20px;
}

.view-detail-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #667eea;
  text-decoration: none;
  font-size: 14px;
  transition: all 0.3s ease;
}

.view-detail-btn:hover {
  color: #764ba2;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
}

.pagination-container {
  display: flex;
  justify-content: center;
  margin-top: 40px;
  padding: 20px 0;
}
</style>
