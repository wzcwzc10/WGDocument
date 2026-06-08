import request from '../request';

export interface DocumentCategory {
  id: string;
  userId: number;
  categoryName: string;
  parentId?: string;
  createTime: Date;
  updateTime: Date;
  children?: DocumentCategory[];
}

// 创建分类
export const createCategory = async (data: { categoryName: string; parentId?: number }) => {
  return request.post('/api/document/category/create', data);
};

// 获取用户分类列表
export const getUserCategories = async () => {
  return request.get('/api/document/category/my/list');
};

// 更新分类
export const updateCategory = async (data: { id: number; categoryName: string; parentId?: number }) => {
  return request.post('/api/document/category/update', data);
};

// 删除分类
export const deleteCategory = async (id: number) => {
  return request.post(`/api/document/category/delete?id=${id}`);
};