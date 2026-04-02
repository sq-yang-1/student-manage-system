import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    createInternshipLog,
    deleteInternshipLog,
    fetchInternshipLogs,
    fetchMyDeliveries,
    fetchMyInternshipLogs,
    updateInternshipLog
} from '../students/api.js';

const { createApp } = window.Vue;

function createEmptyForm() {
  return {
    unitId: '',
    logDate: '',
    title: '',
    content: '',
    workHours: 8
  };
}

createApp({
  data() {
    return {
      loading: false,
      error: '',
      currentUser: {
        username: '',
        style: ''
      },
      form: createEmptyForm(),
      editLogId: null,
      logOk: '',
      unitHints: [],
      myLogs: [],
      logs: [],
      selectedLog: null,
      myFilters: {
        unitId: '',
        page: 1,
        size: 10
      },
      filters: {
        studentId: '',
        unitId: '',
        dateFrom: '',
        dateTo: '',
        page: 1,
        size: 10
      },
      hasNext: false
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.username = localStorage.getItem('username') || localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    this.form.logDate = new Date().toISOString().slice(0, 10);
    this.loadPage();
  },
  methods: {
    roleName(style) {
      const value = Number(style);
      if (value === 2) return '管理员';
      if (value === 3) return '企业用户';
      if (value === 4) return '教师用户';
      return '学生用户';
    },
    go(path) {
      window.location.href = path;
    },
    logout() {
      clearAuth();
      redirectToLogin();
    },
    isStudentView() {
      return Number(this.currentUser.style) === 1;
    },
    canDeleteLog(log) {
      return Boolean(log && log.canDelete);
    },
    canEditLog(log) {
      return Boolean(log && log.canEdit);
    },
    resetForm() {
      this.editLogId = null;
      this.form = createEmptyForm();
      this.form.logDate = new Date().toISOString().slice(0, 10);
      this.logOk = '';
    },
    syncSelectedLog(sourceList) {
      if (!this.selectedLog) return;
      const found = (sourceList || []).find((item) => item.logId === this.selectedLog.logId);
      this.selectedLog = found || null;
    },
    async loadPage() {
      if (this.isStudentView()) {
        await this.loadUnitHints();
        await this.loadMyLogs();
        return;
      }
      await this.loadLogs();
    },
    async loadUnitHints() {
      if (!ensureAuthed() || !this.isStudentView()) return;
      try {
        const resp = await fetchMyDeliveries(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) return;
        const deliveries = await resp.json();
        const seen = new Set();
        this.unitHints = deliveries
          .filter((item) => {
            const unitId = Number(item.unitId || 0);
            if (!unitId || seen.has(unitId)) return false;
            seen.add(unitId);
            return true;
          })
          .map((item) => ({ unitId: item.unitId }));
        if (!this.form.unitId && this.unitHints.length === 1) {
          this.form.unitId = String(this.unitHints[0].unitId);
        }
      } catch (e) {
        this.unitHints = [];
      }
    },
    async loadMyLogs() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchMyInternshipLogs({
          unitId: this.myFilters.unitId || null,
          page: this.myFilters.page,
          size: this.myFilters.size
        }, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载我的日志失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.myLogs = await resp.json();
        this.hasNext = String(resp.headers.get('X-Has-Next') || 'false') === 'true';
        if (!this.selectedLog && this.myLogs.length) {
          this.selectedLog = this.myLogs[0];
        } else {
          this.syncSelectedLog(this.myLogs);
        }
      } catch (e) {
        this.error = e.message || '未知错误';
        this.myLogs = [];
        this.hasNext = false;
      } finally {
        this.loading = false;
      }
    },
    async loadLogs() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchInternshipLogs({
          studentId: this.filters.studentId || null,
          unitId: this.filters.unitId || null,
          dateFrom: this.filters.dateFrom || null,
          dateTo: this.filters.dateTo || null,
          page: this.filters.page,
          size: this.filters.size
        }, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载日志失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.logs = await resp.json();
        this.hasNext = String(resp.headers.get('X-Has-Next') || 'false') === 'true';
        if (!this.selectedLog && this.logs.length) {
          this.selectedLog = this.logs[0];
        } else {
          this.syncSelectedLog(this.logs);
        }
      } catch (e) {
        this.error = e.message || '未知错误';
        this.logs = [];
        this.hasNext = false;
      } finally {
        this.loading = false;
      }
    },
    async applyFilters() {
      if (this.isStudentView()) {
        this.myFilters.page = 1;
        await this.loadMyLogs();
        return;
      }
      this.filters.page = 1;
      await this.loadLogs();
    },
    async prevPage() {
      if (this.isStudentView()) {
        if (this.myFilters.page <= 1) return;
        this.myFilters.page -= 1;
        await this.loadMyLogs();
        return;
      }
      if (this.filters.page <= 1) return;
      this.filters.page -= 1;
      await this.loadLogs();
    },
    async nextPage() {
      if (!this.hasNext) return;
      if (this.isStudentView()) {
        this.myFilters.page += 1;
        await this.loadMyLogs();
        return;
      }
      this.filters.page += 1;
      await this.loadLogs();
    },
    selectLog(log) {
      this.selectedLog = log;
    },
    startEdit(log) {
      this.editLogId = log.logId;
      this.form.unitId = String(log.unitId || '');
      this.form.logDate = log.logDate || '';
      this.form.title = log.title || '';
      this.form.content = log.content || '';
      this.form.workHours = log.workHours == null ? 8 : Number(log.workHours);
      this.logOk = '';
    },
    async submitLog() {
      if (!ensureAuthed() || !this.isStudentView()) return;
      this.loading = true;
      this.error = '';
      this.logOk = '';
      try {
        const payload = {
          unitId: Number(this.form.unitId),
          logDate: this.form.logDate,
          title: this.form.title,
          content: this.form.content,
          workHours: this.form.workHours === '' || this.form.workHours == null ? null : Number(this.form.workHours)
        };
        const resp = this.editLogId
          ? await updateInternshipLog(this.editLogId, payload, getAuthHeader())
          : await createInternshipLog(payload, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error((this.editLogId ? '更新' : '新增') + '日志失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const successMessage = this.editLogId ? '实习日志已更新' : '实习日志已新增';
        this.resetForm();
        this.logOk = successMessage;
        await this.loadMyLogs();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async removeLog(log) {
      if (!ensureAuthed()) return;
      if (!confirm('确认删除这条实习日志吗？')) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await deleteInternshipLog(log.logId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除日志失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        if (this.selectedLog && this.selectedLog.logId === log.logId) {
          this.selectedLog = null;
        }
        if (this.isStudentView()) {
          await this.loadMyLogs();
        } else {
          await this.loadLogs();
        }
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
