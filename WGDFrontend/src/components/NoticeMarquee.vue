<template>
  <div class="notice-marquee-container" @mouseenter="pauseMarquee" @mouseleave="resumeMarquee">
    <div class="marquee-label">
      <el-icon><Bell /></el-icon>
      <span>公告</span>
    </div>
    <div class="marquee-viewport">
      <div class="marquee-track" :class="{ paused: isPaused, 'no-animation': notices.length <= 1 }">
        <div class="marquee-content">
          <div
            class="notice-item"
            v-for="notice in notices"
            :key="notice.id"
            @click="goToDetail(notice.id)"
          >
            <span class="notice-badge" v-if="notice.priority === 1">重要</span>
            <span class="notice-title">{{ notice.title }}</span>
            <span class="notice-sep" v-if="notices.length > 1">/</span>
          </div>
        </div>
        <div class="marquee-content" v-if="notices.length > 1" aria-hidden="true">
          <div class="notice-item" v-for="notice in notices" :key="'dup-' + notice.id">
            <span class="notice-badge" v-if="notice.priority === 1">重要</span>
            <span class="notice-title">{{ notice.title }}</span>
            <span class="notice-sep">/</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { Bell } from '@element-plus/icons-vue';
import type { Notice } from '../api/notice';
import { getLatestNotices } from '../api/notice';

const router = useRouter();
const notices = ref<Notice[]>([]);
const isPaused = ref(false);

const fetchNotices = async () => {
  try {
    const response = await getLatestNotices(10);
    if (response.data.code === 0) {
      notices.value = response.data.data || [];
    }
  } catch (error) {
    console.error('获取公告失败:', error);
  }
};

const goToDetail = (id: number) => {
  router.push(`/notice/detail/${id}`);
};

const pauseMarquee = () => {
  isPaused.value = true;
};

const resumeMarquee = () => {
  isPaused.value = false;
};

onMounted(() => {
  fetchNotices();
});
</script>

<style scoped>
.notice-marquee-container {
  display: flex;
  align-items: center;
  background: linear-gradient(90deg, #fef7ff 0%, #f8f0ff 50%, #fef7ff 100%);
  border-radius: var(--radius-md);
  padding: 14px 20px;
  margin-bottom: var(--spacing-xl);
  box-shadow: 0 2px 12px rgba(139, 92, 246, 0.08);
  border: 1px solid rgba(139, 92, 246, 0.1);
  overflow: hidden;
}

.marquee-label {
  display: flex;
  align-items: center;
  gap: 6px;
  padding-right: 20px;
  border-right: 2px solid rgba(139, 92, 246, 0.15);
  margin-right: 20px;
  flex-shrink: 0;
  color: var(--color-purple);
  font-weight: 600;
  font-size: 14px;
}

.marquee-label .el-icon {
  font-size: 18px;
}

.marquee-viewport {
  flex: 1;
  overflow: hidden;
  position: relative;
}

.marquee-track {
  display: flex;
  width: max-content;
  animation: scroll 10s linear infinite;
}

.marquee-track.no-animation {
  animation: none;
}

.marquee-track.paused {
  animation-play-state: paused;
}

.marquee-content {
  display: flex;
  align-items: center;
}

.notice-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 24px;
  white-space: nowrap;
  cursor: pointer;
  transition: opacity 0.3s;
}

.notice-item:hover {
  opacity: 0.7;
}

.notice-badge {
  display: inline-flex;
  align-items: center;
  padding: 3px 8px;
  background: linear-gradient(135deg, #ef4444 0%, #dc2626 100%);
  color: #fff;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.notice-title {
  font-size: 14px;
  color: #4b5563;
  font-weight: 500;
}

.notice-sep {
  color: #d1d5db;
  font-size: 12px;
  margin-left: 8px;
}

@keyframes scroll {
  0% {
    transform: translateX(0);
  }
  100% {
    transform: translateX(-50%);
  }
}

@media (max-width: 768px) {
  .notice-marquee-container {
    padding: 12px 16px;
  }

  .marquee-label {
    padding-right: 14px;
    margin-right: 14px;
    font-size: 13px;
  }

  .notice-item {
    padding: 0 16px;
  }

  .notice-title {
    font-size: 13px;
  }
}
</style>
