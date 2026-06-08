<template>
  <div class="knowledge-base-edit">
    <h1 class="page-title">编辑知识库</h1>
    
    <!-- 表单卡片 -->
    <el-card class="form-card" v-if="!isLoading">
      <template #header>
        <div class="card-header">
          <span>知识库信息</span>
        </div>
      </template>
      
      <!-- 表单 -->
      <el-form
        ref="knowledgeBaseFormRef"
        :model="knowledgeBaseForm"
        :rules="rules"
        label-width="120px"
        class="knowledge-base-form"
      >
        <el-form-item label="知识库名称" prop="name">
          <el-input
            v-model="knowledgeBaseForm.name"
            placeholder="请输入知识库名称"
            maxlength="50"
            show-word-limit
            class="form-input"
          />
        </el-form-item>
        
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="knowledgeBaseForm.description"
            placeholder="请输入知识库描述"
            type="textarea"
            :rows="4"
            maxlength="200"
            show-word-limit
            class="form-textarea"
          />
        </el-form-item>
        
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="knowledgeBaseForm.status" class="status-group">
            <el-radio label="0" class="status-radio">正常</el-radio>
            <el-radio label="1" class="status-radio">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <el-form-item class="form-actions">
          <el-button type="primary" @click="handleSubmit" :loading="isSubmitting" class="submit-button">
            保存
          </el-button>
          <el-button @click="handleCancel" class="cancel-button">
            取消
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
    
    <!-- 加载状态 -->
    <el-skeleton v-if="isLoading" :rows="10" animated />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { ElMessage } from 'element-plus';
import type { FormInstance } from 'element-plus';
import { getKnowledgeBaseDetail, updateKnowledgeBase } from '../api/knowledgebase';
import type { KnowledgeBaseUpdateRequest } from '../api/knowledgebase';

// 路由实例
const router = useRouter();
const route = useRoute();

// 表单引用
const knowledgeBaseFormRef = ref<FormInstance>();

// 加载状态
const isLoading = ref(true);
const isSubmitting = ref(false);

// 表单数据
const knowledgeBaseForm = reactive<KnowledgeBaseUpdateRequest>({
  id: 0,
  name: '',
  description: '',
  status: 0,
});

// 表单规则
const rules = reactive({
  name: [
    { required: true, message: '请输入知识库名称', trigger: 'blur' },
    { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' },
  ],
  description: [
    { max: 200, message: '描述不能超过 200 个字符', trigger: 'blur' },
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' },
  ],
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
    const knowledgeBase = await getKnowledgeBaseDetail(knowledgeBaseId);
    
    // 填充表单数据
    knowledgeBaseForm.id = knowledgeBase.id;
    knowledgeBaseForm.name = knowledgeBase.name;
    knowledgeBaseForm.description = knowledgeBase.description;
    knowledgeBaseForm.status = knowledgeBase.status;
  } catch (error) {
    console.error('Failed to load knowledge base detail:', error);
    ElMessage.error('加载知识库详情失败');
    router.back();
  } finally {
    isLoading.value = false;
  }
};

// 处理表单提交
const handleSubmit = async () => {
  if (!knowledgeBaseFormRef.value) return;
  
  try {
    // 表单验证
    await knowledgeBaseFormRef.value.validate();
    
    // 设置提交状态
    isSubmitting.value = true;
    
    // 调用API更新知识库
    const success = await updateKnowledgeBase(knowledgeBaseForm);
    
    if (success) {
      ElMessage.success('更新成功');
      // 跳转到知识库详情页
      router.push(`/knowledgebase/${knowledgeBaseForm.id}`);
    } else {
      ElMessage.error('更新失败');
    }
  } catch (error: any) {
    console.error('Failed to update knowledge base:', error);
    if (error !== false) { // 排除表单验证失败的情况
      ElMessage.error('更新失败');
    }
  } finally {
    // 恢复提交状态
    isSubmitting.value = false;
  }
};

// 处理取消
const handleCancel = () => {
  router.back();
};
</script>

<style scoped>
.knowledge-base-edit {
  padding: 20px;
  max-width: 800px;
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

.form-card {
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  transition: all 0.3s ease;
}

.form-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

.card-header {
  font-size: 18px;
  font-weight: 600;
  color: #333333;
}

.knowledge-base-form {
  margin-top: 20px;
}

.form-input {
  border-radius: 8px;
  border: 1px solid #e0e0e0;
  transition: all 0.3s ease;
  height: 44px;
}

.form-input:focus {
  border-color: #533483;
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.2);
}

.form-textarea {
  border-radius: 8px;
  border: 1px solid #e0e0e0;
  transition: all 0.3s ease;
  resize: vertical;
}

.form-textarea:focus {
  border-color: #533483;
  box-shadow: 0 0 0 2px rgba(83, 52, 131, 0.2);
}

.status-group {
  display: flex;
  gap: 30px;
}

.status-radio {
  font-size: 16px;
  color: #333333;
}

.form-actions {
  display: flex;
  gap: 20px;
  margin-top: 30px;
  justify-content: flex-end;
}

.submit-button {
  background: linear-gradient(135deg, #533483, #e94560);
  border: none;
  padding: 12px 32px;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  transition: all 0.3s ease;
}

.submit-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.2);
}

.cancel-button {
  border: 2px solid #533483;
  color: #533483;
  background: transparent;
  padding: 12px 32px;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 600;
  transition: all 0.3s ease;
}

.cancel-button:hover {
  background: #533483;
  color: #ffffff;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .knowledge-base-edit {
    padding: 10px;
  }
  
  .page-title {
    font-size: 24px;
  }
  
  .form-actions {
    flex-direction: column;
  }
  
  .submit-button,
  .cancel-button {
    width: 100%;
  }
  
  .status-group {
    flex-direction: column;
    gap: 10px;
  }
}
</style>
