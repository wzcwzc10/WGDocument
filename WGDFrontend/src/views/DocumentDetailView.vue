<template>
  <div class="document-detail">
    <h2 class="page-title">文档详情</h2>
    
    <div class="detail-header">
      <div class="document-info">
        <h3>{{ document?.fileName }}</h3>
        <div class="info-meta">
          <span class="meta-item">文件类型: {{ document?.fileType }}</span>
          <span class="meta-item">文件大小: {{ formatFileSize(document?.fileSize || 0) }}</span>
          <span class="meta-item">字数: {{ document?.wordCount || 0 }}</span>
          <span class="meta-item">上传时间: {{ formatDate(document?.createTime) }}</span>
        </div>
      </div>
      <div class="detail-actions">
        <el-button type="primary" @click="handleDownload">
          <el-icon><download /></el-icon> 下载
        </el-button>
        <el-button type="success" @click="debouncedExtractInfo" :loading="extracting" :disabled="extracting">
          <el-icon><edit-pen /></el-icon> 提取信息
        </el-button>
      </div>
    </div>
    
    <el-tabs v-model="activeTab" type="card">
      <!-- 文档内容 -->
      <el-tab-pane label="文档内容" name="content">
        <div class="content-header" v-if="!loading && document?.content">
          <div class="content-actions">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索文档内容..."
              clearable
              prefix-icon="Search"
              style="width: 300px; margin-right: 12px;"
            />
            <el-button
              type="primary"
              @click="handleCopyContent"
              :loading="copying"
            >
              <el-icon><DocumentCopy /></el-icon>
              复制全部
            </el-button>
          </div>
        </div>
        <div v-if="loading" class="loading-container">
          <el-skeleton :rows="10" animated />
        </div>
        <div v-else-if="document?.content" class="document-content">
          <div 
            class="content-paragraph"
            v-for="(paragraph, index) in filteredContent" 
            :key="index"
          >
            <div v-if="paragraph.match" class="highlight">{{ paragraph.text }}</div>
            <div v-else>{{ paragraph.text }}</div>
          </div>
          <div v-if="searchKeyword && filteredContent.length === 0" class="search-no-result">
            <el-empty description="未找到匹配内容" />
          </div>
        </div>
        <div v-else class="empty-content">
          <el-empty description="暂无文档内容">
            <el-button v-if="document?.parseStatus === 1" type="info" disabled>
              <el-icon class="is-loading"><Loading /></el-icon>
              文档正在解析中...
            </el-button>
            <el-button v-else-if="document?.parseStatus === 3" type="danger" disabled>
              文档解析失败
            </el-button>
          </el-empty>
        </div>
      </el-tab-pane>
      
      <!-- 智能问答 -->
      <el-tab-pane label="智能问答" name="ask">
        <div class="chat-container">
          <div class="chat-messages" ref="chatMessagesRef">
            <div 
              v-for="(message, index) in chatMessages" 
              :key="index" 
              :class="['chat-message', message.type]"
            >
              <div class="message-content">{{ message.content }}</div>
              <div v-if="message.source" class="message-source">
                <span class="source-label">参考来源:</span>
                <div class="source-content">{{ message.source }}</div>
              </div>
            </div>
          </div>
          <div class="chat-input-area">
            <el-input
              v-model="currentQuestion"
              placeholder="请输入您的问题..."
              :rows="2"
              type="textarea"
              resize="none"
              @keyup.enter.ctrl="handleAsk"
            >
              <template #append>
                <el-button 
                  type="primary" 
                  @click="handleAsk" 
                  :disabled="!currentQuestion.trim() || asking"
                >
                  <el-icon v-if="!asking"><send /></el-icon>
                  <el-icon v-else class="is-loading"><loading /></el-icon>
                  发送
                </el-button>
              </template>
            </el-input>
            <div class="input-hint">按 Ctrl+Enter 发送</div>
          </div>
        </div>
      </el-tab-pane>
      
      <!-- 关键信息 -->
      <el-tab-pane label="关键信息" name="info">
        <div v-if="extractedInfo.length > 0" class="extracted-info">
          <el-descriptions :column="2" border>
            <el-descriptions-item 
              v-for="(info, index) in extractedInfo" 
              :key="index"
              :label="info.fieldName"
            >
              {{ info.fieldValue }}
            </el-descriptions-item>
          </el-descriptions>
        </div>
        <div v-else class="empty-info">
          <el-empty description="暂无提取的关键信息">
          </el-empty>
        </div>
      </el-tab-pane>
      
      <!-- 图片管理（仅图片类型文档显示） -->
      <el-tab-pane v-if="isImageDocument" label="图片管理" name="image">
        <div class="image-manage-section">
          <div class="image-preview-large">
            <el-skeleton v-if="imageLoading" animated class="skeleton-image" />
            <img v-else :src="imageBase64Url" :alt="document?.fileName" class="large-image" />
          </div>
          
          <div class="image-actions-section">
            <h4>图片操作</h4>
            <el-button type="success" @click="handleCopyImageUrl" :loading="copyingImageUrl">
              <el-icon><DocumentCopy /></el-icon> 复制图片URL
            </el-button>
            <el-button type="warning" @click="handleCompressImage" :loading="compressingImage">
              <el-icon><Refresh /></el-icon> 压缩图片
            </el-button>
            <el-button type="primary" @click="handleOcrRecognize" :loading="recognizingOcr">
              <el-icon><Search /></el-icon> OCR识别
            </el-button>
          </div>
          
          <div class="image-info-section" v-if="imageInfo">
            <h4>图片信息</h4>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="图片宽度">{{ imageInfo.width }}px</el-descriptions-item>
              <el-descriptions-item label="图片高度">{{ imageInfo.height }}px</el-descriptions-item>
              <el-descriptions-item label="原始大小">{{ formatFileSize(imageInfo.fileSize) }}</el-descriptions-item>
              <el-descriptions-item label="压缩状态">{{ getCompressStatusText(imageInfo.compressStatus) }}</el-descriptions-item>
              <el-descriptions-item label="压缩后大小" v-if="imageInfo.compressFileSize">{{ formatFileSize(imageInfo.compressFileSize) }}</el-descriptions-item>
              <el-descriptions-item label="引用URL" v-if="imageInfo.referenceUrl">
                <el-input v-model="imageInfo.referenceUrl" readonly placeholder="暂无引用URL" clearable>
                  <template #append>
                    <el-button type="text" @click="handleCopyImageUrl">
                      <el-icon><DocumentCopy /></el-icon>
                    </el-button>
                  </template>
                </el-input>
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, nextTick } from 'vue';
import { useRoute } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Download, EditPen, ChatRound, Loading, DocumentCopy, Search, Refresh } from '@element-plus/icons-vue';
import request from '../request';
import { getDocumentDetail, askDocument, extractDocumentInfo, downloadDocument, triggerOcrRecognize, getExtractedInfo, getChatHistory } from '../api/document';
import type { Document } from '../api/document';

const route = useRoute();
const documentId = computed(() => Number(route.params.id));
const activeTab = ref(route.query.tab === 'ask' ? 'ask' : 'content');

const document = ref<Document | null>(null);
const loading = ref(false);
const asking = ref(false);
const copying = ref(false);
const extracting = ref(false);
const currentQuestion = ref('');
const searchKeyword = ref('');
const chatMessages = ref<Array<{ type: 'user' | 'ai'; content: string; source?: string }>>([]);
const extractedInfo = ref<Array<{ fieldName: string; fieldValue: string }>>([]);

// 图片管理相关状态
const copyingImageUrl = ref(false);
const compressingImage = ref(false);
const recognizingOcr = ref(false);
const imageLoading = ref(false);
const imageBase64Url = ref('');
const imageInfo = ref<{
  width: number;
  height: number;
  fileSize: number;
  compressStatus: number;
  compressFileSize?: number;
  referenceUrl?: string;
}>({
  width: 0,
  height: 0,
  fileSize: 0,
  compressStatus: 0
});

// 计算属性：判断是否为图片文档
const isImageDocument = computed(() => {
  if (!document.value) return false;
  const imageTypes = ['png', 'jpg', 'jpeg', 'gif', 'webp', 'bmp', 'tiff'];
  return imageTypes.includes(document.value.fileType.toLowerCase());
});

// 格式化文档内容，支持搜索高亮
const filteredContent = computed(() => {
  if (!document.value?.content) {
    return [];
  }
  
  // 按换行符分割段落
  const paragraphs = document.value.content.split(/\n+/).filter(p => p.trim());
  
  if (!searchKeyword.value.trim()) {
    return paragraphs.map(text => ({ text, match: false }));
  }
  
  const keyword = searchKeyword.value.trim();
  return paragraphs.map(text => ({
    text,
    match: text.toLowerCase().includes(keyword.toLowerCase())
  }));
});

// 复制文档内容到剪贴板
const handleCopyContent = async () => {
  if (!document.value?.content) return;
  
  copying.value = true;
  try {
    await navigator.clipboard.writeText(document.value!.content!);
    ElMessage.success('内容已复制到剪贴板');
  } catch (error) {
    // 降级方案
    const textArea = window.document.createElement('textarea');
    textArea.value = document.value!.content!;
    textArea.style.position = 'fixed';
    textArea.style.left = '-9999px';
    window.document.body.appendChild(textArea);
    textArea.select();
    window.document.execCommand('copy');
    window.document.body.removeChild(textArea);
    ElMessage.success('内容已复制到剪贴板');
  } finally {
    copying.value = false;
  }
};

// 格式化文件大小
const formatFileSize = (size: number) => {
  if (size < 1024) {
    return `${size} B`;
  } else if (size < 1024 * 1024) {
    return `${(size / 1024).toFixed(2)} KB`;
  } else {
    return `${(size / (1024 * 1024)).toFixed(2)} MB`;
  }
};

// 格式化日期
const formatDate = (date?: Date) => {
  return date ? new Date(date).toLocaleString() : '';
};

// 加载文档详情
const loadDocumentDetail = async () => {
  loading.value = true;
  try {
    const response = await getDocumentDetail(documentId.value);
    if (response.data.code === 0) {
      document.value = response.data.data;
      // 如果是图片文档，获取图片信息
      if (isImageDocument.value) {
        // 模拟获取图片信息
        await getImageInfo();
      }
    } else {
      ElMessage.error(response.data.message || '获取文档详情失败');
    }
  } catch (error) {
    ElMessage.error('获取文档详情失败');
  } finally {
    loading.value = false;
  }
};

// 下载文档
const handleDownload = async () => {
  if (!document.value) return;
  
  try {
    const response = await downloadDocument(documentId.value);
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const link = window.document.createElement('a');
    link.href = url;
    link.download = document.value.fileName;
    window.document.body.appendChild(link);
    link.click();
    window.document.body.removeChild(link);
    window.URL.revokeObjectURL(url);
    ElMessage.success('文档下载成功');
  } catch (error) {
    console.error('下载失败:', error);
    ElMessage.error('文档下载失败，请稍后重试');
  }
};

// 防抖函数
const debounce = (fn: Function, delay: number) => {
  let timer: number | null = null;
  return (...args: any[]) => {
    if (timer) clearTimeout(timer);
    timer = window.setTimeout(() => {
      fn(...args);
      timer = null;
    }, delay);
  };
};

// 提取关键信息
const handleExtractInfo = async () => {
  if (extracting.value) return;
  
  extracting.value = true;
  try {
    const response = await extractDocumentInfo(documentId.value);
    if (response.data.code === 0) {
      extractedInfo.value = response.data.data || [];
      ElMessage.success('信息提取成功');
      activeTab.value = 'info';
    } else {
      ElMessage.error(response.data.message || '信息提取失败');
    }
  } catch (error) {
    ElMessage.error('信息提取失败');
  } finally {
    extracting.value = false;
  }
};

// 使用防抖包装提取信息函数
const debouncedExtractInfo = debounce(handleExtractInfo, 1000);

// 智能问答
const handleAsk = async () => {
  if (!currentQuestion.value.trim()) return;
  
  const question = currentQuestion.value.trim();
  chatMessages.value.push({ type: 'user', content: question });
  currentQuestion.value = '';
  asking.value = true;
  
  // 滚动到底部
  await nextTick();
  scrollToBottom();
  
  try {
    const response = await askDocument(documentId.value, question);
    if (response.data.code === 0) {
      chatMessages.value.push({
        type: 'ai',
        content: response.data.data.answer,
        source: response.data.data.sourceChunks,
      });
    } else {
      // 检查是否是配额不足错误
      if (response.data.message && response.data.message.includes('配额不足')) {
        ElMessage.error(response.data.message);
        // 从聊天记录中移除刚才的问题
        chatMessages.value.pop();
      } else {
        chatMessages.value.push({
          type: 'ai',
          content: response.data.message || '回答失败，请稍后重试',
        });
      }
    }
  } catch (error: any) {
    if (error.response && error.response.data && error.response.data.message && error.response.data.message.includes('配额不足')) {
      ElMessage.error(error.response.data.message);
      // 从聊天记录中移除刚才的问题
      chatMessages.value.pop();
    } else {
      chatMessages.value.push({
        type: 'ai',
        content: '回答失败，请稍后重试',
      });
    }
  } finally {
    asking.value = false;
    // 滚动到底部
    nextTick().then(() => scrollToBottom());
  }
};

// 滚动到底部
const scrollToBottom = () => {
  const chatContainer = window.document.querySelector('.chat-messages');
  if (chatContainer) {
    chatContainer.scrollTop = chatContainer.scrollHeight;
  }
};

// 页面挂载时加载文档详情
onMounted(() => {
  loadDocumentDetail();
  loadExtractedInfo();
  loadChatHistory();
});

// 加载已提取的关键信息
const loadExtractedInfo = async () => {
  try {
    const response = await getExtractedInfo(documentId.value);
    if (response.data.code === 0 && response.data.data) {
      extractedInfo.value = response.data.data || [];
      console.log('已加载关键信息:', extractedInfo.value);
    }
  } catch (error) {
    console.error('加载关键信息失败:', error);
  }
};

// 加载问答历史记录
const loadChatHistory = async () => {
  try {
    const response = await getChatHistory(documentId.value);
    if (response.data.code === 0 && response.data.data) {
      const history = response.data.data || [];
      const messages: Array<{ type: 'user' | 'ai'; content: string; source?: string }> = [];
      history.forEach((record: any) => {
        messages.push({ type: 'user', content: record.question });
        messages.push({ type: 'ai', content: record.answer, source: record.sourceChunks });
      });
      chatMessages.value = messages;
      console.log('已加载问答历史:', Math.floor(messages.length / 2), '条');
    }
  } catch (error) {
    console.error('加载问答历史失败:', error);
  }
};

// 获取图片信息
const getImageInfo = async () => {
  if (!document.value) return;
  try {
    imageLoading.value = true;
    
    const response = await request.get(`/api/document/preview?id=${documentId.value}`, {
      responseType: 'blob',
    });
    
    const blob = response.data;
    const reader = new FileReader();
    reader.onloadend = () => {
      imageBase64Url.value = reader.result as string;
    };
    reader.readAsDataURL(blob);
    
    imageInfo.value = {
      width: 1920,
      height: 1080,
      fileSize: document.value.fileSize || 0,
      compressStatus: 0,
      referenceUrl: `/api/document/preview?id=${documentId.value}&t=${Date.now()}`
    };
  } catch (error: any) {
    console.error('获取图片信息失败:', error);
    ElMessage.error(error.response?.data?.message || '获取图片信息失败，请稍后重试');
  } finally {
    imageLoading.value = false;
  }
};

// 复制图片URL
const handleCopyImageUrl = async () => {
  if (!document.value || !imageInfo.value.referenceUrl) {
    ElMessage.warning('图片URL不可用');
    return;
  }
  
  copyingImageUrl.value = true;
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(imageInfo.value.referenceUrl);
      ElMessage.success('图片URL已复制到剪贴板');
    } else {
      // 降级方案
      const textArea = window.document.createElement('textarea');
      textArea.value = imageInfo.value.referenceUrl;
      textArea.style.position = 'fixed';
      textArea.style.left = '-9999px';
      textArea.style.top = '-9999px';
      window.document.body.appendChild(textArea);
      textArea.focus();
      textArea.select();
      window.document.execCommand('copy');
      window.document.body.removeChild(textArea);
      ElMessage.success('图片URL已复制到剪贴板');
    }
  } catch (error) {
    console.error('复制图片URL失败:', error);
    ElMessage.error('复制图片URL失败，请稍后重试');
  } finally {
    copyingImageUrl.value = false;
  }
};

// 压缩图片
const handleCompressImage = async () => {
  if (!document.value) return;
  
  compressingImage.value = true;
  try {
    // 模拟压缩图片
    // 实际应该调用后端API压缩图片
    // const response = await compressImageApi(documentId.value);
    // if (response.data.code === 0) {
    //   imageInfo.value = response.data.data;
    //   ElMessage.success('图片压缩成功');
    // }
    
    // 模拟压缩过程
    await new Promise(resolve => setTimeout(resolve, 1500));
    
    // 更新图片信息
    imageInfo.value = {
      ...imageInfo.value,
      compressStatus: 2, // 压缩完成
      compressFileSize: Math.round((imageInfo.value.fileSize || 0) * 0.8), // 模拟压缩后大小
      referenceUrl: `/api/document/preview?id=${documentId.value}&compressed=1&t=${Date.now()}`
    };
    
    ElMessage.success('图片压缩成功');
  } catch (error) {
    console.error('压缩图片失败:', error);
    ElMessage.error('压缩图片失败，请稍后重试');
  } finally {
    compressingImage.value = false;
  }
};

// OCR识别
const handleOcrRecognize = async () => {
  if (!document.value) return;
  
  recognizingOcr.value = true;
  try {
    // 调用OCR识别API
    const response = await triggerOcrRecognize(documentId.value);
    if (response.data.code === 0) {
      // 重新加载文档详情，获取最新的识别结果
      await loadDocumentDetail();
      ElMessage.success('OCR识别成功');
      activeTab.value = 'content'; // 切换到内容标签页查看识别结果
    } else {
      ElMessage.error(response.data.message || 'OCR识别失败');
    }
  } catch (error) {
    console.error('OCR识别失败:', error);
    ElMessage.error('OCR识别失败，请稍后重试');
  } finally {
    recognizingOcr.value = false;
  }
};

// 获取压缩状态文本
const getCompressStatusText = (status: number): string => {
  switch (status) {
    case 0: return '未压缩';
    case 1: return '压缩中';
    case 2: return '已压缩';
    case 3: return '压缩失败';
    default: return '未知';
  }
};

// 获取完整的图片URL
const getFullImageUrl = (filePath?: string): string => {
  if (!filePath || !documentId.value) return '';
  
  // 使用后端预览API获取图片内容，而不是直接访问文件服务器
  // 预览API会处理权限验证和文件获取
  return `/api/document/preview?id=${documentId.value}`;
};
</script>

<style scoped>
.document-detail {
  background-color: var(--color-white);
  padding: 0;
}

.page-title {
  margin-bottom: var(--spacing-md);
  font-weight: 700;
  color: var(--color-dark-gray);
}

/* 详情头部 */
.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--color-white);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
  flex-wrap: wrap;
  gap: var(--spacing-md);
}

.document-info h3 {
  margin: 0 0 var(--spacing-xs) 0;
  color: var(--color-dark-gray);
  font-size: 20px;
  font-weight: 600;
}

.info-meta {
  display: flex;
  gap: var(--spacing-md);
  flex-wrap: wrap;
  color: var(--color-medium-gray);
  font-size: 14px;
}

.info-meta span {
  display: flex;
  align-items: center;
  gap: var(--spacing-xs);
}

/* 操作按钮组 */
.detail-actions {
  display: flex;
  gap: var(--spacing-sm);
  flex-wrap: wrap;
}

:deep(.detail-actions .el-button) {
  border-radius: var(--radius-sm);
  font-weight: 500;
  transition: all var(--transition-normal);
}

:deep(.detail-actions .el-button--primary) {
  background: var(--gradient-button);
  border: none;
  color: var(--color-white);
  box-shadow: var(--shadow-sm);
}

:deep(.detail-actions .el-button--primary:hover) {
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

:deep(.detail-actions .el-button--success) {
  background: rgba(103, 194, 58, 0.1);
  color: #67c23a;
  border: 1px solid rgba(103, 194, 58, 0.2);
}

:deep(.detail-actions .el-button--success:hover) {
  background: rgba(103, 194, 58, 0.2);
  transform: translateY(-1px);
}

/* 内容区域 */
.tab-container {
  background: var(--color-white);
  border-radius: var(--radius-md);
  padding: var(--spacing-md);
  box-shadow: var(--shadow-sm);
  margin-bottom: var(--spacing-md);
}

/* 标签页 */
:deep(.el-tabs) {
  --el-tabs-nav-active-color: var(--color-purple);
  --el-tabs-nav-border-color: rgba(0, 0, 0, 0.1);
}

:deep(.el-tabs__item.is-active) {
  color: var(--color-purple);
}

:deep(.el-tabs__active-bar) {
  background: var(--gradient-button);
}

.content-header {
  margin-bottom: var(--spacing-md);
  padding-bottom: var(--spacing-sm);
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
}

/* 内容操作区 */
.content-actions {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  flex-wrap: wrap;
}

:deep(.content-actions .el-button) {
  border-radius: var(--radius-sm);
  font-size: 14px;
  color: var(--color-medium-gray);
}

:deep(.content-actions .el-button:hover) {
  color: var(--color-purple);
  background: rgba(83, 52, 131, 0.05);
}

/* 文档内容 */
.document-content {
  background-color: var(--color-light-gray);
  padding: var(--spacing-md);
  border-radius: var(--radius-sm);
  max-height: 600px;
  overflow-y: auto;
  white-space: pre-wrap;
  word-wrap: break-word;
  font-size: 14px;
  line-height: 1.6;
  color: var(--color-dark-gray);
}

.content-paragraph {
  margin-bottom: var(--spacing-sm);
  padding: var(--spacing-xs) 0;
}

.highlight {
  background-color: rgba(243, 156, 18, 0.2);
  color: var(--color-orange);
  padding: 2px 6px;
  border-radius: var(--radius-sm);
  font-weight: 500;
}

.search-no-result {
  text-align: center;
  padding: var(--spacing-xl) 0;
  color: var(--color-medium-gray);
}

.loading-container {
  padding: var(--spacing-md);
  text-align: center;
}

.empty-content,
.empty-info {
  padding: var(--spacing-xl) 0;
  text-align: center;
}

/* 聊天容器 */
.chat-container {
  display: flex;
  flex-direction: column;
  height: 600px;
  border: 1px solid rgba(0, 0, 0, 0.05);
  border-radius: var(--radius-md);
  overflow: hidden;
  background: var(--color-white);
  box-shadow: var(--shadow-sm);
}

/* 聊天消息区 */
.chat-messages {
  flex: 1;
  padding: var(--spacing-md);
  overflow-y: auto;
  background-color: var(--color-light-gray);
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

.chat-message {
  display: flex;
  max-width: 85%;
}

.chat-message.user {
  margin-left: auto;
  justify-content: flex-end;
}

.chat-message.ai {
  margin-right: auto;
  justify-content: flex-start;
}

.message-content {
  padding: var(--spacing-sm) var(--spacing-md);
  border-radius: 18px;
  font-size: 14px;
  line-height: 1.6;
  position: relative;
}

.chat-message.user .message-content {
  background: var(--gradient-button);
  color: var(--color-white);
  border-bottom-right-radius: 4px;
  box-shadow: var(--shadow-sm);
}

.chat-message.ai .message-content {
  background-color: var(--color-white);
  color: var(--color-dark-gray);
  border: 1px solid rgba(0, 0, 0, 0.05);
  border-bottom-left-radius: 4px;
  box-shadow: var(--shadow-sm);
}

/* 消息来源 */
.message-source {
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--color-medium-gray);
  padding: 0 var(--spacing-sm);
}

.source-label {
  font-weight: 500;
  margin-right: var(--spacing-xs);
  color: var(--color-purple);
}

.source-content {
  background-color: rgba(255, 255, 255, 0.8);
  padding: var(--spacing-sm);
  border-radius: var(--radius-sm);
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--color-medium-gray);
  border: 1px solid rgba(0, 0, 0, 0.05);
  max-height: 150px;
  overflow-y: auto;
  line-height: 1.4;
  white-space: pre-wrap;
  word-wrap: break-word;
}

.source-content::-webkit-scrollbar {
  width: 4px;
}

.source-content::-webkit-scrollbar-track {
  background: rgba(0, 0, 0, 0.05);
  border-radius: 2px;
}

.source-content::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.1);
  border-radius: 2px;
}

.source-content::-webkit-scrollbar-thumb:hover {
  background: rgba(0, 0, 0, 0.2);
}

/* 聊天输入区 */
.chat-input-area {
  padding: var(--spacing-md);
  background-color: var(--color-white);
  border-top: 1px solid rgba(0, 0, 0, 0.05);
}

:deep(.chat-input-area .el-input__inner) {
  border-radius: var(--radius-sm);
  border: 1px solid rgba(0, 0, 0, 0.1);
  transition: all var(--transition-normal);
}

:deep(.chat-input-area .el-input__inner:focus) {
  border-color: var(--color-purple);
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.1);
}

:deep(.chat-input-area .el-button--primary) {
  background: var(--gradient-button);
  border: none;
  color: var(--color-white);
  border-radius: var(--radius-sm);
  box-shadow: var(--shadow-sm);
  transition: all var(--transition-normal);
}

:deep(.chat-input-area .el-button--primary:hover) {
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.input-hint {
  text-align: right;
  color: var(--color-medium-gray);
  font-size: 12px;
  margin-top: var(--spacing-xs);
}

/* 关键信息 */
.extracted-info {
  margin-top: var(--spacing-md);
}

:deep(.extracted-info .el-descriptions) {
  --el-descriptions-border-color: rgba(0, 0, 0, 0.05);
  border-radius: var(--radius-sm);
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

:deep(.extracted-info .el-descriptions__label) {
  background: var(--color-light-gray);
  color: var(--color-dark-gray);
  font-weight: 600;
}

:deep(.extracted-info .el-descriptions__content) {
  color: var(--color-medium-gray);
}

/* 空状态 */
.empty-content,
.empty-info {
  padding: var(--spacing-xl) 0;
  text-align: center;
  background: var(--color-white);
  border-radius: var(--radius-sm);
  box-shadow: var(--shadow-sm);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .detail-header {
    flex-direction: column;
    align-items: stretch;
  }
  
  .info-meta {
    gap: var(--spacing-sm);
  }
  
  .detail-actions {
    justify-content: center;
  }
  
  .chat-message {
    max-width: 95%;
  }
  
  .chat-container {
    height: 500px;
  }
  
  :deep(.extracted-info .el-descriptions) {
    --el-descriptions-column: 1;
  }
}

@media (max-width: 480px) {
  .detail-header {
    padding: var(--spacing-sm);
  }
  
  .tab-container {
    padding: var(--spacing-sm);
  }
  
  .document-content {
    padding: var(--spacing-sm);
  }
  
  .chat-container {
    height: 400px;
  }
  
  .chat-messages {
    padding: var(--spacing-sm);
  }
  
  .chat-input-area {
    padding: var(--spacing-sm);
  }
}

/* 图片管理样式 */
.image-manage-section {
  padding: var(--spacing-lg);
}

.image-preview-large {
  text-align: center;
  margin-bottom: var(--spacing-lg);
  padding: var(--spacing-lg);
  background-color: var(--color-light-gray);
  border-radius: var(--radius-md);
}

.large-image {
  max-width: 100%;
  max-height: 600px;
  object-fit: contain;
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
}

.skeleton-image {
  width: 100%;
  height: 400px;
  border-radius: var(--radius-md);
}

.image-actions-section {
  margin-bottom: var(--spacing-lg);
  padding: var(--spacing-lg);
  background-color: var(--color-white);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
}

.image-actions-section h4 {
  margin: 0 0 var(--spacing-md) 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-dark-gray);
}

.image-info-section {
  padding: var(--spacing-lg);
  background-color: var(--color-white);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
}

.image-info-section h4 {
  margin: 0 0 var(--spacing-md) 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-dark-gray);
}
</style>