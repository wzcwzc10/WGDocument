import request from '../request';

export interface Document {
  id: number;
  userId: number;
  fileName: string;
  title: string;
  filePath: string;
  fileSize: number;
  fileType: string;
  parseStatus: number;
  categoryId?: string;
  categoryName?: string;
  wordCount?: number;
  content?: string;
  summary?: string;
  tags?: string;
  createTime: Date;
  updateTime: Date;
}

export interface DocumentUploadRequest {
  file: File;
  categoryId?: number;
}

export interface DocumentQueryRequest {
  page: number;
  pageSize: number;
  fileName?: string;
  fileType?: string;
  categoryId?: string;
}

// 上传文档
export const uploadDocument = async (data: FormData, onProgress?: (progress: number) => void) => {
  if (onProgress) {
    return request.post('/api/document/upload', data, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
      onUploadProgress: (progressEvent) => {
        if (progressEvent.total) {
          const progress = Math.round((progressEvent.loaded * 100) / progressEvent.total);
          onProgress(progress);
        }
      },
    });
  }
  return request.post('/api/document/upload', data, {
    headers: {
      'Content-Type': 'multipart/form-data',
    },
  });
};

// 查询文档列表
export const queryDocumentList = async (params: DocumentQueryRequest) => {
  // 将前端的 page 参数转换为后端需要的 current 参数
  const requestParams = {
    ...params,
    current: params.page, // 转换分页参数名
    page: undefined // 移除原有的 page 参数
  };
  return request.get('/api/document/my/list/page', { params: requestParams });
};

// 获取文档详情
export const getDocumentDetail = async (id: number) => {
  return request.get(`/api/document/get/vo?id=${id}`);
};

// 删除文档
export const deleteDocument = async (id: number) => {
  return request.delete(`/api/document/delete`, { data: { id } });
};

// 文档智能问答
export const askDocument = async (id: number, question: string) => {
  return request.post('/api/document/ask', { documentId: id, question });
};

// 提取文档关键信息
export const extractDocumentInfo = async (id: number) => {
  return request.post(`/api/document/extract?documentId=${id}`);
};

// 获取文档已提取的关键信息
export const getExtractedInfo = async (id: number) => {
  return request.get(`/api/document/extracted-info?documentId=${id}`);
};

// 获取文档的问答历史记录
export const getChatHistory = async (id: number) => {
  return request.get(`/api/document/chat-history?documentId=${id}`);
};

// 下载文档
export const downloadDocument = async (id: number) => {
  return request.get(`/api/document/download?id=${id}`, {
    responseType: 'blob',
    headers: {
      'Content-Type': 'application/octet-stream',
    },
  });
};

// 触发OCR识别
export const triggerOcrRecognize = async (id: number) => {
  return request.post(`/api/document/ocr/recognize?documentId=${id}`);
};