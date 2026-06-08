import request from '../request';

export interface User {
  id: number;
  userName: string;
  userAccount: string;
  avatarUrl?: string;
  gender: number | null;
  userStatus: number;
  userRole: number;
  createTime: Date;
  updateTime: Date;
  token?: string;
}

export interface UserLoginRequest {
  userAccount: string;
  userPassword: string;
}

export interface UserRegisterRequest {
  userAccount: string;
  userPassword: string;
  checkPassword: string;
}

// 用户登录
export const userLogin = async (data: UserLoginRequest) => {
  return request.post('/api/user/login', data);
};

// 用户注册
export const userRegister = async (data: UserRegisterRequest) => {
  return request.post('/api/user/register', data);
};

// 获取当前用户信息
export const getCurrentUser = async () => {
  return request.get('/api/user/current');
};

// 更新用户信息
export const updateUser = async (data: Partial<User>) => {
  return request.post('/api/user/update/my', data);
};

// 用户登出
export const userLogout = async () => {
  return request.post('/api/user/logout');
};

// 获取当前用户配额信息
export interface UserQuota {
  id: number;
  userId: number;
  totalQuota: number;
  usedQuota: number;
  remainingQuota: number;
  resetTime: Date;
  createTime: Date;
  updateTime: Date;
}

export const getCurrentUserQuota = async () => {
  return request.get('/api/user/quota/current');
};

// 用户签到相关API
export const doCheckin = async () => {
  return request.post('/api/user/checkin');
};

export const checkTodayCheckin = async () => {
  return request.get('/api/user/checkin/today');
};

export const getContinuousCheckinDays = async () => {
  return request.get('/api/user/checkin/continuous-days');
};

export const getMonthCheckinCount = async () => {
  return request.get('/api/user/checkin/month-count');
};