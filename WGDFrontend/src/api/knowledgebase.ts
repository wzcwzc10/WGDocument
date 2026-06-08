import myAxios from '../request';

// 知识库API定义

export interface KnowledgeBase {
  id: number;
  name: string;
  description: string;
  userId: number;
  userName: string;
  status: number;
  documentCount: number;
  createTime: string;
  updateTime: string;
}

export interface KnowledgeBaseAddRequest {
  name: string;
  description: string;
  status: number;
}

export interface KnowledgeBaseUpdateRequest {
  id: number;
  name: string;
  description: string;
  status: number;
}

export interface KnowledgeBaseDocumentAddRequest {
  knowledgeBaseId: number;
  documentIds: number[];
}

/**
 * 创建知识库
 * @param data 知识库创建请求
 * @returns 知识库ID
 */
export const createKnowledgeBase = async (data: KnowledgeBaseAddRequest): Promise<number> => {
  const response = await myAxios.post<{ code: number; data: number; message: string }>(
    '/knowledgebase/add',
    data
  );
  return response.data.data;
};

/**
 * 更新知识库
 * @param data 知识库更新请求
 * @returns 是否更新成功
 */
export const updateKnowledgeBase = async (data: KnowledgeBaseUpdateRequest): Promise<boolean> => {
  const response = await myAxios.post<{ code: number; data: boolean; message: string }>(
    '/knowledgebase/update',
    data
  );
  return response.data.data;
};

/**
 * 删除知识库
 * @param knowledgeBaseId 知识库ID
 * @returns 是否删除成功
 */
export const deleteKnowledgeBase = async (knowledgeBaseId: number): Promise<boolean> => {
  const response = await myAxios.delete<{ code: number; data: boolean; message: string }>(
    '/knowledgebase/delete',
    { params: { knowledgeBaseId } }
  );
  return response.data.data;
};

/**
 * 获取知识库详情
 * @param knowledgeBaseId 知识库ID
 * @returns 知识库详情
 */
export const getKnowledgeBaseDetail = async (knowledgeBaseId: number): Promise<KnowledgeBase> => {
  const response = await myAxios.get<{ code: number; data: KnowledgeBase; message: string }>(
    '/knowledgebase/detail',
    { params: { knowledgeBaseId } }
  );
  return response.data.data;
};

/**
 * 获取用户的知识库列表
 * @returns 知识库列表
 */
export const getUserKnowledgeBases = async (): Promise<KnowledgeBase[]> => {
  const response = await myAxios.get<{ code: number; data: KnowledgeBase[]; message: string }>(
    '/knowledgebase/list'
  );
  return response.data.data;
};

/**
 * 向知识库添加文档
 * @param data 文档添加请求
 * @returns 是否添加成功
 */
export const addDocumentsToKnowledgeBase = async (data: KnowledgeBaseDocumentAddRequest): Promise<boolean> => {
  const response = await myAxios.post<{ code: number; data: boolean; message: string }>(
    '/knowledgebase/addDocuments',
    data
  );
  return response.data.data;
};

/**
 * 从知识库移除文档
 * @param knowledgeBaseId 知识库ID
 * @param documentId 文档ID
 * @returns 是否移除成功
 */
export const removeDocumentFromKnowledgeBase = async (knowledgeBaseId: number, documentId: number): Promise<boolean> => {
  const response = await myAxios.delete<{ code: number; data: boolean; message: string }>(
    '/knowledgebase/removeDocument',
    { params: { knowledgeBaseId, documentId } }
  );
  return response.data.data;
};

/**
 * 获取知识库中的文档列表
 * @param knowledgeBaseId 知识库ID
 * @returns 文档ID列表
 */
export const getDocumentsInKnowledgeBase = async (knowledgeBaseId: number): Promise<number[]> => {
  const response = await myAxios.get<{ code: number; data: number[]; message: string }>(
    '/knowledgebase/documents',
    { params: { knowledgeBaseId } }
  );
  return response.data.data;
};

/**
 * 基于知识库的智能问答
 * @param knowledgeBaseId 知识库ID
 * @param question 问题
 * @param topK 相关文档数量
 * @returns 问答结果
 */
export const askKnowledgeBase = async (knowledgeBaseId: number, question: string, topK?: number): Promise<any> => {
  const response = await myAxios.get<{ code: number; data: any; message: string }>(
    '/knowledgebase/ask',
    { params: { knowledgeBaseId, question, topK } }
  );
  return response.data.data;
};

/**
 * 基于多个知识库的智能问答
 * @param knowledgeBaseIds 知识库ID列表
 * @param question 问题
 * @param topK 相关文档数量
 * @returns 问答结果
 */
export const askMultipleKnowledgeBases = async (knowledgeBaseIds: number[], question: string, topK?: number): Promise<any> => {
  const response = await myAxios.post<{ code: number; data: any; message: string }>(
    '/knowledgebase/ask/multiple',
    {},
    { params: { knowledgeBaseIds: knowledgeBaseIds.join(','), question, topK } }
  );
  return response.data.data;
};
