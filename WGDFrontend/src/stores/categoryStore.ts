import { defineStore } from 'pinia';
import type { DocumentCategory } from '../api/documentCategory';
import { getUserCategories } from '../api/documentCategory';

export const useCategoryStore = defineStore('category', {
  state: () => ({
    categories: [] as DocumentCategory[],
    isLoading: false,
    error: null as string | null,
  }),
  getters: {
    categoryTree: (state) => {
      const buildTree = (categories: DocumentCategory[], parentId: number): DocumentCategory[] => {
        return categories
          .filter(category => Number(category.parentId) === parentId)
          .map(category => ({
            ...category,
            children: buildTree(categories, category.id),
          }));
      };
      return buildTree(state.categories, 0);
    },
    categoryMap: (state) => {
      // 构建分类ID到分类对象的映射
      const map = new Map<number, DocumentCategory>();
      const traverse = (categories: DocumentCategory[]) => {
        categories.forEach(category => {
          map.set(Number(category.id), category);
          if (category.children) {
            traverse(category.children);
          }
        });
      };
      traverse(state.categories);
      return map;
    },
  },
  actions: {
    async fetchCategories() {
      this.isLoading = true;
      this.error = null;
      try {
        const response = await getUserCategories();
        if (response.data.code === 0) {
          this.categories = response.data.data || [];
        } else {
          this.error = response.data.message || '获取分类列表失败';
        }
      } catch (error) {
        this.error = '获取分类列表失败';
      } finally {
        this.isLoading = false;
      }
    },
    addCategory(category: DocumentCategory) {
      this.categories.push(category);
    },
    updateCategory(updatedCategory: DocumentCategory) {
      const index = this.categories.findIndex(cat => cat.id === updatedCategory.id);
      if (index !== -1) {
        this.categories[index] = updatedCategory;
      }
    },
    removeCategory(categoryId: number) {
      this.categories = this.categories.filter(cat => cat.id !== categoryId);
    },
    clearCategories() {
      this.categories = [];
    },
  },
});