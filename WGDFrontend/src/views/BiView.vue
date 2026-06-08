<template>
  <div class="bi-container">
    <div class="bi-header">
      <h2 class="bi-title">📊 智能 BI 分析系统</h2>
      <div class="bi-controls">
        <el-select v-model="timeRange" placeholder="选择时间范围" @change="loadData">
          <el-option label="最近 7 天" :value="7" />
          <el-option label="最近 15 天" :value="15" />
          <el-option label="最近 30 天" :value="30" />
        </el-select>
        <el-button type="primary" @click="loadData" :loading="loading">
          <el-icon><RefreshRight /></el-icon>
          刷新数据
        </el-button>
        <el-tag type="info" size="small">
          上次更新: {{ lastUpdateTime }}
        </el-tag>
      </div>
    </div>

    <!-- 概览卡片 -->
    <el-row :gutter="20" class="overview-cards">
      <el-col :xs="24" :sm="12" :md="6" v-if="isAdmin">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon user-icon">
              <el-icon><User /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overview.totalUsers }}</div>
              <div class="stat-label">总用户数</div>
              <div class="stat-trend positive">
                +{{ overview.todayNewUsers }} 今日新增
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6" v-if="isAdmin">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon doc-icon">
              <el-icon><Document /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overview.totalDocuments }}</div>
              <div class="stat-label">总文档数</div>
              <div class="stat-trend positive">
                +{{ overview.todayNewDocuments }} 今日新增
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6" v-if="!isAdmin">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon doc-icon">
              <el-icon><Document /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overview.totalDocuments }}</div>
              <div class="stat-label">我的文档数</div>
              <div class="stat-trend positive">
                +{{ overview.todayDocuments }} 今日新增
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon question-icon">
              <el-icon><ChatDotRound /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overview.totalQuestions }}</div>
              <div class="stat-label">总问答数</div>
              <div class="stat-trend positive">
                +{{ overview.todayQuestions }} 今日新增
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon token-icon">
              <el-icon><DataLine /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ formatNumber(overview.totalQuotaUsage) }}</div>
              <div class="stat-label">总配额消耗</div>
              <div class="stat-trend">
                {{ formatNumber(overview.todayQuotaUsage) }} 今日消耗
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6" v-if="!isAdmin">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon user-icon">
              <el-icon><DataLine /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overview.remainingQuota }}</div>
              <div class="stat-label">剩余配额</div>
              <div class="stat-trend">
                {{ overview.totalQuota }} 总配额
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 趋势图表 -->
    <el-row :gutter="20" class="chart-row">
      <el-col :xs="24" :md="12" v-if="isAdmin">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>用户增长趋势</span>
            </div>
          </template>
          <div ref="userTrendChart" class="chart-container"></div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12" v-if="isAdmin">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>文档增长趋势</span>
            </div>
          </template>
          <div ref="documentTrendChart" class="chart-container"></div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12" v-if="!isAdmin">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>我的文档趋势</span>
            </div>
          </template>
          <div ref="userDocumentTrendChart" class="chart-container"></div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12" v-if="!isAdmin">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>我的配额消耗趋势</span>
            </div>
          </template>
          <div ref="userQuotaTrendChart" class="chart-container"></div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="isAdmin ? 12 : 24">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>{{ isAdmin ? '问答趋势' : '我的问答趋势' }}</span>
            </div>
          </template>
          <div ref="questionTrendChart" class="chart-container"></div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12" v-if="isAdmin">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>配额消耗趋势</span>
            </div>
          </template>
          <div ref="tokenTrendChart" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 分布图表 (仅管理员) -->
    <el-row :gutter="20" class="chart-row" v-if="isAdmin">
      <el-col :xs="24" :md="8">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>文档类型分布</span>
            </div>
          </template>
          <div ref="docTypeChart" class="chart-container"></div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="8">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>用户活跃度 TOP10</span>
            </div>
          </template>
          <div ref="userActivityChart" class="chart-container"></div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="8">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>热门关键词 TOP10</span>
            </div>
          </template>
          <div ref="hotKeywordsChart" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 解析成功率 (仅管理员) -->
    <el-row :gutter="20" class="chart-row" v-if="isAdmin">
      <el-col :xs="24" :md="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>文档解析成功率</span>
            </div>
          </template>
          <div class="parse-rate-container">
            <el-progress
              type="dashboard"
              :percentage="parseRate.successRate"
              :color="getParseRateColor"
              :format="formatParseRate"
            />
            <div class="parse-details">
              <el-descriptions :column="2" border>
                <el-descriptions-item label="总文档数">{{ parseRate.total || 0 }}</el-descriptions-item>
                <el-descriptions-item label="成功">{{ parseRate.success || 0 }}</el-descriptions-item>
                <el-descriptions-item label="解析中">{{ parseRate.processing || 0 }}</el-descriptions-item>
                <el-descriptions-item label="失败">{{ parseRate.failed || 0 }}</el-descriptions-item>
              </el-descriptions>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>系统统计</span>
            </div>
          </template>
          <div class="system-stats">
            <el-descriptions :column="1" border>
              <el-descriptions-item label="活跃用户 (近 7 天)">
                <el-tag type="success">{{ overview.activeUsers }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="文档解析成功率">
                <el-tag :type="overview.successRate >= 90 ? 'success' : overview.successRate >= 70 ? 'warning' : 'danger'">
                  {{ overview.successRate }}%
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="平均解析时长">
                <el-tag>{{ overview.avgParseTime }} 秒</el-tag>
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick, onUnmounted, computed } from 'vue';
import { User, Document, ChatDotRound, DataLine, RefreshRight } from '@element-plus/icons-vue';
import * as echarts from 'echarts';
import {
  getBiOverview,
  getUserTrend,
  getDocumentTrend,
  getQuestionTrend,
  getQuotaUsageTrend,
  getDocumentTypeDistribution,
  getUserActivityRanking,
  getHotKeywords,
  getParseSuccessRate,
  getUserDocumentTrend,
  getUserQuotaTrend,
} from '@/api/bi';
import { useUserStore } from '@/stores/userStore';
import { ElMessage } from 'element-plus';

const userStore = useUserStore();
const isAdmin = computed(() => userStore.isAdmin);

const loading = ref(false);
const timeRange = ref(7);
const lastUpdateTime = ref('');
const autoRefreshTimer = ref<number | null>(null);
const userTrendChart = ref<HTMLElement | null>(null);
const documentTrendChart = ref<HTMLElement | null>(null);
const questionTrendChart = ref<HTMLElement | null>(null);
const tokenTrendChart = ref<HTMLElement | null>(null);
const userDocumentTrendChart = ref<HTMLElement | null>(null);
const userQuotaTrendChart = ref<HTMLElement | null>(null);
const docTypeChart = ref<HTMLElement | null>(null);
const userActivityChart = ref<HTMLElement | null>(null);
const hotKeywordsChart = ref<HTMLElement | null>(null);

const overview = reactive({
  totalUsers: 0,
  totalDocuments: 0,
  totalQuestions: 0,
  totalQuotaUsage: 0,
  todayNewUsers: 0,
  todayNewDocuments: 0,
  todayDocuments: 0,
  todayNewQuestions: 0,
  todayQuestions: 0,
  todayQuotaUsage: 0,
  activeUsers: 0,
  successRate: 0,
  avgParseTime: 0,
  remainingQuota: 0,
  totalQuota: 0,
});

const parseRate = reactive({
  total: 0,
  success: 0,
  processing: 0,
  failed: 0,
  successRate: 0,
});

let userTrendInstance: echarts.ECharts | null = null;
let documentTrendInstance: echarts.ECharts | null = null;
let questionTrendInstance: echarts.ECharts | null = null;
let tokenTrendInstance: echarts.ECharts | null = null;
let userDocumentTrendInstance: echarts.ECharts | null = null;
let userQuotaTrendInstance: echarts.ECharts | null = null;
let docTypeInstance: echarts.ECharts | null = null;
let userActivityInstance: echarts.ECharts | null = null;
let hotKeywordsInstance: echarts.ECharts | null = null;

const formatNumber = (num: number): string => {
  if (num >= 1000000) {
    return (num / 1000000).toFixed(1) + 'M';
  }
  if (num >= 1000) {
    return (num / 1000).toFixed(1) + 'K';
  }
  return num.toString();
};

const getParseRateColor = (percentage: number) => {
  if (percentage >= 90) return '#67C23A';
  if (percentage >= 70) return '#E6A23C';
  return '#F56C6C';
};

const formatParseRate = (percentage: number) => {
  return `${percentage.toFixed(1)}%`;
};

const loadOverview = async () => {
  try {
    const res = await getBiOverview();
    if (res.data.code === 0 && res.data.data) {
      if (isAdmin.value) {
        Object.assign(overview, res.data.data);
      } else {
        overview.totalDocuments = res.data.data.totalDocuments || 0;
        overview.totalQuestions = res.data.data.totalQuestions || 0;
        overview.totalQuotaUsage = res.data.data.totalQuotaUsage || 0;
        overview.todayDocuments = res.data.data.todayDocuments || 0;
        overview.todayQuestions = res.data.data.todayQuestions || 0;
        overview.todayQuotaUsage = res.data.data.todayQuotaUsage || 0;
        overview.remainingQuota = res.data.data.remainingQuota || 0;
        overview.totalQuota = res.data.data.totalQuota || 0;
      }
    }
  } catch (error) {
    console.error('加载概览数据失败:', error);
  }
};

const loadParseRate = async () => {
  try {
    const res = await getParseSuccessRate(timeRange.value);
    if (res.data.code === 0 && res.data.data) {
      Object.assign(parseRate, res.data.data);
    }
  } catch (error) {
    console.error('加载解析成功率失败:', error);
  }
};

const loadUserTrend = async () => {
  try {
    const res = await getUserTrend(timeRange.value);
    if (res.data.code === 0 && res.data.data && userTrendInstance) {
      const chartData = res.data.data.map((item: any) => Number(item.value));
      const xAxisData = res.data.data.map((item: any) => item.name);
      
      // 检查是否有有效数据
      const hasData = chartData.some((item: number) => item > 0);
      
      const option = {
        tooltip: {
          trigger: 'axis',
        },
        xAxis: {
          type: 'category',
          data: xAxisData,
          axisLabel: {
            rotate: 45,
          },
        },
        yAxis: {
          type: 'value',
        },
        series: [
          {
            data: chartData,
            type: 'line',
            smooth: true,
            itemStyle: {
              color: '#409EFF',
            },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(64,158,255,0.5)' },
                { offset: 1, color: 'rgba(64,158,255,0.05)' },
              ]),
            },
          },
        ],
        title: { 
          show: !hasData,
          text: hasData ? '' : '暂无用户趋势数据', 
          left: 'center', 
          top: 'center', 
          textStyle: { color: '#909399', fontSize: 14 } 
        }
      };
      userTrendInstance.setOption(option);
    }
  } catch (error) {
    console.error('加载用户趋势失败:', error);
  }
};

const loadDocumentTrend = async () => {
  try {
    const res = await getDocumentTrend(timeRange.value);
    if (res.data.code === 0 && res.data.data && documentTrendInstance) {
      const chartData = res.data.data.map((item: any) => Number(item.value));
      const xAxisData = res.data.data.map((item: any) => item.name);
      
      // 检查是否有有效数据
      const hasData = chartData.some((item: number) => item > 0);
      
      const option = {
        tooltip: {
          trigger: 'axis',
        },
        xAxis: {
          type: 'category',
          data: xAxisData,
          axisLabel: {
            rotate: 45,
          },
        },
        yAxis: {
          type: 'value',
        },
        series: [
          {
            data: chartData,
            type: 'line',
            smooth: true,
            itemStyle: {
              color: '#67C23A',
            },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(103,194,58,0.5)' },
                { offset: 1, color: 'rgba(103,194,58,0.05)' },
              ]),
            },
          },
        ],
        title: { 
          show: !hasData,
          text: hasData ? '' : '暂无文档趋势数据', 
          left: 'center', 
          top: 'center', 
          textStyle: { color: '#909399', fontSize: 14 } 
        }
      };
      documentTrendInstance.setOption(option);
    }
  } catch (error) {
    console.error('加载文档趋势失败:', error);
  }
};

const loadQuestionTrend = async () => {
  try {
    const res = await getQuestionTrend(timeRange.value);
    if (res.data.code === 0 && res.data.data && questionTrendInstance) {
      const chartData = res.data.data.map((item: any) => Number(item.value));
      const xAxisData = res.data.data.map((item: any) => item.name);
      
      // 检查是否有有效数据
      const hasData = chartData.some((item: number) => item > 0);
      
      const option = {
        tooltip: {
          trigger: 'axis',
        },
        xAxis: {
          type: 'category',
          data: xAxisData,
          axisLabel: {
            rotate: 45,
          },
        },
        yAxis: {
          type: 'value',
        },
        series: [
          {
            data: chartData,
            type: 'line',
            smooth: true,
            itemStyle: {
              color: '#E6A23C',
            },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(230,162,60,0.5)' },
                { offset: 1, color: 'rgba(230,162,60,0.05)' },
              ]),
            },
          },
        ],
        title: { 
          show: !hasData,
          text: hasData ? '' : '暂无问答趋势数据', 
          left: 'center', 
          top: 'center', 
          textStyle: { color: '#909399', fontSize: 14 } 
        }
      };
      questionTrendInstance.setOption(option);
    }
  } catch (error) {
    console.error('加载问答趋势失败:', error);
  }
};

const loadQuotaUsageTrend = async () => {
  try {
    const res = await getQuotaUsageTrend(timeRange.value);
    if (res.data.code === 0 && res.data.data && tokenTrendInstance) {
      const chartData = res.data.data.map((item: any) => Number(item.value));
      const xAxisData = res.data.data.map((item: any) => item.name);

      const hasData = chartData.some((item: number) => item > 0);

      const option = {
        tooltip: {
          trigger: 'axis',
        },
        xAxis: {
          type: 'category',
          data: xAxisData,
          axisLabel: {
            rotate: 45,
          },
        },
        yAxis: {
          type: 'value',
          axisLabel: {
            formatter: (value: number) => formatNumber(value),
          },
        },
        series: [
          {
            data: chartData,
            type: 'line',
            smooth: true,
            itemStyle: {
              color: '#F56C6C',
            },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(245,108,108,0.5)' },
                { offset: 1, color: 'rgba(245,108,108,0.05)' },
              ]),
            },
          },
        ],
        title: {
          show: !hasData,
          text: hasData ? '' : '暂无配额消耗数据',
          left: 'center',
          top: 'center',
          textStyle: { color: '#909399', fontSize: 14 }
        }
      };
      tokenTrendInstance.setOption(option);
    }
  } catch (error) {
    console.error('加载配额消耗趋势失败:', error);
  }
};

const loadUserDocumentTrend = async () => {
  try {
    const res = await getUserDocumentTrend(timeRange.value);
    if (res.data.code === 0 && res.data.data && userDocumentTrendInstance) {
      const chartData = res.data.data.map((item: any) => Number(item.value));
      const xAxisData = res.data.data.map((item: any) => item.name);

      const hasData = chartData.some((item: number) => item > 0);

      const option = {
        tooltip: {
          trigger: 'axis',
        },
        xAxis: {
          type: 'category',
          data: xAxisData,
          axisLabel: {
            rotate: 45,
          },
        },
        yAxis: {
          type: 'value',
        },
        series: [
          {
            data: chartData,
            type: 'line',
            smooth: true,
            itemStyle: {
              color: '#67C23A',
            },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(103,194,58,0.5)' },
                { offset: 1, color: 'rgba(103,194,58,0.05)' },
              ]),
            },
          },
        ],
        title: {
          show: !hasData,
          text: hasData ? '' : '暂无文档趋势数据',
          left: 'center',
          top: 'center',
          textStyle: { color: '#909399', fontSize: 14 }
        }
      };
      userDocumentTrendInstance.setOption(option);
    }
  } catch (error) {
    console.error('加载我的文档趋势失败:', error);
  }
};

const loadUserQuotaTrend = async () => {
  try {
    const res = await getUserQuotaTrend(timeRange.value);
    if (res.data.code === 0 && res.data.data && userQuotaTrendInstance) {
      const chartData = res.data.data.map((item: any) => Number(item.value));
      const xAxisData = res.data.data.map((item: any) => item.name);

      const hasData = chartData.some((item: number) => item > 0);

      const option = {
        tooltip: {
          trigger: 'axis',
        },
        xAxis: {
          type: 'category',
          data: xAxisData,
          axisLabel: {
            rotate: 45,
          },
        },
        yAxis: {
          type: 'value',
          axisLabel: {
            formatter: (value: number) => formatNumber(value),
          },
        },
        series: [
          {
            data: chartData,
            type: 'line',
            smooth: true,
            itemStyle: {
              color: '#F56C6C',
            },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(245,108,108,0.5)' },
                { offset: 1, color: 'rgba(245,108,108,0.05)' },
              ]),
            },
          },
        ],
        title: {
          show: !hasData,
          text: hasData ? '' : '暂无配额消耗数据',
          left: 'center',
          top: 'center',
          textStyle: { color: '#909399', fontSize: 14 }
        }
      };
      userQuotaTrendInstance.setOption(option);
    }
  } catch (error) {
    console.error('加载我的配额消耗趋势失败:', error);
  }
};

const loadDocTypeDistribution = async () => {
  try {
    const res = await getDocumentTypeDistribution();
    if (res.data.code === 0 && res.data.data && docTypeInstance) {
      const chartData = res.data.data.map((item: any) => ({
        value: Number(item.value),
        name: item.name,
      }));
      
      // 检查是否有有效数据
      const hasData = chartData.length > 0 && chartData.some((item: { value: number; name: string }) => item.value > 0);
      
      const option = {
        tooltip: {
          trigger: 'item',
        },
        legend: {
          orient: 'vertical',
          left: 'left',
        },
        series: [
          {
            name: '文档类型',
            type: 'pie',
            radius: '50%',
            data: chartData,
            emphasis: {
              itemStyle: {
                shadowBlur: 10,
                shadowOffsetX: 0,
                shadowColor: 'rgba(0, 0, 0, 0.5)',
              },
            },
          },
        ],
        title: { 
          show: !hasData,
          text: hasData ? '' : '暂无文档类型数据', 
          left: 'center', 
          top: 'center', 
          textStyle: { color: '#909399', fontSize: 14 } 
        }
      };
      docTypeInstance.setOption(option);
    }
  } catch (error) {
    console.error('加载文档类型分布失败:', error);
  }
};

const loadUserActivity = async () => {
  try {
    const res = await getUserActivityRanking(10);
    if (res.data.code === 0 && res.data.data && userActivityInstance) {
      const chartData = res.data.data.map((item: any) => Number(item.value)).reverse();
      const yAxisData = res.data.data.map((item: any) => item.name).reverse();
      
      // 检查是否有有效数据
      const hasData = chartData.some((item: number) => item > 0);
      
      const option = {
        tooltip: {
          trigger: 'axis',
          axisPointer: {
            type: 'shadow',
          },
        },
        xAxis: {
          type: 'value',
        },
        yAxis: {
          type: 'category',
          data: yAxisData,
          axisLabel: {
            interval: 0,
          },
        },
        series: [
          {
            name: '活跃度',
            type: 'bar',
            data: chartData,
            itemStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                { offset: 0, color: '#83bff6' },
                { offset: 0.5, color: '#188df0' },
                { offset: 1, color: '#188df0' },
              ]),
            },
          },
        ],
        title: { 
          show: !hasData,
          text: hasData ? '' : '暂无用户活跃度数据', 
          left: 'center', 
          top: 'center', 
          textStyle: { color: '#909399', fontSize: 14 } 
        }
      };
      userActivityInstance.setOption(option);
    }
  } catch (error) {
    console.error('加载用户活跃度失败:', error);
  }
};

const loadHotKeywords = async () => {
  try {
    const res = await getHotKeywords(10);
    if (res.data.code === 0 && res.data.data && hotKeywordsInstance) {
      const chartData = res.data.data.map((item: any) => Number(item.value)).reverse();
      const yAxisData = res.data.data.map((item: any) => item.name).reverse();
      
      // 检查是否有有效数据
      const hasData = chartData.some((item: number) => item > 0);
      
      const option = {
        tooltip: {
          trigger: 'axis',
          axisPointer: {
            type: 'shadow',
          },
        },
        xAxis: {
          type: 'value',
        },
        yAxis: {
          type: 'category',
          data: yAxisData,
          axisLabel: {
            interval: 0,
            fontSize: 10,
          },
        },
        series: [
          {
            name: '热度',
            type: 'bar',
            data: chartData,
            itemStyle: {
              color: '#95d475',
            },
          },
        ],
        title: { 
          show: !hasData,
          text: hasData ? '' : '暂无热门关键词数据', 
          left: 'center', 
          top: 'center', 
          textStyle: { color: '#909399', fontSize: 14 } 
        }
      };
      hotKeywordsInstance.setOption(option);
    }
  } catch (error) {
    console.error('加载热门关键词失败:', error);
  }
};

const loadData = async () => {
  loading.value = true;
  try {
    const loadFunctions = [];

    loadFunctions.push(loadOverview());

    if (isAdmin.value) {
      loadFunctions.push(loadParseRate());
      loadFunctions.push(loadUserTrend());
      loadFunctions.push(loadDocumentTrend());
      loadFunctions.push(loadQuestionTrend());
      loadFunctions.push(loadQuotaUsageTrend());
      loadFunctions.push(loadDocTypeDistribution());
      loadFunctions.push(loadUserActivity());
      loadFunctions.push(loadHotKeywords());
    } else {
      loadFunctions.push(loadQuestionTrend());
      loadFunctions.push(loadUserDocumentTrend());
      loadFunctions.push(loadUserQuotaTrend());
    }

    await Promise.all(loadFunctions);

    const now = new Date();
    lastUpdateTime.value = now.toLocaleTimeString();
    ElMessage.success('数据加载成功');
  } catch (error) {
    console.error('加载数据失败:', error);
    ElMessage.error('加载数据失败，请稍后重试');
  } finally {
    loading.value = false;
  }
};

// 开启自动刷新
const startAutoRefresh = () => {
  // 清除已有定时器
  if (autoRefreshTimer.value) {
    clearInterval(autoRefreshTimer.value);
  }
  // 每30秒自动刷新一次
  autoRefreshTimer.value = window.setInterval(() => {
    loadData();
  }, 30000);
};

// 停止自动刷新
const stopAutoRefresh = () => {
  if (autoRefreshTimer.value) {
    clearInterval(autoRefreshTimer.value);
    autoRefreshTimer.value = null;
  }
};

const initCharts = () => {
  if (userTrendChart.value) {
    userTrendInstance = echarts.init(userTrendChart.value);
    // 添加默认配置，处理无数据情况
    userTrendInstance.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: [], axisLabel: { rotate: 45 } },
      yAxis: { type: 'value' },
      series: [{ type: 'line', smooth: true, data: [] }],
      title: { text: '暂无用户趋势数据', left: 'center', top: 'center', textStyle: { color: '#909399', fontSize: 14 } }
    });
  }
  if (documentTrendChart.value) {
    documentTrendInstance = echarts.init(documentTrendChart.value);
    documentTrendInstance.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: [], axisLabel: { rotate: 45 } },
      yAxis: { type: 'value' },
      series: [{ type: 'line', smooth: true, data: [] }],
      title: { text: '暂无文档趋势数据', left: 'center', top: 'center', textStyle: { color: '#909399', fontSize: 14 } }
    });
  }
  if (questionTrendChart.value) {
    questionTrendInstance = echarts.init(questionTrendChart.value);
    questionTrendInstance.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: [], axisLabel: { rotate: 45 } },
      yAxis: { type: 'value' },
      series: [{ type: 'line', smooth: true, data: [] }],
      title: { text: '暂无问答趋势数据', left: 'center', top: 'center', textStyle: { color: '#909399', fontSize: 14 } }
    });
  }
  if (tokenTrendChart.value) {
    tokenTrendInstance = echarts.init(tokenTrendChart.value);
    tokenTrendInstance.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: [], axisLabel: { rotate: 45 } },
      yAxis: { type: 'value', axisLabel: { formatter: (value: number) => formatNumber(value) } },
      series: [{ type: 'line', smooth: true, data: [] }],
      title: { text: '暂无Token消耗数据', left: 'center', top: 'center', textStyle: { color: '#909399', fontSize: 14 } }
    });
  }
  if (userDocumentTrendChart.value) {
    userDocumentTrendInstance = echarts.init(userDocumentTrendChart.value);
    userDocumentTrendInstance.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: [], axisLabel: { rotate: 45 } },
      yAxis: { type: 'value' },
      series: [{ type: 'line', smooth: true, data: [] }],
      title: { text: '暂无文档趋势数据', left: 'center', top: 'center', textStyle: { color: '#909399', fontSize: 14 } }
    });
  }
  if (userQuotaTrendChart.value) {
    userQuotaTrendInstance = echarts.init(userQuotaTrendChart.value);
    userQuotaTrendInstance.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: [], axisLabel: { rotate: 45 } },
      yAxis: { type: 'value', axisLabel: { formatter: (value: number) => formatNumber(value) } },
      series: [{ type: 'line', smooth: true, data: [] }],
      title: { text: '暂无配额消耗数据', left: 'center', top: 'center', textStyle: { color: '#909399', fontSize: 14 } }
    });
  }
  if (docTypeChart.value) {
    docTypeInstance = echarts.init(docTypeChart.value);
    docTypeInstance.setOption({
      tooltip: { trigger: 'item' },
      legend: { orient: 'vertical', left: 'left' },
      series: [{ name: '文档类型', type: 'pie', radius: '50%', data: [] }],
      title: { text: '暂无文档类型数据', left: 'center', top: 'center', textStyle: { color: '#909399', fontSize: 14 } }
    });
  }
  if (userActivityChart.value) {
    userActivityInstance = echarts.init(userActivityChart.value);
    userActivityInstance.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      xAxis: { type: 'value' },
      yAxis: { type: 'category', data: [] },
      series: [{ type: 'bar', data: [] }],
      title: { text: '暂无用户活跃度数据', left: 'center', top: 'center', textStyle: { color: '#909399', fontSize: 14 } }
    });
  }
  if (hotKeywordsChart.value) {
    hotKeywordsInstance = echarts.init(hotKeywordsChart.value);
    hotKeywordsInstance.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      xAxis: { type: 'value' },
      yAxis: { type: 'category', data: [] },
      series: [{ type: 'bar', data: [] }],
      title: { text: '暂无热门关键词数据', left: 'center', top: 'center', textStyle: { color: '#909399', fontSize: 14 } }
    });
  }
};

onMounted(() => {
  nextTick(() => {
    initCharts();
    loadData();
    startAutoRefresh();
    
    window.addEventListener('resize', () => {
      userTrendInstance?.resize();
      documentTrendInstance?.resize();
      questionTrendInstance?.resize();
      tokenTrendInstance?.resize();
      userDocumentTrendInstance?.resize();
      userQuotaTrendInstance?.resize();
      docTypeInstance?.resize();
      userActivityInstance?.resize();
      hotKeywordsInstance?.resize();
    });
  });
});

// 组件卸载时停止自动刷新
onUnmounted(() => {
  stopAutoRefresh();
});
</script>

<style scoped>
.bi-container {
  padding: 20px;
  min-height: calc(100vh - 84px);
  background-color: #f5f7fa;
}

.bi-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 10px;
}

.bi-title {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.bi-controls {
  display: flex;
  gap: 10px;
  align-items: center;
}

.overview-cards {
  margin-bottom: 20px;
}

.stat-card {
  height: 100%;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 15px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
}

.user-icon {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.doc-icon {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  color: white;
}

.question-icon {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
  color: white;
}

.token-icon {
  background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
  color: white;
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 5px;
}

.stat-trend {
  font-size: 12px;
  color: #606266;
}

.stat-trend.positive {
  color: #67c23a;
}

.chart-row {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 500;
}

.chart-container {
  height: 300px;
  width: 100%;
}

.parse-rate-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
}

.parse-details {
  width: 100%;
}

.system-stats {
  padding: 10px;
}

@media (max-width: 768px) {
  .bi-header {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .bi-controls {
    width: 100%;
  }
  
  .bi-controls :deep(.el-select) {
    flex: 1;
  }
}
</style>
