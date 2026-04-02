import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {createStudentsState} from './state.js';
import {getPageNumbers} from './pagination.js';
import {
    createUser as apiCreateUser,
    deleteMyAccount as apiDeleteMyAccount,
    deleteUnit as apiDeleteUnit,
    deleteUser as apiDeleteUser,
    downloadResume as apiDownloadResume,
    fetchMessages,
    fetchProfile,
    fetchResumes,
    fetchStudents,
    fetchStuInfo,
    fetchUnitDetail,
    fetchUnits,
    fetchUsers,
    sendMessage as apiSendMessage,
    uploadResume as apiUploadResume
} from './api.js';

const { createApp } = window.Vue;

createApp({
  data() {
    return createStudentsState();
  },
  mounted() {
    this.currentUser.username = localStorage.getItem('username') || localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    this.loadStudents();
  },
  methods: {
    roleName(style) {
      const value = Number(style);
      if (value === 2) return '管理员';
      if (value === 3) return '企业用户';
      return '学生用户';
    },
    messageSenderLabel(message) {
      const currentStyle = Number(this.currentUser.style);
      if (currentStyle === 3) {
        return message.fromRole === 2 ? '我' : '学生';
      }
      return message.fromRole === 1 ? '我' : '企业';
    },
    authHeader() {
      return getAuthHeader();
    },
    ensureAuthed() {
      return ensureAuthed();
    },
    async loadResumePage() {
      await this.loadStuInfoMe();
      await this.loadResumes();
    },
    async loadProfile() {
      if (!this.ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchProfile(this.authHeader());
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
    async loadStuInfoMe() {
      if (!this.ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchStuInfo(this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (resp.status === 404) {
          this.stuInfo = null;
          return;
        }
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.stuInfo = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.stuInfo = null;
      } finally {
        this.loading = false;
      }
    },
    async loadResumes() {
      if (!this.ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchResumes(this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.resumes = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.resumes = [];
      } finally {
        this.loading = false;
      }
    },
    onResumeFileChange(e) {
      const file = e?.target?.files?.[0] || null;
      this.resumeFile = file;
    },
    async uploadResume() {
      if (!this.ensureAuthed()) return;
      if (!this.resumeFile) return;
      this.loading = true;
      this.error = '';
      this.resumeOk = '';
      try {
        const resp = await apiUploadResume(this.resumeFile, this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('上传失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const data = await resp.json();
        this.resumeOk = '上传成功：' + data.fileName + '（ID=' + data.fileId + '）';
        this.resumeFile = null;
        await this.loadResumes();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async downloadResume(f) {
      if (!this.ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDownloadResume(f.fileId, this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        const blob = await resp.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = f.fileName || ('resume_' + f.fileId);
        document.body.appendChild(a);
        a.click();
        a.remove();
        window.URL.revokeObjectURL(url);
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async loadStudents() {
      if (!this.ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const currentStyle = Number(this.currentUser.style);
        const shouldLoadUnits = currentStyle === 1; // 学生看企业列表
        const resp = shouldLoadUnits
          ? await fetchUnits(this.authHeader())
          : await fetchStudents(this.authHeader()); // 企业/管理员看学生列表

        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);

        const data = await resp.json();
        if (shouldLoadUnits) {
          this.units = data;
          this.students = [];
          this.selectedUnit = null;
        } else {
          this.students = data;
          this.units = [];
        }
      } catch (e) {
        this.error = e.message || '未知错误';
        this.students = [];
        this.units = [];
      } finally {
        this.loading = false;
      }
    },
    async loadUnitDetail(u) {
      if (!this.ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchUnitDetail(u.unitId, this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.selectedUnit = await resp.json();
        await this.loadMessages();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async loadMessages() {
      if (!this.ensureAuthed() || !this.selectedUnit) return;
      try {
        const resp = await fetchMessages(this.selectedUnit.unitId, this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.messages = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.messages = [];
      }
    },
    async sendMessage() {
      if (!this.ensureAuthed() || !this.selectedUnit || !this.newMessage.trim()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiSendMessage(this.selectedUnit.unitId, this.newMessage.trim(), this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('发送失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.newMessage = '';
        await this.loadMessages();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async loadUsers() {
      if (!this.ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchUsers(this.pagination.currentPage, this.pagination.pageSize, this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (resp.status === 403) throw new Error('无权限（仅管理员可用）');
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        const data = await resp.json();
        this.users = data.users;
        this.pagination.total = data.total;
        this.pagination.totalPages = data.totalPages;
        this.pagination.currentPage = data.currentPage;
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
      if (!this.ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      this.registerOk = '';
      try {
        const resp = await apiCreateUser({
          username: this.registerForm.username,
          password: this.registerForm.password,
          mail: this.registerForm.mail || null,
          style: this.registerForm.style
        }, this.authHeader());

        if (handleUnauthorized(resp)) return;
        if (resp.status === 403) throw new Error('无权限（仅管理员可用）');
        if (resp.status === 409) throw new Error('用户名已存在');
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('创建失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }

        const created = await resp.json();
        this.registerOk = created.username + '（ID=' + created.personId + '）';
        this.registerForm.password = '';
        await this.loadUsers();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async deleteUser(u) {
      if (!this.ensureAuthed()) return;
      if (!confirm(`确认删除用户 ${u.username}（ID=${u.personId}）吗？此操作不可恢复。`)) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteUser(u.personId, this.authHeader());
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
    },
    async deleteMyAccount() {
      if (!this.ensureAuthed()) return;
      if (!confirm('确认注销当前账号吗？此操作会删除你的所有个人信息、简历与留言，且不可恢复。')) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteMyAccount(this.authHeader());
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
    },
    async loadUnits() {
      if (!this.ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchUnits(this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.units = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.units = [];
      } finally {
        this.loading = false;
      }
    },
    showUnitDetailModal(u) {
      this.selectedUnit = u;
      this.showUnitModal = true;
    },
    closeUnitModal() {
      this.showUnitModal = false;
      this.selectedUnit = null;
    },
    async deleteUnit(u) {
      if (!this.ensureAuthed()) return;
      if (!confirm(`确认删除企业 ${u.unitName}（ID=${u.unitId}）吗？此操作不可恢复。`)) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteUnit(u.unitId, this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadUnits();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async deleteStudent(s) {
      if (!this.ensureAuthed()) return;
      if (!confirm(`确认删除学生 ${s.name || s.username}（ID=${s.personId}）吗？此操作会删除该用户的所有相关信息。`)) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteUser(s.personId, this.authHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadStudents();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    logout() {
      clearAuth();
      redirectToLogin();
    },
    switchToRegister() {
      this.activeMenu = 'register';
      this.pagination.currentPage = 1;
      this.pagination.pageSize = 10;
      this.loadUsers();
    }
  },
  computed: {
    startItem() {
      return (this.pagination.currentPage - 1) * this.pagination.pageSize + 1;
    },
    endItem() {
      return Math.min(this.pagination.currentPage * this.pagination.pageSize, this.pagination.total);
    }
  }
}).mount('#app');
