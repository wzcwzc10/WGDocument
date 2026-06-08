<template>
  <div class="category-manage">
    <div class="page-header">
      <h2>分类管理</h2>
      <div class="header-actions">
        <el-button
          type="primary"
          @click="handleCreateCategory"
        >
          <el-icon><Plus /></el-icon>
          新建分类
        </el-button>
      </div>
    </div>
    
    <div class="category-content">
      <div class="category-tree-section">
        <h3>分类列表</h3>
        <div v-if="categoryStore.isLoading" class="loading-container">
          <el-skeleton :rows="5" animated />
        </div>
        <el-tree
          v-else
          :data="categoryStore.categoryTree"
          :props="{ label: 'categoryName', children: 'children' }"
          @node-click="handleNodeClick"
          @node-contextmenu="handleNodeContextMenu"
          node-key="id"
          default-expand-all
        >
          <template #default="{ node, data }">
            <div class="tree-node">
              <span>{{ node.label }}</span>
              <div class="node-actions">
                <el-button
                  type="text"
                  size="small"
                  @click.stop="handleEditCategory(data)"
                >
                  <el-icon><EditPen /></el-icon>
                  编辑
                </el-button>
                <el-button
                  type="text"
                  size="small"
                  danger
                  @click.stop="handleDeleteCategory(data.id)"
                >
                  <el-icon><Delete /></el-icon>
                  删除
                </el-button>
              </div>
            </div>
          </template>
        </el-tree>
      </div>
      
      <div class="category-info-section">
        <h3>分类详情</h3>
        <div v-if="selectedCategory" class="category-info">
          <el-descriptions :column="1" border>
            <el-descriptions-item label="分类ID">{{ selectedCategory.id }}</el-descriptions-item>
            <el-descriptions-item label="分类名称">{{ selectedCategory.categoryName }}</el-descriptions-item>
            <el-descriptions-item label="父分类ID">{{ selectedCategory.parentId || '无' }}</el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ formatDate(selectedCategory.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ formatDate(selectedCategory.updateTime) }}</el-descriptions-item>
          </el-descriptions>
        </div>
        <div v-else class="empty-info">
          <el-empty description="请选择一个分类查看详情" />
        </div>
      </div>
    </div>
    
    <!-- 分类对话框 -->
    <DocumentCategoryDialog
      v-model:visible="dialogVisible"
      :category="editingCategory"
      :categories="categoryStore.categories"
      @confirm="handleCategoryConfirm"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus, EditPen, Delete } from '@element-plus/icons-vue';
import { useCategoryStore } from '../stores/categoryStore';
import type { DocumentCategory } from '../api/documentCategory';
import { createCategory, updateCategory, deleteCategory } from '../api/documentCategory';
import DocumentCategoryDialog from '../components/DocumentCategoryDialog.vue';

const categoryStore = useCategoryStore();
const selectedCategory = ref<DocumentCategory | null>(null);
const dialogVisible = ref(false);
const editingCategory = ref<DocumentCategory | undefined>();

// 格式化日期
const formatDate = (date: Date) => {
  return new Date(date).toLocaleString();
};

// 处理节点点击
const handleNodeClick = (data: DocumentCategory) => {
  selectedCategory.value = data;
};

// 处理节点右键菜单
const handleNodeContextMenu = (event: MouseEvent, data: DocumentCategory) => {
  event.preventDefault();
  selectedCategory.value = data;
};

// 创建分类
const handleCreateCategory = () => {
  editingCategory.value = undefined;
  dialogVisible.value = true;
};

// 编辑分类
const handleEditCategory = (data: DocumentCategory) => {
  editingCategory.value = data;
  dialogVisible.value = true;
};

// 删除分类
const handleDeleteCategory = async (id: number) => {
  try {
    await ElMessageBox.confirm(
      '确定要删除该分类吗？删除后该分类下的文档将自动归到默认分类。',
      '删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
    );
    
    const response = await deleteCategory(id);
    if (response.data.code === 0) {
      ElMessage.success('删除成功');
      categoryStore.fetchCategories();
      selectedCategory.value = null;
    } else {
      ElMessage.error(response.data.message || '删除失败');
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败');
    }
  }
};

// 确认分类操作
const handleCategoryConfirm = async (data: { categoryName: string; parentId?: number; id?: number }) => {
  try {
    let response;
    if (data.id) {
      // 更新分类
      response = await updateCategory({
        id: data.id,
        categoryName: data.categoryName,
        parentId: data.parentId,
      });
      if (response.data.code === 0) {
        ElMessage.success('更新成功');
      }
    } else {
      // 创建分类
      response = await createCategory({
        categoryName: data.categoryName,
        parentId: data.parentId,
      });
      if (response.data.code === 0) {
        ElMessage.success('创建成功');
      }
    }
    
    if (response.data.code === 0) {
      categoryStore.fetchCategories();
    } else {
      ElMessage.error(response.data.message || '操作失败');
    }
  } catch (error) {
    ElMessage.error('操作失败，请稍后重试');
  }
};

// 页面加载时获取分类列表
onMounted(() => {
  categoryStore.fetchCategories();
});
</script>

<style scoped>
.category-manage {
  background-color: white;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid #ebeef5;
}

.page-header h2 {
  margin: 0;
  color: #333;
  font-size: 24px;
}

.category-content {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 32px;
}

.category-tree-section, .category-info-section {
  background-color: #fafafa;
  padding: 20px;
  border-radius: 8px;
  border: 1px solid #ebeef5;
}

.category-tree-section h3, .category-info-section h3 {
  margin: 0 0 16px 0;
  color: #333;
  font-size: 18px;
}

.tree-node {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  height: 36px;
  line-height: 36px;
}

.node-actions {
  display: flex;
  gap: 8px;
  opacity: 0;
  transition: opacity 0.3s;
}

.tree-node:hover .node-actions {
  opacity: 1;
}

.loading-container {
  padding: 20px;
}

.category-info {
  background-color: white;
  padding: 16px;
  border-radius: 8px;
}

.empty-info {
  padding: 40px 0;
  text-align: center;
}
</style>