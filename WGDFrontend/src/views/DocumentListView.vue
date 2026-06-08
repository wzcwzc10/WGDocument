<template>
  <div class="document-list">
    <h2 class="page-title">文档管理</h2>
    
    <div class="list-header">
      <div class="search-filter-group">
        <el-input
          v-model="searchQuery"
          placeholder="搜索文档名称"
          prefix-icon="Search"
          clearable
          class="search-input"
          @keyup.enter="handleSearch"
        >
          <template #append>
            <el-button 
              @click="handleSearch" 
              :icon="Search" 
              class="search-btn"
            />
          </template>
        </el-input>
        
        <div class="filter-group">
          <el-select
            v-model="fileTypeFilter"
            placeholder="文件类型"
            clearable
            class="filter-select"
          >
            <el-option label="PDF" value="pdf" />
            <el-option label="Word" value="docx" />
            <el-option label="文本" value="txt" />
            <el-option label="图片" value="image" />
            <el-option label="Markdown" value="md" />
            <el-option label="Excel" value="xlsx" />
            <el-option label="PPT" value="pptx" />
            <el-option label="CSV" value="csv" />
          </el-select>
          
          <el-select
            v-model="categoryFilter"
            placeholder="文档分类"
            clearable
            class="filter-select"
          >
            <el-option label="全部" value="" />
            <el-option
              v-for="category in flatCategories"
              :key="category.id"
              :label="category.categoryName"
              :value="category.id"
            />
          </el-select>
        </div>
      </div>
      
      <div class="action-group">
        <el-button 
          class="btn-reset" 
          @click="handleReset"
        >
          重置筛选
        </el-button>
        <el-button 
          class="btn-primary" 
          @click="handleUpload"
        >
          <el-icon><upload-filled /></el-icon> 上传文档
        </el-button>
      </div>
    </div>
    
    <div class="table-container">
      <el-table
        :data="documentList"
        style="width: 100%"
        class="document-table"
        v-loading="loading"
      >
        <el-table-column prop="fileName" label="文档名称" min-width="200" />
        <el-table-column prop="fileType" label="文件类型" width="100">
          <template #default="scope">
            <span class="file-type-tag">{{ scope.row.fileType }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="分类" width="150">
          <template #default="scope">
            <span class="category-tag">{{ getCategoryName(scope.row.categoryId) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="fileSize" label="文件大小" width="120">
          <template #default="scope">
            {{ formatFileSize(scope.row.fileSize) }}
          </template>
        </el-table-column>
        <el-table-column prop="parseStatus" label="解析状态" width="120">
          <template #default="scope">
            <el-tag
              :class="['status-tag', `status-${scope.row.parseStatus}`]"
              size="small"
            >
              {{ getParseStatusText(scope.row.parseStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="wordCount" label="字数" width="100" />
        <el-table-column prop="createTime" label="上传时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="255" fixed="right">
          <template #default="scope">
            <el-button
              class="table-btn table-btn-view"
              size="small"
              @click="handleViewDetail(scope.row.id)"
            >
              <el-icon><view /></el-icon> 查看
            </el-button>
            <el-button
              class="table-btn table-btn-ask"
              size="small"
              @click="handleAskDocument(scope.row.id)"
            >
              <el-icon><chat-dot-round /></el-icon> 问答
            </el-button>
            <el-button
              class="table-btn table-btn-delete"
              size="small"
              @click="handleDelete(scope.row.id, scope.row.fileName)"
            >
              <el-icon><delete /></el-icon> 删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 加载更多按钮 -->
      <div class="load-more-container">
        <el-button
          v-if="hasMore"
          type="primary"
          :loading="loadingMore"
          @click="loadMore"
          class="load-more-btn"
        >
          加载更多
        </el-button>
        <div v-else class="no-more-text">
          没有更多数据了
        </div>
      </div>
    </div>
    

  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { UploadFilled, View, ChatDotRound, Delete, Search } from '@element-plus/icons-vue';
import { queryDocumentList, deleteDocument } from '../api/document';
import type { Document } from '../api/document';
import { useCategoryStore } from '../stores/categoryStore';
import type { DocumentCategory } from '../api/documentCategory';

const router = useRouter();
const categoryStore = useCategoryStore();

const documentList = ref<Document[]>([]);
const loading = ref(false);
const loadingMore = ref(false);
const searchQuery = ref('');
const fileTypeFilter = ref('');
const categoryFilter = ref('');
const currentPage = ref(1);
const pageSize = ref(10);
const hasMore = ref(true);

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

// 搜索文档
const handleSearch = () => {
  currentPage.value = 1;
  documentList.value = [];
  hasMore.value = true;
  loadDocumentList();
};

// 重置筛选条件
const handleReset = () => {
  searchQuery.value = '';
  fileTypeFilter.value = '';
  categoryFilter.value = '';
  currentPage.value = 1;
  documentList.value = [];
  hasMore.value = true;
  loadDocumentList();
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
const formatDate = (date: Date) => {
  return new Date(date).toLocaleString();
};

// 获取解析状态类型
const getParseStatusType = (status: number) => {
  switch (status) {
    case 0: return 'info';
    case 1: return 'warning';
    case 2: return 'success';
    case 3: return 'danger';
    default: return 'info';
  }
};

// 获取解析状态文本
const getParseStatusText = (status: number) => {
  switch (status) {
    case 0: return '等待解析';
    case 1: return '解析中';
    case 2: return '完成';
    case 3: return '失败';
    default: return '未知';
  }
};

// 根据分类ID获取分类名称
const getCategoryName = (categoryId?: string) => {
  if (!categoryId) {
    return '默认分类';
  }
  const category = categoryStore.categoryMap.get(Number(categoryId));
  return category ? category.categoryName : '未知分类';
};

// 加载文档列表
const loadDocumentList = async (isLoadMore: boolean = false) => {
  if (isLoadMore) {
    loadingMore.value = true;
  } else {
    loading.value = true;
  }
  
  // 处理分类筛选：空字符串表示"全部"，应传递undefined；数字0也应该被正确处理
  const categoryId = categoryFilter.value !== '' ? categoryFilter.value : undefined;
  
  // 处理文件类型筛选：空字符串表示不筛选
  const fileType = fileTypeFilter.value || undefined;
  
  console.log('分类筛选值：', categoryFilter.value);
  console.log('转换后的categoryId：', categoryId);
  console.log('文件类型筛选值：', fileTypeFilter.value);
  console.log('转换后的fileType：', fileType);
  console.log('搜索关键词：', searchQuery.value);
  
  console.log('开始加载文档列表，参数：', {
    page: currentPage.value,
    pageSize: pageSize.value,
    fileName: searchQuery.value,
    fileType: fileType,
    categoryId: categoryId,
    isLoadMore
  });
  try {
    const response = await queryDocumentList({
      page: currentPage.value,
      pageSize: pageSize.value,
      fileName: searchQuery.value,
      fileType: fileType,
      categoryId: categoryId,
    });
    console.log('文档列表API响应：', response);
    if (response.data.code === 0) {
      const newDocuments = response.data.data.list || [];
      const total = response.data.data.total || 0;
      
      if (isLoadMore) {
        documentList.value = [...documentList.value, ...newDocuments];
      } else {
        documentList.value = newDocuments;
      }
      
      // 判断是否还有更多数据
      hasMore.value = documentList.value.length < total;
      console.log('文档列表处理后：', documentList.value, '总条数：', total, '是否还有更多：', hasMore.value);
    } else {
      console.error('文档列表API返回错误：', response.data.message || '获取文档列表失败');
      ElMessage.error(response.data.message || '获取文档列表失败');
    }
  } catch (error) {
    console.error('获取文档列表失败，错误详情：', error);
    ElMessage.error('获取文档列表失败');
  } finally {
    if (isLoadMore) {
      loadingMore.value = false;
    } else {
      loading.value = false;
    }
    console.log('文档列表加载完成，当前列表长度：', documentList.value.length);
  }
};

// 查看文档详情
const handleViewDetail = (id: number) => {
  router.push(`/document/${id}`);
};

// 文档智能问答
const handleAskDocument = (id: number) => {
  router.push(`/document/${id}?tab=ask`);
};

// 上传文档
const handleUpload = () => {
  router.push('/upload');
};

// 删除文档
const handleDelete = async (id: number, fileName: string) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除文档 "${fileName}" 吗？`,
      '删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
    );
    
    const response = await deleteDocument(id);
    if (response.data.code === 0) {
      ElMessage.success('删除成功');
      loadDocumentList();
    } else {
      ElMessage.error(response.data.message || '删除失败');
    }
  } catch (error) {
    // 取消删除
    if (error !== 'cancel') {
      ElMessage.error('删除失败');
    }
  }
};

// 加载更多文档
const loadMore = () => {
  if (!hasMore.value || loadingMore.value) return;
  currentPage.value++;
  loadDocumentList(true);
};



// 初始加载
onMounted(async () => {
  console.log('开始初始化文档管理页面');
  // 先加载分类数据
  console.log('开始加载分类数据');
  await categoryStore.fetchCategories();
  console.log('分类数据加载完成，分类数量：', categoryStore.categories.length);
  console.log('分类树：', categoryStore.categoryTree);
  console.log('分类映射：', categoryStore.categoryMap);
  // 再加载文档列表
  loadDocumentList();
  console.log('初始化文档管理页面完成');
});
</script>

<style scoped>
.document-list {
  padding: 0;
}

.page-title {
  margin-bottom: var(--spacing-md);
  font-weight: 700;
  color: var(--color-dark-gray);
}

/* 列表头部 */
.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-md);
  flex-wrap: wrap;
  gap: var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--color-white);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
}

.search-filter-group {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  flex-wrap: wrap;
  flex: 1;
  min-width: 300px;
}

/* 搜索框 */
.search-input {
  width: 300px;
  border-radius: var(--radius-sm);
  border: 1px solid rgba(0, 0, 0, 0.1);
  transition: all var(--transition-normal);
}

.search-input:focus {
  border-color: var(--color-purple);
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.1);
}

.search-btn {
  background: var(--gradient-button);
  border: none;
  color: var(--color-white);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
}

/* 筛选组 */
.filter-group {
  display: flex;
  gap: var(--spacing-sm);
  flex-wrap: wrap;
}

.filter-select {
  width: 150px;
  border-radius: var(--radius-sm);
  border: 1px solid rgba(0, 0, 0, 0.1);
  transition: all var(--transition-normal);
}

.filter-select:focus {
  border-color: var(--color-purple);
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.1);
}

/* 操作按钮组 */
.action-group {
  display: flex;
  gap: var(--spacing-sm);
  flex-wrap: wrap;
}

/* 按钮样式 */
.btn-primary {
  background: var(--gradient-button);
  color: var(--color-white);
  border: none;
  border-radius: var(--radius-sm);
  padding: 8px 20px;
  font-weight: 500;
  transition: all var(--transition-normal);
  box-shadow: var(--shadow-sm);
}

.btn-primary:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.btn-reset {
  background: var(--color-white);
  color: var(--color-medium-gray);
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: var(--radius-sm);
  padding: 8px 20px;
  font-weight: 500;
  transition: all var(--transition-normal);
}

.btn-reset:hover {
  background: var(--color-light-gray);
  color: var(--color-dark-gray);
  border-color: rgba(0, 0, 0, 0.2);
}

/* 表格容器 */
.table-container {
  background: var(--color-white);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  margin-bottom: var(--spacing-md);
}

/* 文档表格 */
.document-table {
  border: none;
}

.document-table th {
  background: var(--color-light-gray);
  color: var(--color-dark-gray);
  font-weight: 600;
  border-bottom: 2px solid rgba(0, 0, 0, 0.1);
  padding: 12px;
}

.document-table td {
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  padding: 12px;
  color: var(--color-dark-gray);
}

.document-table tr:hover {
  background: rgba(83, 52, 131, 0.02);
}

/* 标签样式 */
.file-type-tag {
  padding: 2px 8px;
  background: rgba(83, 52, 131, 0.1);
  color: var(--color-purple);
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.category-tag {
  padding: 2px 8px;
  background: rgba(80, 233, 69, 0.1);
  color: var(--color-green);
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

/* 状态标签 */
.status-tag {
  border-radius: 12px;
  font-weight: 500;
  font-size: 12px;
}

.status-1 {
  background: rgba(103, 194, 58, 0.1);
  color: #67c23a;
}

.status-0 {
  background: rgba(245, 108, 108, 0.1);
  color: #f56c6c;
}

.status-2 {
  background: rgba(230, 162, 60, 0.1);
  color: #e6a23c;
}

/* 表格按钮 */
.table-btn {
  border-radius: var(--radius-sm);
  font-weight: 500;
  margin-right: 8px;
  padding: 4px 12px;
  transition: all var(--transition-normal);
  border: none;
}

.table-btn-view {
  background: var(--gradient-button);
  color: var(--color-white);
  box-shadow: var(--shadow-sm);
}

.table-btn-view:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.table-btn-ask {
  background: rgba(243, 156, 18, 0.1);
  color: var(--color-orange);
  border: 1px solid rgba(243, 156, 18, 0.2);
}

.table-btn-ask:hover {
  background: rgba(243, 156, 18, 0.2);
  transform: translateY(-1px);
}

.table-btn-delete {
  background: rgba(233, 69, 96, 0.1);
  color: var(--color-pink);
  border: 1px solid rgba(233, 69, 96, 0.2);
}

.table-btn-delete:hover {
  background: rgba(233, 69, 96, 0.2);
  transform: translateY(-1px);
}

/* 加载更多 */
.load-more-container {
  display: flex;
  justify-content: center;
  padding: var(--spacing-md);
  background: var(--color-white);
  border-top: 1px solid rgba(0, 0, 0, 0.05);
}

.load-more-btn {
  background: var(--gradient-button);
  color: var(--color-white);
  border: none;
  border-radius: var(--radius-sm);
  padding: 8px 24px;
  font-weight: 500;
  transition: all var(--transition-normal);
  box-shadow: var(--shadow-sm);
}

.load-more-btn:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.no-more-text {
  color: var(--color-medium-gray);
  font-size: 14px;
  padding: 8px 0;
}



/* 响应式设计 */
@media (max-width: 1200px) {
  .search-input {
    width: 250px;
  }
}

@media (max-width: 768px) {
  .list-header {
    flex-direction: column;
    align-items: stretch;
  }
  
  .search-filter-group {
    flex-direction: column;
    align-items: stretch;
  }
  
  .search-input {
    width: 100%;
  }
  
  .filter-group {
    justify-content: space-between;
  }
  
  .filter-select {
    flex: 1;
    min-width: 120px;
  }
  
  .action-group {
    justify-content: center;
  }
  
  .table-btn {
    margin-bottom: 8px;
  }
  

}

@media (max-width: 480px) {
  .list-header {
    padding: var(--spacing-sm);
  }
  
  .filter-group {
    flex-direction: column;
    gap: var(--spacing-sm);
  }
  
  .filter-select {
    width: 100%;
  }
}
</style>