import request from '../request';

export interface Notice {
  id: number;
  title: string;
  content: string;
  publisherId: number;
  status: number;
  priority: number;
  createTime: Date;
  updateTime: Date;
}

// 获取公告列表（分页）
export const getNoticePage = async (pageNum: number = 1, pageSize: number = 10, status?: number) => {
  return request.get('/api/notice/list/page', { params: { pageNum, pageSize, status } });
};

// 获取公告详情
export const getNoticeDetail = async (id: number) => {
  return request.get(`/api/notice/detail/${id}`);
};

// 获取最新公告
export const getLatestNotices = async (limit: number = 5) => {
  return request.get('/api/notice/latest', { params: { limit } });
};

// 创建公告（管理员）
export const createNotice = async (data: Omit<Notice, 'id' | 'createTime' | 'updateTime'>) => {
  return request.post('/api/notice/add', data);
};

// 更新公告（管理员）
export const updateNotice = async (data: Notice) => {
  return request.post('/api/notice/update', data);
};

// 删除公告（管理员）
export const deleteNotice = async (id: number) => {
  return request.post(`/api/notice/delete/${id}`);
};
