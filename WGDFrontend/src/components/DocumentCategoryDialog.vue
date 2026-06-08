<template>
  <el-dialog
    :model-value="visible"
    @update:model-value="updateVisible"
    :title="isEdit ? '编辑分类' : '创建分类'"
    width="500px"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="100px"
    >
      <el-form-item label="分类名称" prop="categoryName">
        <el-input
          v-model="form.categoryName"
          placeholder="请输入分类名称"
          clearable
        />
      </el-form-item>
      <el-form-item label="父分类" prop="parentId">
        <el-select
          v-model="form.parentId"
          placeholder="请选择父分类（可选）"
          clearable
        >
          <el-option
            v-for="category in flatCategories"
            :key="category.id"
            :label="category.categoryName"
            :value="category.id"
          />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <span class="dialog-footer">
        <el-button @click="handleCancel">取消</el-button>
        <el-button
          type="primary"
          @click="handleConfirm"
          :loading="loading"
        >
          <el-icon v-if="!loading"><Check /></el-icon>
          <el-icon v-else class="is-loading"><Loading /></el-icon>
          确认
        </el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { Check, Loading } from '@element-plus/icons-vue';
import type { DocumentCategory } from '../api/documentCategory';

// Props
const props = defineProps<{
  visible: boolean;
  category?: DocumentCategory;
  categories: DocumentCategory[];
}>();

// Emits
const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void;
  (e: 'confirm', data: { categoryName: string; parentId?: number; id?: number }): void;
}>();

// Form
const formRef = ref<FormInstance | null>(null);
const loading = ref(false);
const isEdit = computed(() => !!props.category?.id);

// 扁平化分类列表，用于选择父分类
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
  return flatten(props.categories);
});

// Form data
const form = ref({
  categoryName: '',
  parentId: undefined as number | undefined,
});

// Watch for category changes
watch(() => props.category, (newCategory) => {
  if (newCategory) {
    form.value = {
      categoryName: newCategory.categoryName,
      parentId: newCategory.parentId,
    };
  } else {
    form.value = {
      categoryName: '',
      parentId: undefined,
    };
  }
}, { immediate: true });

// Form rules
const rules = ref<FormRules>({
  categoryName: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { min: 1, max: 50, message: '分类名称长度在 1 到 50 个字符', trigger: 'blur' },
  ],
});

// Handle cancel
const handleCancel = () => {
  emit('update:visible', false);
};

// Handle visible update
const updateVisible = (value: boolean) => {
  emit('update:visible', value);
};

// Handle confirm
const handleConfirm = async () => {
  if (!formRef.value) return;
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true;
      try {
        emit('confirm', {
          ...form.value,
          id: props.category?.id,
        });
        emit('update:visible', false);
      } catch (error) {
        ElMessage.error('操作失败');
      } finally {
        loading.value = false;
      }
    }
  });
};
</script>

<style scoped>
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>