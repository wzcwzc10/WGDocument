import request from '../request';

/**
 * 获取 BI 概览数据
 */
export function getBiOverview() {
  return request({
    url: '/api/bi/overview',
    method: 'get',
  });
}

/**
 * 获取用户趋势数据
 */
export function getUserTrend(days: number = 7) {
  return request({
    url: '/api/bi/user/trend',
    method: 'get',
    params: { days },
  });
}

/**
 * 获取文档趋势数据
 */
export function getDocumentTrend(days: number = 7) {
  return request({
    url: '/api/bi/document/trend',
    method: 'get',
    params: { days },
  });
}

/**
 * 获取问答趋势数据
 */
export function getQuestionTrend(days: number = 7) {
  return request({
    url: '/api/bi/question/trend',
    method: 'get',
    params: { days },
  });
}

/**
 * 获取文档类型分布
 */
export function getDocumentTypeDistribution() {
  return request({
    url: '/api/bi/document/type',
    method: 'get',
  });
}

/**
 * 获取用户活跃度排名
 */
export function getUserActivityRanking(limit: number = 10) {
  return request({
    url: '/api/bi/user/activity',
    method: 'get',
    params: { limit },
  });
}

/**
 * 获取热门关键词
 */
export function getHotKeywords(limit: number = 10) {
  return request({
    url: '/api/bi/keywords/hot',
    method: 'get',
    params: { limit },
  });
}

/**
 * 获取配额消耗趋势
 */
export function getQuotaUsageTrend(days: number = 7) {
  return request({
    url: '/api/bi/quota/trend',
    method: 'get',
    params: { days },
  });
}

/**
 * 获取用户文档趋势数据
 */
export function getUserDocumentTrend(days: number = 7) {
  return request({
    url: '/api/bi/user/document/trend',
    method: 'get',
    params: { days },
  });
}

/**
 * 获取用户配额消耗趋势数据
 */
export function getUserQuotaTrend(days: number = 7) {
  return request({
    url: '/api/bi/user/quota/trend',
    method: 'get',
    params: { days },
  });
}

/**
 * 获取文档解析成功率
 */
export function getParseSuccessRate(days: number = 7) {
  return request({
    url: '/api/bi/document/parse-rate',
    method: 'get',
    params: { days },
  });
}

/**
 * 获取完整仪表盘数据
 */
export function getDashboardData(days: number = 7) {
  return request({
    url: '/api/bi/dashboard',
    method: 'get',
    params: { days },
  });
}

/**
 * 手动触发统计任务
 */
export function runStatisticsTask(date?: string) {
  return request({
    url: '/api/bi/statistics/run',
    method: 'post',
    data: date ? { date } : {},
  });
}
