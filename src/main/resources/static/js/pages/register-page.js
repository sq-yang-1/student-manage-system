import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {createUser as apiCreateUser, deleteUser as apiDeleteUser, fetchUsers} from '../students/api.js';
import {getPageNumbers} from '../students/pagination.js';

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
      users: [],
      registerForm: {
        name: '',
        password: '',
        mail: '',
        style: 1
      },
      registerOk: '',
      pagination: {
        currentPage: 1,
        pageSize: 10,
        total: 0,
        totalPages: 0
      }
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.name = localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    if (Number(this.currentUser.style) === 2) {
      this.loadUsers();
    }
  },
  computed: {
    startItem() {
      if (this.pagination.total === 0) return 0;
      return (this.pagination.currentPage - 1) * this.pagination.pageSize + 1;
    },
    endItem() {
      if (this.pagination.total === 0) return 0;
      return Math.min(this.pagination.currentPage * this.pagination.pageSize, this.pagination.total);
    }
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
    async loadUsers() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchUsers(this.pagination.currentPage, this.pagination.pageSize, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (resp.status === 403) throw new Error('无权限（仅管理员可用）');
        if (!resp.ok) throw new Error('HTTP ' + resp.status);

        const data = await resp.json();
        this.users = data.users || [];
        this.pagination.total = data.total || 0;
        this.pagination.totalPages = data.totalPages || 0;
        this.pagination.currentPage = data.currentPage || 1;
      } catch (e) {
        this.error = e.message || '未知错误';
        this.users = [];
      } finally {
        this.loading = false;
      }
    },
    changePage(page) {
      if (page < 1 || page > this.pagination.totalPages || page === this.pagination.currentPage) return;
      this.pagination.currentPage = page;
      this.loadUsers();
    },
    changePageSize() {
      this.pagination.currentPage = 1;
      this.loadUsers();
    },
    getPageNumbers() {
      return getPageNumbers(this.pagination.currentPage, this.pagination.totalPages);
    },
    async createUser() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      this.registerOk = '';
      try {
        const resp = await apiCreateUser({
          name: this.registerForm.name,
          password: this.registerForm.password,
          mail: this.registerForm.mail || null,
          style: this.registerForm.style
        }, getAuthHeader());

        if (handleUnauthorized(resp)) return;
        if (resp.status === 403) throw new Error('无权限（仅管理员可用）');
        if (resp.status === 409) throw new Error('用户名已存在');
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('创建失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }

        const created = await resp.json();
        this.registerOk = created.name + '（ID=' + created.personId + '）';
        this.registerForm.password = '';
        await this.loadUsers();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async deleteUser(user) {
      if (!ensureAuthed()) return;
      if (!confirm(`确认删除用户 ${user.name}（ID=${user.personId}）吗？此操作不可恢复。`)) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteUser(user.personId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadUsers();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
