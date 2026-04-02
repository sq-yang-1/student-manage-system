import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    createJob as apiCreateJob,
    deleteJob as apiDeleteJob,
    fetchJobRecommendations,
    fetchJobs,
    fetchMyJobPreference,
    fetchMyJobs,
    fetchRecommendationReport,
    rebuildJobRecommendations,
    trackJobBehavior,
    trackRecommendationExposures,
    updateMyJobPreference
} from '../students/api.js';

const { createApp } = window.Vue;

function currentLocalDateTimeInput() {
  const now = new Date();
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 16);
}

function createEmptyJobForm() {
  return {
    unitId: null,
    title: '',
    jobType: '',
    city: '',
    education: '',
    salaryMin: null,
    salaryMax: null,
    description: '',
    status: 1,
    validFrom: currentLocalDateTimeInput(),
    validUntil: ''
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
      prefForm: {
        type: '',
        workPosition: '',
        workCity: '',
        wage: '',
        education: '',
        strong: '',
        introduction: '',
        other: ''
      },
      prefOk: '',
      recommendations: [],
      recommendationReport: null,
      jobs: [],
      jobPage: 1,
      jobSize: 20,
      jobTotal: 0,
      jobHasNext: false,
      jobForm: createEmptyJobForm(),
      jobOk: ''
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
    salaryText(min, max) {
      if (min == null && max == null) return '-';
      if (min != null && max != null) return `${min}-${max}`;
      return min != null ? `>=${min}` : `<=${max}`;
    },
    formatDateTimeText(value) {
      if (!value) return '-';
      const date = new Date(value);
      if (Number.isNaN(date.getTime())) {
        return String(value).replace('T', ' ');
      }
      const pad = (num) => String(num).padStart(2, '0');
      return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
    },
    validRangeText(job) {
      const fromText = this.formatDateTimeText(job?.validFrom);
      const untilText = this.formatDateTimeText(job?.validUntil);
      if (!job?.validFrom && !job?.validUntil) return '长期有效';
      if (!job?.validFrom) return `截至 ${untilText}`;
      if (!job?.validUntil) return `${fromText} 起`;
      return `${fromText} - ${untilText}`;
    },
    normalizeDateTimeInput(value) {
      if (!value) return null;
      return String(value).length === 16 ? `${value}:00` : String(value);
    },
    validateJobForm() {
      const now = new Date();
      const validFrom = this.jobForm.validFrom ? new Date(this.normalizeDateTimeInput(this.jobForm.validFrom)) : new Date();
      const validUntil = this.jobForm.validUntil ? new Date(this.normalizeDateTimeInput(this.jobForm.validUntil)) : null;
      if (Number.isNaN(validFrom.getTime())) {
        return '岗位生效时间格式不正确';
      }
      if (validUntil && Number.isNaN(validUntil.getTime())) {
        return '岗位结束时间格式不正确';
      }
      if (validUntil && validUntil <= validFrom) {
        return '岗位有效期结束时间必须晚于开始时间';
      }
      if (Number(this.jobForm.status) === 1 && validUntil && validUntil <= now) {
        return '招聘中岗位的有效期结束时间必须晚于当前时间';
      }
      return '';
    },
    async loadPage() {
      const style = Number(this.currentUser.style);
      if (style === 1) {
        await this.loadPreference();
        await this.loadRecommendations();
        await this.loadRecommendationReport();
        return;
      }
      if (style === 2 || style === 3) {
        await this.loadMyJobs();
        return;
      }
      this.recommendations = [];
      this.jobs = [];
    },
    async loadPreference() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      this.prefOk = '';
      try {
        const resp = await fetchMyJobPreference(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载偏好失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const data = await resp.json();
        this.prefForm.type = data.type || '';
        this.prefForm.workPosition = data.workPosition || '';
        this.prefForm.workCity = data.workCity || '';
        this.prefForm.wage = data.wage || '';
        this.prefForm.education = data.education || '';
        this.prefForm.strong = data.strong || '';
        this.prefForm.introduction = data.introduction || '';
        this.prefForm.other = data.other || '';
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async savePreference() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      this.prefOk = '';
      try {
        const resp = await updateMyJobPreference({
          type: this.prefForm.type,
          workPosition: this.prefForm.workPosition,
          workCity: this.prefForm.workCity,
          wage: this.prefForm.wage,
          education: this.prefForm.education,
          strong: this.prefForm.strong,
          introduction: this.prefForm.introduction,
          other: this.prefForm.other
        }, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('保存失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.prefOk = '偏好已保存';
        await this.loadRecommendations();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async loadRecommendations() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchJobRecommendations(20, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载推荐失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.recommendations = await resp.json();
        await this.trackExposures();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.recommendations = [];
      } finally {
        this.loading = false;
      }
    },
    async rebuildRecommendations() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const rebuildResp = await rebuildJobRecommendations(getAuthHeader());
        if (handleUnauthorized(rebuildResp)) return;
        if (!rebuildResp.ok) {
          const text = await readErrorText(rebuildResp);
          throw new Error('重算推荐失败（HTTP ' + rebuildResp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadRecommendations();
        await this.loadRecommendationReport();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async trackExposures() {
      if (!ensureAuthed()) return;
      if (!this.recommendations || !this.recommendations.length) return;
      const jobIds = this.recommendations.map(item => item.job && item.job.jobId).filter(Boolean);
      if (!jobIds.length) return;
      try {
        await trackRecommendationExposures(jobIds, getAuthHeader());
      } catch (e) {
      }
    },
    async loadRecommendationReport() {
      if (!ensureAuthed()) return;
      try {
        const resp = await fetchRecommendationReport(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) return;
        this.recommendationReport = await resp.json();
      } catch (e) {
        this.recommendationReport = null;
      }
    },
    async goDeliverFromRecommendation(item, index) {
      if (!ensureAuthed()) return;
      try {
        await trackJobBehavior(item.job.jobId, 'CLICK', 'RECOMMEND', index + 1, getAuthHeader());
      } catch (e) {
      }
      const unitId = item.job && item.job.unitId;
      const jobId = item.job && item.job.jobId;
      if (!unitId || !jobId) return;
      window.location.href = '/students.html?unitId=' + encodeURIComponent(unitId) + '&jobId=' + encodeURIComponent(jobId);
    },
    async loadMyJobs() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const style = Number(this.currentUser.style);
        const resp = style === 2
          ? await fetchJobs(true, getAuthHeader(), this.jobPage, this.jobSize)
          : await fetchMyJobs(getAuthHeader(), this.jobPage, this.jobSize);
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载岗位失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.jobs = await resp.json();
        this.jobTotal = Number(resp.headers.get('X-Total-Count') || this.jobs.length || 0);
        this.jobHasNext = String(resp.headers.get('X-Has-Next') || 'false') === 'true';
      } catch (e) {
        this.error = e.message || '未知错误';
        this.jobs = [];
        this.jobTotal = 0;
        this.jobHasNext = false;
      } finally {
        this.loading = false;
      }
    },
    async prevJobPage() {
      if (this.jobPage <= 1) return;
      this.jobPage -= 1;
      await this.loadMyJobs();
    },
    async nextJobPage() {
      if (!this.jobHasNext) return;
      this.jobPage += 1;
      await this.loadMyJobs();
    },
    async createJob() {
      if (!ensureAuthed()) return;
      const validationMessage = this.validateJobForm();
      if (validationMessage) {
        this.error = validationMessage;
        this.jobOk = '';
        return;
      }
      this.loading = true;
      this.error = '';
      this.jobOk = '';
      try {
        const payload = {
          unitId: Number(this.currentUser.style) === 2 ? this.jobForm.unitId : null,
          title: this.jobForm.title,
          jobType: this.jobForm.jobType,
          city: this.jobForm.city,
          education: this.jobForm.education,
          salaryMin: this.jobForm.salaryMin,
          salaryMax: this.jobForm.salaryMax,
          description: this.jobForm.description,
          status: this.jobForm.status,
          validFrom: this.normalizeDateTimeInput(this.jobForm.validFrom),
          validUntil: this.normalizeDateTimeInput(this.jobForm.validUntil)
        };

        const resp = await apiCreateJob(payload, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('发布失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const data = await resp.json();
        this.jobOk = '发布成功：' + data.title + '（ID=' + data.jobId + '）';
        this.jobForm = createEmptyJobForm();
        await this.loadMyJobs();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async deleteJob(job) {
      if (!ensureAuthed()) return;
      if (!confirm(`确认删除岗位 ${job.title}（ID=${job.jobId}）吗？`)) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteJob(job.jobId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadMyJobs();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
