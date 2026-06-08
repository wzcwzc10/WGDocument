<template>
  <div class="knowledge-base-list">
    <h1 class="page-title">知识库管理</h1>
    
    <!-- 操作按钮区 -->
    <div class="action-bar">
      <el-button type="primary" @click="handleCreate" class="create-button">
        <el-icon-plus /> 创建知识库
      </el-button>
      <el-input
        v-model="searchQuery"
        placeholder="搜索知识库名称"
        clearable
        class="search-input"
      />
    </div>

    <!-- 知识库列表 -->
    <div class="knowledge-base-cards">
      <el-card
        v-for="item in filteredKnowledgeBases"
        :key="item.id"
        class="knowledge-base-card"
        @click="handleRowClick(item)"
      >
        <template #header>
          <div class="card-header">
            <h3 class="card-title">{{ item.name }}</h3>
            <el-tag :type="item.status === 0 ? 'success' : 'danger'" class="status-tag">
              {{ item.status === 0 ? '正常' : '停用' }}
            </el-tag>
          </div>
        </template>
        <div class="card-body">
          <p class="card-description">{{ item.description || '无描述' }}</p>
          <div class="card-meta">
            <span class="meta-item">
              <el-icon-document /> {{ item.documentCount }} 文档
            </span>
            <span class="meta-item">
              {{ item.createTime }}
            </span>
          </div>
          <div class="card-actions">
            <el-button
              type="primary"
              size="small"
              @click.stop="handleEdit(item)"
              class="action-button edit-button"
            >
              编辑
            </el-button>
            <el-button
              type="success"
              size="small"
              @click.stop="handleDetail(item)"
              class="action-button detail-button"
            >
              详情
            </el-button>
            <el-button
              type="danger"
              size="small"
              @click.stop="handleDelete(item)"
              class="action-button delete-button"
            >
              删除
            </el-button>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 无数据提示 -->
    <div v-if="filteredKnowledgeBases.length === 0" class="no-data">
      <el-empty description="暂无知识库" />
    </div>

    <!-- 分页 -->
    <div class="pagination">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        :total="knowledgeBases.length"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { getUserKnowledgeBases, deleteKnowledgeBase } from '../api/knowledgebase';
import type { KnowledgeBase } from '../api/knowledgebase';
import {
  Plus as ElIconPlus,
  Document as ElIconDocument,
} from '@element-plus/icons-vue';

// 路由实例
const router = useRouter();

// 数据
const knowledgeBases = ref<KnowledgeBase[]>([]);
const searchQuery = ref('');
const currentPage = ref(1);
const pageSize = ref(10);

// 计算属性：过滤后的知识库列表
const filteredKnowledgeBases = computed(() => {
  let filtered = [...knowledgeBases.value];
  
  // 搜索过滤
  if (searchQuery.value) {
    const query = searchQuery.value.toLowerCase();
    filtered = filtered.filter(item => 
      item.name.toLowerCase().includes(query)
    );
  }
  
  // 分页
  const startIndex = (currentPage.value - 1) * pageSize.value;
  const endIndex = startIndex + pageSize.value;
  return filtered.slice(startIndex, endIndex);
});

// 生命周期钩子：组件挂载时获取知识库列表
onMounted(() => {
  loadKnowledgeBases();
});

// 加载知识库列表
const loadKnowledgeBases = async () => {
  try {
    knowledgeBases.value = await getUserKnowledgeBases();
  } catch (error) {
    console.error('Failed to load knowledge bases:', error);
    ElMessage.error('加载知识库列表失败');
  }
};

// 处理创建知识库
const handleCreate = () => {
  router.push('/knowledgebase/create');
};

// 处理编辑知识库
const handleEdit = (row: KnowledgeBase) => {
  router.push(`/knowledgebase/edit/${row.id}`);
};

// 处理查看知识库详情
const handleDetail = (row: KnowledgeBase) => {
  router.push(`/knowledgebase/${row.id}`);
};

// 处理删除知识库
const handleDelete = async (row: KnowledgeBase) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除知识库 "${row.name}" 吗？删除后无法恢复。`,
      '删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
    );
    
    const success = await deleteKnowledgeBase(row.id);
    if (success) {
      ElMessage.success('删除成功');
      // 重新加载列表
      await loadKnowledgeBases();
    } else {
      ElMessage.error('删除失败');
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('Failed to delete knowledge base:', error);
      ElMessage.error('删除失败');
    }
  }
};

// 处理行点击
const handleRowClick = (row: KnowledgeBase) => {
  router.push(`/knowledgebase/${row.id}`);
};

// 分页相关
const handleSizeChange = (newSize: number) => {
  pageSize.value = newSize;
  currentPage.value = 1;
};

const handleCurrentChange = (newPage: number) => {
  currentPage.value = newPage;
};
</script>

<style scoped>
.knowledge-base-list {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.page-title {
  font-size: 28px;
  font-weight: 600;
  color: #333333;
  margin-bottom: 30px;
  background: linear-gradient(135deg, #533483, #e94560);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.action-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding: 20px;
  background: #f5f5f5;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.create-button {
  background: linear-gradient(135deg, #533483, #e94560);
  border: none;
  padding: 12px 32px;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  transition: all 0.3s ease;
}

.create-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.2);
}

.search-input {
  width: 300px;
  border-radius: 8px;
  border: 1px solid #e0e0e0;
  transition: all 0.3s ease;
}

.search-input:focus {
  border-color: #533483;
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.2);
}

.knowledge-base-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
  gap: 24px;
  margin-bottom: 30px;
}

.knowledge-base-card {
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  transition: all 0.3s ease;
  cursor: pointer;
  overflow: hidden;
}

.knowledge-base-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 16px;
}

.card-title {
  font-size: 20px;
  font-weight: 600;
  color: #333333;
  margin: 0;
}

.status-tag {
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 12px;
}

.card-body {
  padding: 16px;
}

.card-description {
  font-size: 14px;
  color: #666666;
  line-height: 1.5;
  margin-bottom: 16px;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-meta {
  display: flex;
  gap: 20px;
  margin-bottom: 20px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
}

.meta-item {
  font-size: 12px;
  color: #999999;
  display: flex;
  align-items: center;
  gap: 6px;
}

.card-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.action-button {
  padding: 6px 16px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.edit-button {
  background: linear-gradient(135deg, #533483, #e94560);
  border: none;
}

.edit-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.detail-button {
  border: 2px solid #533483;
  color: #533483;
  background: transparent;
}

.detail-button:hover {
  background: #533483;
  color: #ffffff;
}

.delete-button {
  border: 2px solid #e94560;
  color: #e94560;
  background: transparent;
}

.delete-button:hover {
  background: #e94560;
  color: #ffffff;
}

.no-data {
  padding: 60px 0;
  text-align: center;
}

.pagination {
  margin-top: 30px;
  text-align: right;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .knowledge-base-list {
    padding: 10px;
  }
  
  .page-title {
    font-size: 24px;
  }
  
  .action-bar {
    flex-direction: column;
    gap: 16px;
    align-items: stretch;
  }
  
  .search-input {
    width: 100%;
  }
  
  .knowledge-base-cards {
    grid-template-columns: 1fr;
  }
  
  .card-actions {
    flex-direction: column;
  }
  
  .action-button {
    width: 100%;
  }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .knowledge-base-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
