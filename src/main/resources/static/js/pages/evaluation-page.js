import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    deleteInternshipScore,
    fetchInternshipScores,
    fetchMyInternshipScores,
    saveInternshipScore
} from '../students/api.js';

const { createApp } = window.Vue;

createApp({
  data() {
    return {
      loading: false,
      error: '',
      currentUser: {
        username: '',
        style: ''
      },
      scores: [],
      hasNext: false,
      scoreForm: {
        studentId: null,
        unitId: null,
        attendanceScore: 90,
        skillScore: 90,
        attitudeScore: 90,
        reportScore: 90,
        comment: ''
      },
      filters: {
        studentId: null,
        unitId: null,
        page: 1,
        size: 10
      },
      scoreOk: ''
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.username = localStorage.getItem('username') || localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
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
    async loadPage() {
      if (!ensureAuthed()) return;
      if (Number(this.currentUser.style) === 1) {
        await this.loadMyScores();
        return;
      }
      await this.loadScores();
    },
    async loadMyScores() {
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchMyInternshipScores(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载评分失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.scores = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.scores = [];
      } finally {
        this.loading = false;
      }
    },
    async loadScores() {
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchInternshipScores(this.filters, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载评分列表失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.scores = await resp.json();
        this.hasNext = String(resp.headers.get('X-Has-Next') || 'false') === 'true';
      } catch (e) {
        this.error = e.message || '未知错误';
        this.scores = [];
        this.hasNext = false;
      } finally {
        this.loading = false;
      }
    },
    async applyFilters() {
      this.filters.page = 1;
      await this.loadScores();
    },
    async prevPage() {
      if (this.filters.page <= 1) return;
      this.filters.page -= 1;
      await this.loadScores();
    },
    async nextPage() {
      if (!this.hasNext) return;
      this.filters.page += 1;
      await this.loadScores();
    },
    async saveScore() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      this.scoreOk = '';
      try {
        const payload = {
          studentId: Number(this.scoreForm.studentId),
          unitId: (Number(this.currentUser.style) === 2 || Number(this.currentUser.style) === 4) && this.scoreForm.unitId
            ? Number(this.scoreForm.unitId)
            : null,
          attendanceScore: Number(this.scoreForm.attendanceScore),
          skillScore: Number(this.scoreForm.skillScore),
          attitudeScore: Number(this.scoreForm.attitudeScore),
          reportScore: Number(this.scoreForm.reportScore),
          comment: this.scoreForm.comment
        };
        const resp = await saveInternshipScore(payload, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('保存评分失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.scoreOk = '评分已保存';
        await this.loadScores();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    fillFromScore(item) {
      this.scoreForm.studentId = item.studentId;
      this.scoreForm.unitId = item.unitId;
      this.scoreForm.attendanceScore = item.attendanceScore;
      this.scoreForm.skillScore = item.skillScore;
      this.scoreForm.attitudeScore = item.attitudeScore;
      this.scoreForm.reportScore = item.reportScore;
      this.scoreForm.comment = item.comment || '';
    },
    async deleteScore(item) {
      if (!confirm('确认删除这条评分记录吗？')) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await deleteInternshipScore(item.scoreId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除评分失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadScores();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
