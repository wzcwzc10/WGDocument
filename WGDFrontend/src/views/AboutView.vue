<template>
  <div class="about-container">
    <div class="about-content">
      <!-- 项目标题 -->
      <h1 class="project-title">基于Spring生态的智能文档管理系统</h1>
      <div class="info-cards">
        <div class="card">
          <h3>👤 作者</h3>
          <p>魏志超</p>
          <span class="tag">网络工程 2204</span>
        </div>
        <div class="card">
          <span class="tag">计算机科学与技术系</span>
        </div>
      </div>

      <div class="tech-stack">
        <h2>🛠️ 核心技术栈</h2>
        <div class="tags-group">
          <span class="tech-tag">Spring Boot</span>
          <span class="tech-tag">Spring AI</span>
          <span class="tech-tag">MyBatis-Plus</span>
          <span class="tech-tag">Vue 3</span>
          <span class="tech-tag">TypeScript</span>
          <span class="tech-tag">Element Plus</span>
          <span class="tech-tag">PostgreSQL (PGVector)</span>
        </div>
      </div>

      <div class="description">
        <h2>📝 项目简介</h2>
        <p>
          本项目旨在构建一套基于 Spring 生态的全生命周期智能文档系统。
          面向企业、法律、科研及人力等领域，解决海量复杂文档的管理难题。
          系统集成了文档解析、向量化存储、智能检索及基于 RAG 架构的自然语言问答功能，
          实现了从文档上传到智能交互的闭环管理。
        </p>
      </div>
      
      <div class="footer">
        <p>© 2026 魏志超 | 版权所有</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.about-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f5f7fa;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', Arial, sans-serif;
  padding: 20px;
  box-sizing: border-box;
}

.about-content {
  background: #ffffff;
  padding: 40px;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  max-width: 900px;
  width: 100%;
  text-align: center;
}

/* 标题样式 */
.project-title {
  color: #409EFF;
  font-size: 2.2rem;
  margin-bottom: 10px;
  font-weight: 700;
}

.project-subtitle {
  color: #909399;
  font-size: 1.1rem;
  margin-bottom: 40px;
  letter-spacing: 1px;
}

/* 卡片布局 */
.info-cards {
  display: flex;
  justify-content: space-around;
  flex-wrap: wrap;
  gap: 20px;
  margin-bottom: 40px;
}

.card {
  background: #f9fafc;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 20px;
  flex: 1;
  min-width: 200px;
  transition: transform 0.3s ease;
}

.card:hover {
  transform: translateY(-5px);
  border-color: #409EFF;
}

.card h3 {
  font-size: 1rem;
  color: #606266;
  margin-bottom: 10px;
}

.card p {
  font-size: 1.2rem;
  font-weight: bold;
  color: #303133;
  margin: 5px 0;
}

.tag {
  display: inline-block;
  background: #ecf5ff;
  color: #409EFF;
  font-size: 0.8rem;
  padding: 2px 8px;
  border-radius: 4px;
  margin-top: 5px;
}

/* 技术栈部分 */
.tech-stack {
  margin-bottom: 40px;
  text-align: left;
}

.tech-stack h2 {
  font-size: 1.5rem;
  color: #303133;
  margin-bottom: 20px;
  border-left: 4px solid #409EFF;
  padding-left: 10px;
}

.tags-group {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}

.tech-tag {
  background: #f0f9eb;
  color: #67c23a;
  border: 1px solid #e1f3d8;
  padding: 8px 16px;
  border-radius: 20px;
  font-size: 0.9rem;
  font-weight: 500;
}

/* 描述部分 */
.description {
  text-align: left;
  background: #fdfdfd;
  padding: 20px;
  border-radius: 8px;
  border: 1px dashed #dcdfe6;
}

.description h2 {
  font-size: 1.5rem;
  color: #303133;
  margin-bottom: 15px;
  border-left: 4px solid #67c23a;
  padding-left: 10px;
}

.description p {
  line-height: 1.8;
  color: #606266;
  font-size: 1rem;
  text-align: justify;
}

.footer {
  margin-top: 40px;
  border-top: 1px solid #ebeef5;
  padding-top: 20px;
  color: #c0c4cc;
  font-size: 0.85rem;
}

/* 响应式适配 - 对应您提供的媒体查询逻辑并增强 */
@media (min-width: 1024px) {
  .about-container {
    /* 保持全屏居中 */
    min-height: 100vh;
    display: flex;
    align-items: center;
  }
  
  .about-content {
    padding: 60px;
  }

  .project-title {
    font-size: 2.5rem;
  }
}

@media (max-width: 768px) {
  .info-cards {
    flex-direction: column;
  }
  
  .card {
    width: 100%;
    box-sizing: border-box;
  }
  
  .project-title {
    font-size: 1.8rem;
  }
}
</style>