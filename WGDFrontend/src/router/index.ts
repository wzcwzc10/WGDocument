import { createRouter, createWebHistory } from 'vue-router';
import CommonLayout from '../layouts/CommonLayout.vue';

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      component: CommonLayout,
      children: [
        {
          path: '',
          name: 'home',
          component: () => import('../views/HomeView.vue'),
        },
        {
          path: '/document/list',
          name: 'documentList',
          component: () => import('../views/DocumentListView.vue'),
        },
        {
          path: '/document/:id',
          name: 'documentDetail',
          component: () => import('../views/DocumentDetailView.vue'),
        },
        {
          path: '/upload',
          name: 'upload',
          component: () => import('../views/UploadView.vue'),
        },
        {
          path: '/category/manage',
          name: 'categoryManage',
          component: () => import('../views/CategoryManageView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: '/notice/list',
          name: 'noticeList',
          component: () => import('../views/NoticeListView.vue'),
        },
        {
          path: '/notice/detail/:id',
          name: 'noticeDetail',
          component: () => import('../views/NoticeDetailView.vue'),
        },
        {
          path: '/bi',
          name: 'bi',
          component: () => import('../views/BiView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: '/about',
          name: 'about',
          component: () => import('../views/AboutView.vue'),
        },
        { // 知识库列表
          path: '/knowledgebase/list',
          name: 'knowledgeBaseList',
          component: () => import('../views/KnowledgeBaseListView.vue'),
          meta: { requiresAuth: true },
        },
        { // 知识库详情
          path: '/knowledgebase/:id',
          name: 'knowledgeBaseDetail',
          component: () => import('../views/KnowledgeBaseDetailView.vue'),
          meta: { requiresAuth: true },
        },
        { // 知识库创建
          path: '/knowledgebase/create',
          name: 'knowledgeBaseCreate',
          component: () => import('../views/KnowledgeBaseCreateView.vue'),
          meta: { requiresAuth: true },
        },
        { // 知识库编辑
          path: '/knowledgebase/edit/:id',
          name: 'knowledgeBaseEdit',
          component: () => import('../views/KnowledgeBaseEditView.vue'),
          meta: { requiresAuth: true },
        },
      ],
    },
    {
      path: '/user',
      children: [
        {
          path: 'login',
          name: 'login',
          component: () => import('../views/UserLoginView.vue'),
        },
        {
          path: 'register',
          name: 'register',
          component: () => import('../views/UserRegisterView.vue'),
        },
        {
          path: '/user/profile',
          name: 'profile',
          component: () => import('../views/UserProfileView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: '/user/checkin',
          name: 'dailyCheckIn',
          component: () => import('../views/DailyCheckIn.vue'),
          meta: { requiresAuth: true },
        },
      ],
    },
  ],
});

// 路由守卫
router.beforeEach((to, from) => {
  const isLoggedIn = localStorage.getItem('user') !== null;

  if (to.matched.some(record => record.meta.requiresAuth)) {
    if (!isLoggedIn) {
      return { name: 'login', query: { redirect: to.fullPath } };
    }
  }
});

export default router;