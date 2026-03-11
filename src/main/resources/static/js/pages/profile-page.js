import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {deleteMyAccount as apiDeleteMyAccount, fetchProfile} from '../students/api.js';

const { createApp } = window.Vue;

createApp({
  data() {
    return {
      loading: false,
      error: '',
      currentUser: {
        name: '',
        style: ''
      },
      profile: null
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.name = localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    this.loadProfile();
  },
  methods: {
    roleName(style) {
      const value = Number(style);
      if (value === 2) return '管理员';
      if (value === 3) return '企业用户';
      return '学生用户';
    },
    go(path) {
      window.location.href = path;
    },
    logout() {
      clearAuth();
      redirectToLogin();
    },
    async loadProfile() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchProfile(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.profile = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.profile = null;
      } finally {
        this.loading = false;
      }
    },
    async deleteMyAccount() {
      if (!ensureAuthed()) return;
      if (!confirm('确认注销当前账号吗？此操作会删除你的所有个人信息、简历与留言，且不可恢复。')) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteMyAccount(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('注销失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        clearAuth();
        redirectToLogin();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
