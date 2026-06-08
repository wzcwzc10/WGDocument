<template>
  <div class="home">
    <!-- Hero区域 -->
    <section class="hero gradient-bg-hero">
      <div class="hero-content">
        <h1>智能文档分析与管理系统</h1>
        <p>基于Spring生态 + RAG技术，支持多格式文档解析、智能问答、关键信息提取</p>
        <div class="hero-actions">
          <router-link to="/upload" class="btn-primary">上传文档</router-link>
          <router-link to="/document/list" class="btn-secondary">开始使用</router-link>
        </div>
      </div>
      <div class="hero-decoration">
        <div class="floating-doc doc-1">
          <el-icon><Document /></el-icon>
        </div>
        <div class="floating-doc doc-2">
          <el-icon><ChatDotRound /></el-icon>
        </div>
        <div class="floating-doc doc-3">
          <el-icon><Search /></el-icon>
        </div>
      </div>
    </section>

    <!-- 公告滚动区域 -->
    <NoticeMarquee />

    <!-- 技术架构区域 -->
    <section class="tech-stack">
      <h2 class="section-title">技术架构</h2>
      <div class="tech-grid">
        <div class="tech-item">
          <div class="tech-badge backend">后端</div>
          <h4>Spring Boot</h4>
          <p>RESTful API / MyBatis-Plus / JWT</p>
        </div>
        <div class="tech-item">
          <div class="tech-badge frontend">前端</div>
          <h4>Vue.js 3</h4>
          <p>TypeScript / Pinia / Element Plus</p>
        </div>
        <div class="tech-item">
          <div class="tech-badge ai">AI</div>
          <h4>RAG + LLM</h4>
          <p>PgVector / Qwen / Spring AI</p>
        </div>
        <div class="tech-item">
          <div class="tech-badge storage">存储</div>
          <h4>混合存储</h4>
          <p>MySQL / RustFS / 向量数据库</p>
        </div>
      </div>
    </section>

  </div>
</template>

<script setup lang="ts">
import { Document, ChatDotRound, Search } from '@element-plus/icons-vue';
import NoticeMarquee from '../components/NoticeMarquee.vue';
</script>

<style scoped>
.home {
  width: 100%;
}

/* Hero区域 */
.hero {
  position: relative;
  overflow: hidden;
  border-radius: var(--radius-lg);
  margin-bottom: var(--spacing-xl);
  min-height: 480px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-white);
}

.hero-content {
  position: relative;
  z-index: 2;
  text-align: center;
  padding: var(--spacing-xl);
  max-width: 800px;
}

.hero h1 {
  font-size: 44px;
  font-weight: 700;
  margin-bottom: var(--spacing-sm);
  color: var(--color-white);
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.hero p {
  font-size: 18px;
  margin-bottom: var(--spacing-lg);
  opacity: 0.9;
  line-height: 1.6;
}

/* Hero装饰元素 */
.hero-decoration {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 1;
  overflow: hidden;
}

.floating-doc {
  position: absolute;
  width: 60px;
  height: 60px;
  background: rgba(255, 255, 255, 0.15);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  backdrop-filter: blur(5px);
  animation: float 4s ease-in-out infinite;
}

.doc-1 {
  top: 15%;
  right: 15%;
  animation-delay: 0s;
}

.doc-2 {
  top: 60%;
  left: 10%;
  animation-delay: 1.5s;
}

.doc-3 {
  bottom: 20%;
  right: 25%;
  animation-delay: 3s;
}

/* 按钮样式 */
.btn-primary, .btn-secondary {
  padding: 14px 36px;
  border-radius: var(--radius-sm);
  text-decoration: none;
  font-size: 16px;
  font-weight: 600;
  transition: all var(--transition-normal);
  display: inline-block;
  margin: 0 var(--spacing-xs);
  border: none;
  outline: none;
}

.btn-primary {
  background: var(--color-white);
  color: var(--color-purple);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.2);
}

.btn-primary:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.25);
}

.btn-secondary {
  background: transparent;
  color: var(--color-white);
  border: 2px solid var(--color-white);
}

.btn-secondary:hover {
  background: rgba(255, 255, 255, 0.15);
  transform: translateY(-3px);
}

/* 技术架构区域 */
.tech-stack {
  background: var(--color-white);
  border-radius: var(--radius-md);
  padding: var(--spacing-lg);
  margin-bottom: var(--spacing-xl);
  box-shadow: var(--shadow-sm);
}

.section-title {
  text-align: center;
  margin-bottom: var(--spacing-lg);
  font-weight: 700;
  font-size: 28px;
  color: var(--color-dark-gray);
}

.tech-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: var(--spacing-md);
  text-align: center;
}

.tech-item {
  padding: var(--spacing-md);
  border-radius: var(--radius-sm);
  transition: all var(--transition-normal);
}

.tech-item:hover {
  background: var(--color-light-gray);
}

.tech-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  margin-bottom: var(--spacing-xs);
  color: white;
}

.tech-badge.backend {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.tech-badge.frontend {
  background: linear-gradient(135deg, #11998e 0%, #38ef7d 100%);
}

.tech-badge.ai {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.tech-badge.storage {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.tech-item h4 {
  margin: var(--spacing-xs) 0;
  font-size: 16px;
}

.tech-item p {
  color: var(--color-medium-gray);
  font-size: 13px;
  margin: 0;
}

/* 动画 */
@keyframes float {
  0%, 100% {
    transform: translateY(0px) rotate(0deg);
  }
  50% {
    transform: translateY(-15px) rotate(5deg);
  }
}

/* 响应式设计 */
@media (max-width: 768px) {
  .hero h1 {
    font-size: 32px;
  }

  .hero p {
    font-size: 16px;
  }

  .btn-primary, .btn-secondary {
    padding: 12px 24px;
    font-size: 14px;
    margin: var(--spacing-xs) 0;
    width: 100%;
  }

  .hero-actions {
    display: flex;
    flex-direction: column;
    gap: var(--spacing-sm);
  }

  .floating-doc {
    display: none;
  }
}

@media (max-width: 480px) {
  .hero {
    min-height: 400px;
  }

  .section-title {
    font-size: 24px;
  }

  .tech-grid {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
