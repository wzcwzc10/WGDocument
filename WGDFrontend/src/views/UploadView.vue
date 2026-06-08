<template>
  <div class="upload-container">
    <h2 class="page-title">上传文档</h2>
    
    <div class="upload-content">
      <el-upload
        ref="uploadRef"
        :auto-upload="false"
        :on-change="handleFileChange"
        :file-list="fileList"
        :before-remove="handleBeforeRemove"
        accept=".pdf,.docx,.txt,.png,.jpg,.jpeg"
        drag
        multiple
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          将文件拖到此处，或 <em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持上传 PDF、Word、文本、图片等格式文件，单个文件不超过 300MB
          </div>
        </template>
      </el-upload>
      
      <div v-if="fileList.length > 0" class="upload-actions">
        <el-select
          v-model="categoryId"
          placeholder="选择文档分类（可选）"
          class="category-select"
          clearable
        >
          <el-option label="默认分类" value="" />
          <el-option
            v-for="category in flatCategories"
            :key="category.id"
            :label="category.categoryName"
            :value="category.id"
          />
        </el-select>
        
        <el-button
          type="primary"
          @click="handleUpload"
          :loading="uploading"
        >
          <el-icon v-if="!uploading"><upload /></el-icon>
          <el-icon v-else class="is-loading"><loading /></el-icon>
          开始上传
        </el-button>
        
        <el-button
          type="warning"
          @click="handleClear"
        >
          <el-icon><delete /></el-icon>
          清空列表
        </el-button>
      </div>
      
      <div v-if="uploadProgress > 0 && uploadProgress < 100" class="upload-progress">
        <el-progress :percentage="uploadProgress" :status="progressStatus" />
        <div class="progress-text">{{ progressText }}</div>
      </div>
    </div>
    
    <div class="upload-guide">
      <h3>上传指南</h3>
      <ul>
        <li>支持的文件格式：PDF、Word (.docx)、文本 (.txt)、图片 (.png, .jpg, .jpeg)</li>
        <li>单个文件大小限制：100MB</li>
        <li>上传后系统会自动解析文档内容，请耐心等待</li>
        <li>解析完成后，您可以在文档列表中查看和管理文档</li>
      </ul>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Upload, UploadFilled, Delete, Loading } from '@element-plus/icons-vue';
import { uploadDocument } from '../api/document';
import { useCategoryStore } from '../stores/categoryStore';
import type { DocumentCategory } from '../api/documentCategory';

const router = useRouter();

const uploadRef = ref();
const fileList = ref<Array<any>>([]);
const uploading = ref(false);
const uploadProgress = ref(0);
const progressStatus = ref<'success' | 'exception' | 'warning' | 'info'>('info');
const progressText = ref('');
const categoryId = ref('');
const categoryStore = useCategoryStore();

// 扁平化分类列表，用于选择器
const flatCategories = computed(() => {
  const flatten = (categories: DocumentCategory[]): DocumentCategory[] => {
    return categories.reduce((result, category) => {
      result.push(category);
      if (category.children) {
        result.push(...flatten(category.children));
      }
      return result;
    }, [] as DocumentCategory[]);
  };
  return flatten(categoryStore.categories);
});

// 页面加载时获取分类列表
onMounted(() => {
  categoryStore.fetchCategories();
});

// 文件变化处理
const handleFileChange = (file: any, updatedFileList: Array<any>) => {
  // 检查文件大小
  const maxSize = 100 * 1024 * 1024; // 100MB
  if (file.size > maxSize) {
    ElMessage.error(`${file.name} 文件大小超过 100MB，无法上传`);
    // 从文件列表中移除超过大小限制的文件
    fileList.value = updatedFileList.filter(f => f.uid !== file.uid);
    return;
  }
  // 直接使用Element Plus返回的完整文件列表，保留所有属性
  fileList.value = updatedFileList;
};

// 移除文件前的处理
const handleBeforeRemove = (file: any, fileList: Array<any>) => {
  return ElMessageBox.confirm(
    `确定要移除 ${file.name} 吗？`,
    '移除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(
    () => true,
    () => false
  );
};

// 清空文件列表
const handleClear = async () => {
  if (fileList.value.length === 0) {
    return;
  }
  
  try {
    await ElMessageBox.confirm(
      '确定要清空所有文件吗？',
      '清空确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
    );
    fileList.value = [];
  } catch (error) {
    // 取消清空
  }
};

// 开始上传
const handleUpload = async () => {
  if (fileList.value.length === 0) {
    ElMessage.warning('请选择要上传的文件');
    return;
  }
  
  uploading.value = true;
  uploadProgress.value = 0;
  progressText.value = '准备上传...';
  
  try {
    // 逐个上传文件
    for (let i = 0; i < fileList.value.length; i++) {
      const file = fileList.value[i];
      progressText.value = `正在上传：${file.name} (${i + 1}/${fileList.value.length})`;
      
      // 检查文件对象是否有效
      if (!file.raw) {
        throw new Error(`文件 ${file.name} 无效，请重新选择文件`);
      }
      
      const formData = new FormData();
      formData.append('file', file.raw);
      if (categoryId.value) {
        formData.append('categoryId', categoryId.value);
      }
      
      // 真实进度监听
      const response = await uploadDocument(formData, (progress) => {
        // 计算当前文件的进度在总进度中的占比
        const fileProgress = Math.round((i / fileList.value.length) * 100);
        const currentFileProgress = Math.round((progress / 100) * (100 / fileList.value.length));
        uploadProgress.value = Math.min(95, fileProgress + currentFileProgress);
      });
      
      if (response.data.code === 0) {
        // 上传成功，更新进度
        uploadProgress.value = Math.min(100, Math.round(((i + 1) / fileList.value.length) * 100));
      } else {
        throw new Error(response.data.message || '上传失败');
      }
    }
    
    // 所有文件上传完成
    progressStatus.value = 'success';
    progressText.value = '所有文件上传成功！';
    ElMessage.success('所有文件上传成功，即将跳转到文档列表页');
    
    // 清空文件列表
    fileList.value = [];
    
    // 上传成功后自动跳转到文档列表页，让用户能立即看到新上传的文档
    setTimeout(() => {
      router.push('/document/list');
    }, 1500);
    
  } catch (error: any) {
    progressStatus.value = 'exception';
    progressText.value = `上传失败：${error.message || '未知错误'}`;
    ElMessage.error(`上传失败：${error.message || '未知错误'}`);
  } finally {
    uploading.value = false;
    
    // 5秒后重置进度条
    setTimeout(() => {
      uploadProgress.value = 0;
      progressStatus.value = 'info';
      progressText.value = '';
    }, 5000);
  }
};
</script>

<style scoped>
.upload-container {
  padding: 0;
}

.page-title {
  margin-bottom: var(--spacing-md);
  font-weight: 700;
  color: var(--color-dark-gray);
}

/* 上传内容区域 */
.upload-content {
  background: var(--color-white);
  border-radius: var(--radius-md);
  padding: var(--spacing-lg);
  margin-bottom: var(--spacing-md);
  box-shadow: var(--shadow-sm);
}

/* 上传拖拽区域 */
:deep(.el-upload-dragger) {
  border: 2px dashed rgba(83, 52, 131, 0.3);
  border-radius: var(--radius-md);
  background: var(--color-light-gray);
  transition: all var(--transition-normal);
  padding: var(--spacing-lg);
}

:deep(.el-upload-dragger:hover) {
  border-color: var(--color-purple);
  background: rgba(83, 52, 131, 0.05);
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

:deep(.el-upload-dragger .el-upload__text) {
  color: var(--color-medium-gray);
  font-size: 16px;
  margin-top: var(--spacing-sm);
}

:deep(.el-upload-dragger .el-upload__text em) {
  color: var(--color-purple);
  font-style: normal;
  font-weight: 600;
}

:deep(.el-upload-dragger .el-icon--upload) {
  font-size: 48px;
  color: var(--color-purple);
  opacity: 0.7;
}

:deep(.el-upload__tip) {
  color: var(--color-medium-gray);
  font-size: 14px;
  margin-top: var(--spacing-sm);
  text-align: center;
}

/* 上传操作区 */
.upload-actions {
  margin-top: var(--spacing-md);
  display: flex;
  gap: var(--spacing-sm);
  align-items: center;
  flex-wrap: wrap;
  background: var(--color-light-gray);
  padding: var(--spacing-md);
  border-radius: var(--radius-sm);
}

/* 分类选择器 */
.category-select {
  width: 200px;
  border-radius: var(--radius-sm);
  border: 1px solid rgba(0, 0, 0, 0.1);
  transition: all var(--transition-normal);
}

.category-select:focus {
  border-color: var(--color-purple);
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.1);
}

/* 按钮样式 */
:deep(.el-button) {
  border-radius: var(--radius-sm);
  font-weight: 500;
  transition: all var(--transition-normal);
}

:deep(.el-button--primary) {
  background: var(--gradient-button);
  border: none;
  color: var(--color-white);
  box-shadow: var(--shadow-sm);
}

:deep(.el-button--primary:hover) {
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

:deep(.el-button--warning) {
  background: rgba(243, 156, 18, 0.1);
  color: var(--color-orange);
  border: 1px solid rgba(243, 156, 18, 0.2);
}

:deep(.el-button--warning:hover) {
  background: rgba(243, 156, 18, 0.2);
  transform: translateY(-1px);
}

/* 进度条 */
.upload-progress {
  margin-top: var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--color-light-gray);
  border-radius: var(--radius-sm);
}

:deep(.el-progress) {
  margin-bottom: var(--spacing-xs);
}

:deep(.el-progress__bar) {
  border-radius: 10px;
}

:deep(.el-progress__bar-inner) {
  background: var(--gradient-button);
  border-radius: 10px;
}

.progress-text {
  text-align: center;
  color: var(--color-medium-gray);
  font-size: 14px;
  font-weight: 500;
}

/* 上传指南 */
.upload-guide {
  background: var(--color-white);
  border-radius: var(--radius-md);
  padding: var(--spacing-lg);
  box-shadow: var(--shadow-sm);
  border-left: 4px solid var(--color-purple);
}

.upload-guide h3 {
  margin: 0 0 var(--spacing-sm) 0;
  color: var(--color-dark-gray);
  font-weight: 600;
  font-size: 18px;
}

.upload-guide ul {
  margin: 0;
  padding-left: 20px;
  color: var(--color-medium-gray);
  font-size: 14px;
  line-height: 1.8;
}

.upload-guide li {
  margin-bottom: var(--spacing-xs);
  position: relative;
  padding-left: var(--spacing-sm);
}

.upload-guide li::before {
  content: "•";
  color: var(--color-purple);
  font-weight: bold;
  position: absolute;
  left: -4px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .upload-content {
    padding: var(--spacing-md);
  }
  
  .upload-actions {
    flex-direction: column;
    align-items: stretch;
  }
  
  .category-select {
    width: 100%;
  }
  
  :deep(.el-upload-dragger) {
    padding: var(--spacing-md);
  }
  
  :deep(.el-upload-dragger .el-icon--upload) {
    font-size: 36px;
  }
}

@media (max-width: 480px) {
  .upload-content {
    padding: var(--spacing-sm);
  }
  
  .upload-guide {
    padding: var(--spacing-md);
  }
  
  .upload-actions {
    padding: var(--spacing-sm);
  }
}
</style>