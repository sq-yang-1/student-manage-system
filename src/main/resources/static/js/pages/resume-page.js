import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    downloadDeliveredResume as apiDownloadDeliveredResume,
    downloadResume as apiDownloadResume,
    fetchProfile,
    fetchResumes,
    fetchStuInfo,
    fetchUnitDeliveries,
    previewDeliveredResume as apiPreviewDeliveredResume,
    uploadResume as apiUploadResume
} from '../students/api.js';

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
      stuInfo: null,
      resumes: [],
      resumeFile: null,
      resumeOk: '',
      companyUnitId: null,
      companyDeliveries: []
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.name = localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    this.loadResumePage();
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
    async loadResumePage() {
      const style = Number(this.currentUser.style);
      if (style === 1) {
        await this.loadStuInfoMe();
        await this.loadResumes();
        return;
      }
      if (style === 3) {
        await this.loadCompanyDeliveries();
        return;
      }
      this.stuInfo = null;
      this.resumes = [];
      this.companyDeliveries = [];
    },
    async loadStuInfoMe() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchStuInfo(getAuthHeader());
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
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchResumes(getAuthHeader());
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
      this.resumeFile = e?.target?.files?.[0] || null;
      this.resumeOk = '';
    },
    async uploadResume() {
      if (!ensureAuthed() || !this.resumeFile) return;
      this.loading = true;
      this.error = '';
      this.resumeOk = '';
      try {
        const resp = await apiUploadResume(this.resumeFile, getAuthHeader());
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
    async downloadResume(file) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDownloadResume(file.fileId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);

        const blob = await resp.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = file.fileName || ('resume_' + file.fileId);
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
    async loadCompanyDeliveries() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const profileResp = await fetchProfile(getAuthHeader());
        if (handleUnauthorized(profileResp)) return;
        if (!profileResp.ok) throw new Error('加载企业信息失败（HTTP ' + profileResp.status + '）');
        const profile = await profileResp.json();
        const unitId = profile?.unit?.unitId;
        if (!unitId) {
          this.companyUnitId = null;
          this.companyDeliveries = [];
          return;
        }

        this.companyUnitId = unitId;
        const resp = await fetchUnitDeliveries(unitId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载投递记录失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }

        this.companyDeliveries = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.companyDeliveries = [];
      } finally {
        this.loading = false;
      }
    },
    async previewDeliveredResume(delivery) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiPreviewDeliveredResume(delivery.deliveryId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('在线查看失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }

        const blob = await resp.blob();
        const url = window.URL.createObjectURL(blob);
        window.open(url, '_blank');
        setTimeout(() => window.URL.revokeObjectURL(url), 60000);
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async downloadDeliveredResume(delivery) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDownloadDeliveredResume(delivery.deliveryId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('下载失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }

        const blob = await resp.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        const fallbackName = 'resume_delivery_' + delivery.deliveryId;
        a.download = delivery.fileName || fallbackName;
        document.body.appendChild(a);
        a.click();
        a.remove();
        window.URL.revokeObjectURL(url);
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
