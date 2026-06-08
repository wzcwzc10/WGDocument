<template>
  <div class="knowledge-base-detail">
    <h1 class="page-title">知识库详情</h1>
    
    <!-- 加载状态 -->
    <el-skeleton v-if="isLoading" :rows="10" animated />
    
    <div v-else>
      <!-- 知识库基本信息 -->
      <el-card class="info-card">
        <template #header>
          <div class="card-header">
            <h2 class="card-title">基本信息</h2>
            <el-button type="primary" size="small" @click="handleEdit" class="edit-button">
              编辑
            </el-button>
          </div>
        </template>
        
        <div class="info-content">
          <div class="info-grid">
            <div class="info-item">
              <span class="label">知识库名称：</span>
              <span class="value">{{ knowledgeBase.name }}</span>
            </div>
            <div class="info-item">
              <span class="label">状态：</span>
              <el-tag :type="knowledgeBase.status === 0 ? 'success' : 'danger'" class="status-tag">
                {{ knowledgeBase.status === 0 ? '正常' : '停用' }}
              </el-tag>
            </div>
            <div class="info-item">
              <span class="label">文档数量：</span>
              <span class="value">{{ knowledgeBase.documentCount }}</span>
            </div>
            <div class="info-item">
              <span class="label">创建时间：</span>
              <span class="value">{{ knowledgeBase.createTime }}</span>
            </div>
            <div class="info-item full-width">
              <span class="label">描述：</span>
              <span class="value">{{ knowledgeBase.description || '无' }}</span>
            </div>
          </div>
        </div>
      </el-card>
      
      <!-- 文档管理 -->
      <el-card class="document-card" style="margin-top: 30px;">
        <template #header>
          <div class="card-header">
            <h2 class="card-title">文档管理</h2>
            <el-button type="primary" size="small" @click="showAddDocumentDialog = true" class="add-button">
              添加文档
            </el-button>
          </div>
        </template>
        
        <!-- 文档列表 -->
        <div class="document-list">
          <el-card
            v-for="doc in paginatedDocuments"
            :key="doc.id"
            class="document-item-card"
          >
            <div class="document-item">
              <div class="document-info">
                <h3 class="document-title">{{ doc.fileName }}</h3>
                <div class="document-meta">
                  <span class="meta-item">
                    <el-icon-document /> {{ doc.fileType }}
                  </span>
                  <span class="meta-item">
                    <el-icon-edit /> {{ doc.wordCount }} 字
                  </span>
                  <span class="meta-item">
                    {{ doc.createTime }}
                  </span>
                </div>
              </div>
              <el-button
                type="danger"
                size="small"
                @click="handleRemoveDocument(doc.id)"
                class="remove-button"
              >
                移除
              </el-button>
            </div>
          </el-card>
        </div>
        
        <!-- 无文档提示 -->
        <div v-if="documents.length === 0" class="no-documents">
          <el-empty description="暂无文档" />
        </div>
        
        <!-- 分页 -->
        <div class="pagination" v-if="documents.length > 0">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            :total="documents.length"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
          />
        </div>
      </el-card>

      <!-- 智能问答 -->
      <el-card class="qa-card" style="margin-top: 30px;">
        <template #header>
          <div class="card-header">
            <h2 class="card-title">智能问答</h2>
            <span class="qa-tip">基于知识库内容的AI问答</span>
          </div>
        </template>
        
        <!-- 聊天历史 -->
        <div class="chat-history">
          <div
            v-for="(message, index) in chatHistory"
            :key="index"
            :class="['message', message.type === 'user' ? 'user' : 'ai']"
          >
            <div class="message-content">
              <div class="message-header">
                <span class="message-author">{{ message.type === 'user' ? '我' : 'AI' }}</span>
                <span class="message-time">{{ message.time }}</span>
              </div>
              <div class="message-text">{{ message.content }}</div>
              <div v-if="message.type === 'ai' && message.sources" class="message-sources">
                <el-divider content-position="left">参考来源</el-divider>
                <div v-for="(source, sourceIndex) in message.sources" :key="sourceIndex" class="source-item">
                  {{ source }}
                </div>
              </div>
            </div>
          </div>
        </div>
        
        <!-- 输入区域 -->
        <div class="qa-input">
          <el-input
            v-model="qaQuestion"
            placeholder="输入您的问题..."
            type="textarea"
            :rows="2"
            @keyup.enter.exact="handleAsk"
            class="qa-textarea"
          />
          <div class="qa-actions">
            <el-button type="primary" @click="handleAsk" :loading="qaLoading" class="send-button">
              发送
            </el-button>
            <el-button @click="clearChatHistory" class="clear-button">
              清空历史
            </el-button>
          </div>
        </div>
      </el-card>
      
      <!-- 添加文档对话框 -->
      <el-dialog
        v-model="showAddDocumentDialog"
        title="添加文档"
        width="60%"
        class="add-document-dialog"
      >
        <el-form :model="addDocumentForm">
          <el-form-item label="选择文档">
            <el-transfer
              v-model="addDocumentForm.documentIds"
              :data="availableDocuments"
              :titles="['可选文档', '已选文档']"
              :props="{ key: 'id', label: 'fileName' }"
              filterable
              :filter-method="filterDocument"
              class="document-transfer"
            />
          </el-form-item>
        </el-form>
        
        <template #footer>
          <span class="dialog-footer">
            <el-button @click="showAddDocumentDialog = false" class="dialog-cancel-button">取消</el-button>
            <el-button type="primary" @click="handleAddDocuments" :loading="isAddingDocuments" class="dialog-confirm-button">
              确定
            </el-button>
          </span>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { 
  getKnowledgeBaseDetail, 
  getDocumentsInKnowledgeBase, 
  removeDocumentFromKnowledgeBase, 
  addDocumentsToKnowledgeBase,
  askKnowledgeBase
} from '../api/knowledgebase';
import type { KnowledgeBase } from '../api/knowledgebase';
import { queryDocumentList } from '../api/document';
import {
  Document as ElIconDocument,
  Edit as ElIconEdit,
} from '@element-plus/icons-vue';

// 路由实例
const router = useRouter();
const route = useRoute();

// 加载状态
const isLoading = ref(true);
const isAddingDocuments = ref(false);

// 分页
const currentPage = ref(1);
const pageSize = ref(10);

// 数据
const knowledgeBase = ref<KnowledgeBase>({
  id: 0,
  name: '',
  description: '',
  userId: 0,
  userName: '',
  status: 0,
  documentCount: 0,
  createTime: '',
  updateTime: ''
});

// 知识库文档列表
const documents = ref<any[]>([]);

// 可选文档列表
const availableDocuments = ref<any[]>([]);

// 添加文档表单
const addDocumentForm = reactive({
  documentIds: [] as number[]
});

// 对话框状态
const showAddDocumentDialog = ref(false);

// 智能问答相关
const qaQuestion = ref('');
const qaLoading = ref(false);
const chatHistory = ref<any[]>([]);

// 计算属性：分页后的文档列表
const paginatedDocuments = computed(() => {
  const startIndex = (currentPage.value - 1) * pageSize.value;
  const endIndex = startIndex + pageSize.value;
  return documents.value.slice(startIndex, endIndex);
});

// 生命周期钩子：组件挂载时获取知识库详情
onMounted(() => {
  const knowledgeBaseId = Number(route.params.id);
  if (knowledgeBaseId) {
    loadKnowledgeBaseDetail(knowledgeBaseId);
  } else {
    ElMessage.error('无效的知识库ID');
    router.back();
  }
});

// 加载知识库详情
const loadKnowledgeBaseDetail = async (knowledgeBaseId: number) => {
  try {
    isLoading.value = true;
    
    // 并行加载知识库详情和文档列表
    const [knowledgeBaseRes, documentIdsRes] = await Promise.all([
      getKnowledgeBaseDetail(knowledgeBaseId),
      getDocumentsInKnowledgeBase(knowledgeBaseId)
    ]);
    
    knowledgeBase.value = knowledgeBaseRes;
    
    // 获取所有可选文档
    // 注意：后端限制pageSize不能超过20
    const allDocumentsRes = await queryDocumentList({ page: 1, pageSize: 20 });
    // 修复：正确访问文档列表路径 allDocumentsRes.data.data.list
    const documentList = allDocumentsRes.data.data?.list || [];
    availableDocuments.value = documentList;
    
    // 过滤出知识库中的文档
    documents.value = documentList.filter((doc: any) => 
      documentIdsRes.includes(doc.id)
    );
  } catch (error) {
    console.error('Failed to load knowledge base detail:', error);
    ElMessage.error('加载知识库详情失败');
    router.back();
  } finally {
    isLoading.value = false;
  }
};

// 处理编辑
const handleEdit = () => {
  router.push(`/knowledgebase/edit/${knowledgeBase.value.id}`);
};

// 处理移除文档
const handleRemoveDocument = async (documentId: number) => {
  try {
    await ElMessageBox.confirm(
      '确定要从知识库中移除该文档吗？',
      '移除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
    );
    
    const success = await removeDocumentFromKnowledgeBase(knowledgeBase.value.id, documentId);
    if (success) {
      ElMessage.success('移除成功');
      // 重新加载文档列表
      await loadKnowledgeBaseDetail(knowledgeBase.value.id);
    } else {
      ElMessage.error('移除失败');
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('Failed to remove document:', error);
      ElMessage.error('移除失败');
    }
  }
};

// 处理添加文档
const handleAddDocuments = async () => {
  try {
    isAddingDocuments.value = true;
    
    if (addDocumentForm.documentIds.length === 0) {
      ElMessage.warning('请选择要添加的文档');
      return;
    }
    
    const success = await addDocumentsToKnowledgeBase({
      knowledgeBaseId: knowledgeBase.value.id,
      documentIds: addDocumentForm.documentIds
    });
    
    if (success) {
      ElMessage.success('添加成功');
      showAddDocumentDialog.value = false;
      // 清空选择
      addDocumentForm.documentIds = [];
      // 重新加载文档列表
      await loadKnowledgeBaseDetail(knowledgeBase.value.id);
    } else {
      ElMessage.error('添加失败');
    }
  } catch (error) {
    console.error('Failed to add documents:', error);
    ElMessage.error('添加失败');
  } finally {
    isAddingDocuments.value = false;
  }
};

// 文档过滤方法
const filterDocument = (query: string, item: any) => {
  return item.fileName.toLowerCase().includes(query.toLowerCase());
};

// 分页相关
const handleSizeChange = (newSize: number) => {
  pageSize.value = newSize;
  currentPage.value = 1;
};

const handleCurrentChange = (newPage: number) => {
  currentPage.value = newPage;
};

// 智能问答相关
const handleAsk = async () => {
  if (!qaQuestion.value.trim()) {
    ElMessage.warning('请输入问题');
    return;
  }
  
  try {
    qaLoading.value = true;
    
    // 添加用户问题到聊天历史
    chatHistory.value.push({
      type: 'user',
      content: qaQuestion.value.trim(),
      time: new Date().toLocaleString()
    });
    
    // 调用API获取回答
    const result = await askKnowledgeBase(knowledgeBase.value.id, qaQuestion.value.trim());
    
    // 添加AI回答到聊天历史
    chatHistory.value.push({
      type: 'ai',
      content: result.answer,
      time: new Date().toLocaleString(),
      sources: result.context || []
    });
    
    // 清空输入框
    qaQuestion.value = '';
  } catch (error) {
    console.error('Failed to ask knowledge base:', error);
    ElMessage.error('问答失败，请稍后重试');
    
    // 添加错误消息到聊天历史
    chatHistory.value.push({
      type: 'ai',
      content: '问答失败，请稍后重试',
      time: new Date().toLocaleString()
    });
  } finally {
    qaLoading.value = false;
  }
};

const clearChatHistory = () => {
  chatHistory.value = [];
};
</script>

<style scoped>
.knowledge-base-detail {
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

.info-card {
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  transition: all 0.3s ease;
}

.info-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

.document-card {
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  transition: all 0.3s ease;
}

.document-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

.qa-card {
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  transition: all 0.3s ease;
}

.qa-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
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

.qa-tip {
  font-size: 12px;
  color: #999;
  margin-left: 10px;
}

.edit-button {
  background: linear-gradient(135deg, #533483, #e94560);
  border: none;
  border-radius: 6px;
  padding: 6px 16px;
  font-size: 12px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.edit-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.add-button {
  background: linear-gradient(135deg, #533483, #e94560);
  border: none;
  border-radius: 6px;
  padding: 6px 16px;
  font-size: 12px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.add-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.info-content {
  padding: 20px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.info-item.full-width {
  grid-column: 1 / -1;
}

.label {
  font-weight: 600;
  color: #666666;
  font-size: 14px;
}

.value {
  font-size: 16px;
  color: #333333;
  line-height: 1.5;
}

.status-tag {
  font-size: 12px;
  padding: 0 4px;
  border-radius: 6px;
  min-width: 28px;
  text-align: center;
  line-height: 1.2;
  display: inline-block;
  white-space: nowrap;
  height: 20px;
  line-height: 20px;
}

.status-tag :deep(.el-tag__content) {
  padding: 0;
  font-size: 12px;
  line-height: 1;
  height: 18px;
  line-height: 18px;
}

.status-tag :deep(.el-tag__close) {
  display: none;
}

.document-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 16px;
  margin: 20px 0;
}

.document-item-card {
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  transition: all 0.3s ease;
  overflow: hidden;
}

.document-item-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

.document-item {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.document-info {
  flex: 1;
}

.document-title {
  font-size: 16px;
  font-weight: 600;
  color: #333333;
  margin: 0 0 8px 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.document-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.meta-item {
  font-size: 12px;
  color: #999999;
  display: flex;
  align-items: center;
  gap: 4px;
}

.meta-item {
  font-size: 12px;
  color: #999999;
  display: flex;
  align-items: center;
  gap: 4px;
  line-height: 1;
}

/* 确保文本部分显示正常 */
.meta-item {
  font-size: 12px;
  color: #999999;
  display: flex;
  align-items: center;
  gap: 4px;
  line-height: 1;
}

.remove-button {
  border: 2px solid #e94560;
  color: #e94560;
  background: transparent;
  border-radius: 6px;
  padding: 4px 12px;
  font-size: 12px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.remove-button:hover {
  background: #e94560;
  color: #ffffff;
}

.no-documents {
  padding: 60px 0;
  text-align: center;
}

.pagination {
  margin-top: 30px;
  text-align: right;
}

/* 智能问答样式 */
.chat-history {
  max-height: 400px;
  overflow-y: auto;
  margin: 20px 0;
  padding: 20px;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  background-color: #f9f9f9;
}

.message {
  margin-bottom: 20px;
}

.message.user {
  text-align: right;
}

.message.ai {
  text-align: left;
}

.message-content {
  display: inline-block;
  max-width: 80%;
  padding: 16px;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.message.user .message-content {
  background: linear-gradient(135deg, #533483, #e94560);
  color: #ffffff;
  border: none;
}

.message.ai .message-content {
  background-color: #ffffff;
  border: 1px solid #e0e0e0;
}

.message-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 12px;
  color: #999;
}

.message.user .message-header {
  color: rgba(255, 255, 255, 0.8);
}

.message-text {
  font-size: 14px;
  line-height: 1.6;
}

.message-sources {
  margin-top: 12px;
  font-size: 12px;
  color: #666;
}

.source-item {
  margin-top: 8px;
  padding-left: 12px;
  border-left: 2px solid #533483;
  line-height: 1.4;
}

.qa-input {
  margin-top: 20px;
}

.qa-textarea {
  border-radius: 8px;
  border: 1px solid #e0e0e0;
  transition: all 0.3s ease;
  resize: vertical;
}

.qa-textarea:focus {
  border-color: #533483;
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.2);
}

.qa-actions {
  margin-top: 16px;
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.send-button {
  background: linear-gradient(135deg, #533483, #e94560);
  border: none;
  border-radius: 6px;
  padding: 8px 24px;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.send-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.clear-button {
  border: 2px solid #533483;
  color: #533483;
  background: transparent;
  border-radius: 6px;
  padding: 8px 24px;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.clear-button:hover {
  background: #533483;
  color: #ffffff;
}

/* 添加文档对话框样式 */
.add-document-dialog {
  border-radius: 12px;
  overflow: hidden;
}

.document-transfer {
  height: 400px;
}

.dialog-footer {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.dialog-cancel-button {
  border: 2px solid #533483;
  color: #533483;
  background: transparent;
  border-radius: 6px;
  padding: 8px 24px;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.dialog-cancel-button:hover {
  background: #533483;
  color: #ffffff;
}

.dialog-confirm-button {
  background: linear-gradient(135deg, #533483, #e94560);
  border: none;
  border-radius: 6px;
  padding: 8px 24px;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.dialog-confirm-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .knowledge-base-detail {
    padding: 10px;
  }
  
  .page-title {
    font-size: 24px;
  }
  
  .info-grid {
    grid-template-columns: 1fr;
  }
  
  .document-list {
    grid-template-columns: 1fr;
  }
  
  .document-item {
    flex-direction: column;
    align-items: stretch;
  }
  
  .remove-button {
    align-self: flex-start;
  }
  
  .qa-actions {
    flex-direction: column;
  }
  
  .send-button,
  .clear-button {
    width: 100%;
  }
  
  .dialog-footer {
    flex-direction: column;
  }
  
  .dialog-cancel-button,
  .dialog-confirm-button {
    width: 100%;
  }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .document-list {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .info-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
