import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import { authApi } from '../api';

export const useAuthStore = create(
  persist(
    (set, get) => ({
      user: null,
      accessToken: null,
      refreshToken: null,
      isAuthenticated: false,

      login: (accessToken, refreshToken, userData) => {
        localStorage.setItem('accessToken', accessToken);
        localStorage.setItem('refreshToken', refreshToken);
        localStorage.setItem('userId', userData?.userId || '');
        localStorage.setItem('userRole', userData?.role || '');
        set({ user: userData, accessToken, refreshToken, isAuthenticated: true });
      },

      logout: () => {
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
        localStorage.removeItem('userId');
        localStorage.removeItem('userRole');
        set({ user: null, accessToken: null, refreshToken: null, isAuthenticated: false });
      },

      updateUser: (updates) => set(s => ({ user: { ...s.user, ...updates } })),

      fetchMe: async () => {
        try {
          const { data } = await authApi.getMe();
          localStorage.setItem('userId', data?.id || get().user?.userId || '');
          localStorage.setItem('userRole', data?.role || get().user?.role || '');
          set({ user: data });
        } catch {
          get().logout();
        }
      },
    }),
    { name: 'kadapa-auth', partialize: s => ({ accessToken: s.accessToken, refreshToken: s.refreshToken, user: s.user, isAuthenticated: s.isAuthenticated }) }
  )
);
