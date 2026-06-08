import { defineStore } from 'pinia';
import type { User, UserQuota } from '../api/user';
import { getCurrentUser, getCurrentUserQuota } from '../api/user';

export const useUserStore = defineStore('user', {
  state: () => ({
    user: null as User | null,
    quota: null as UserQuota | null,
    isLoading: false,
    error: null as string | null,
  }),
  getters: {
    isLoggedIn: (state) => !!state.user,
    isAdmin: (state) => state.user?.userRole === 0,
    isVip: (state) => state.user?.userRole === 2,
  },
  actions: {
    async fetchCurrentUser() {
      this.isLoading = true;
      this.error = null;
      try {
        const response = await getCurrentUser();
        if (response.data.code === 0) {
          this.user = response.data.data;
          // 获取用户配额信息
          await this.fetchUserQuota();
        }
      } catch (error) {
        this.error = 'Failed to fetch user information';
        this.user = null;
      } finally {
        this.isLoading = false;
      }
    },
    async fetchUserQuota() {
      this.isLoading = true;
      this.error = null;
      try {
        const response = await getCurrentUserQuota();
        if (response.data.code === 0) {
          this.quota = response.data.data;
        }
      } catch (error) {
        this.error = 'Failed to fetch user quota';
        this.quota = null;
      } finally {
        this.isLoading = false;
      }
    },
    setUser(user: User | null) {
      this.user = user;
    },
    clearUser() {
      this.user = null;
      this.quota = null;
    },
  },
});