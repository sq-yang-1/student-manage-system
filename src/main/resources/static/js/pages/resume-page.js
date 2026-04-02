import {buildAuthedUrl, clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    ackInterview,
    createInterview as apiCreateInterview,
    deleteDelivery as apiDeleteDelivery,
    downloadDeliveredResume as apiDownloadDeliveredResume,
    downloadResume as apiDownloadResume,
    exportResumeWorkbook as apiExportResumeWorkbook,
    fetchDeliveryInterviews,
    fetchDeliveryStatusHistory,
    fetchMyDeliveries,
    fetchMyInterviews,
    fetchNotifications,
    fetchNotificationUnreadCount,
    fetchProfile,
    fetchResumes,
    fetchStuInfo,
    fetchUnitDeliveries,
    previewDeliveredResume as apiPreviewDeliveredResume,
    previewResume as apiPreviewResume,
    readAllNotifications,
    readNotification,
    updateDeliveryStatus as apiUpdateDeliveryStatus,
    uploadResume as apiUploadResume,
    withdrawDelivery as apiWithdrawDelivery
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
      stuInfo: null,
      resumes: [],
      myDeliveries: [],
      myInterviews: [],
      resumeFile: null,
      resumeOk: '',
      companyUnitId: null,
      companyDeliveries: [],
      companyDeliveryStatusFilter: '',
      companyDeliveryPage: 1,
      companyDeliverySize: 20,
      companyDeliveryTotal: 0,
      companyDeliveryHasNext: false,
      statusHistoryByDelivery: {},
      interviewsByDelivery: {},
      companyStatusDrafts: {},
      notifications: [],
      unreadNotificationCount: 0,
      liveNotificationState: '',
      notificationStream: null,
      statusOptions: [
        { value: 0, label: '投递中' },
        { value: 1, label: '已查看' },
        { value: 2, label: '面试中' },
        { value: 3, label: '已录用' },
        { value: 4, label: '已淘汰' }
      ],
      deliveryFilterOptions: [
        { value: '', label: '全部状态' },
        { value: '0', label: '投递中' },
        { value: '1', label: '已查看' },
        { value: '2', label: '面试中' },
        { value: '3', label: '已录用' },
        { value: '4', label: '已淘汰' },
        { value: '5', label: '已撤回' }
      ]
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.username = localStorage.getItem('username') || localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    this.startNotificationStream();
    this.loadResumePage();
  },
  beforeUnmount() {
    this.closeNotificationStream();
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
      this.closeNotificationStream();
      clearAuth();
      redirectToLogin();
    },
    startNotificationStream() {
      if (!window.EventSource || !ensureAuthed()) return;
      this.closeNotificationStream();
      try {
        const stream = new window.EventSource(buildAuthedUrl('/api/v1/notifications/stream'));
        stream.addEventListener('connected', () => {
          this.liveNotificationState = '实时通知已连接';
        });
        stream.addEventListener('notification', async () => {
          this.liveNotificationState = '收到新通知，已自动刷新';
          await this.loadNotifications();
          if (Number(this.currentUser.style) === 1) {
            await this.loadMyDeliveries();
            await this.loadMyInterviews();
            return;
          }
          if (Number(this.currentUser.style) === 3) {
            await this.loadCompanyDeliveries();
          }
        });
        stream.onerror = () => {
          this.liveNotificationState = '实时通知连接中断，浏览器会自动重连';
        };
        this.notificationStream = stream;
      } catch (e) {
        this.liveNotificationState = '当前浏览器不支持实时通知';
      }
    },
    closeNotificationStream() {
      if (this.notificationStream) {
        this.notificationStream.close();
        this.notificationStream = null;
      }
    },
    canWithdrawDelivery(delivery) {
      const status = Number(delivery?.status);
      return status !== 2 && status !== 3 && status !== 5;
    },
    canDeleteDelivery(delivery) {
      const status = Number(delivery?.status);
      return status === 0 || status === 4 || status === 5;
    },
    async loadResumePage() {
      const style = Number(this.currentUser.style);
      if (style === 1) {
        await this.loadStuInfoMe();
        await this.loadResumes();
        await this.loadMyDeliveries();
        await this.loadMyInterviews();
        await this.loadNotifications();
        return;
      }
      if (style === 3) {
        await this.loadCompanyDeliveries();
        await this.loadNotifications();
        return;
      }
      await this.loadNotifications();
      this.stuInfo = null;
      this.resumes = [];
      this.myDeliveries = [];
      this.myInterviews = [];
      this.companyDeliveries = [];
    },
    async loadMyInterviews() {
      if (!ensureAuthed()) return;
      if (Number(this.currentUser.style) !== 1) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchMyInterviews(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.myInterviews = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.myInterviews = [];
      } finally {
        this.loading = false;
      }
    },
    async loadNotifications() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const countResp = await fetchNotificationUnreadCount(getAuthHeader());
        if (handleUnauthorized(countResp)) return;
        if (countResp.ok) {
          const countData = await countResp.json();
          this.unreadNotificationCount = Number(countData.unreadCount || 0);
        }

        const resp = await fetchNotifications(false, 10, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.notifications = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.notifications = [];
      } finally {
        this.loading = false;
      }
    },
    async readOneNotification(n) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await readNotification(n.notificationId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) throw new Error('HTTP ' + resp.status);
        await this.loadNotifications();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async readAllMyNotifications() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await readAllNotifications(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) throw new Error('HTTP ' + resp.status);
        await this.loadNotifications();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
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
    async loadMyDeliveries() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchMyDeliveries(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.myDeliveries = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.myDeliveries = [];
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
    async previewResume(file) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiPreviewResume(file.fileId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('预览失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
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
    async exportResumeWorkbook() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiExportResumeWorkbook(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('导出失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }

        const blob = await resp.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = '个人履历.xlsx';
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
        const status = this.companyDeliveryStatusFilter === '' ? null : Number(this.companyDeliveryStatusFilter);
        const resp = await fetchUnitDeliveries(
            unitId,
            getAuthHeader(),
            status,
            this.companyDeliveryPage,
            this.companyDeliverySize
        );
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载投递记录失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }

        this.companyDeliveries = await resp.json();
        this.companyDeliveryTotal = Number(resp.headers.get('X-Total-Count') || this.companyDeliveries.length || 0);
        this.companyDeliveryHasNext = String(resp.headers.get('X-Has-Next') || 'false') === 'true';
        this.companyStatusDrafts = {};
        this.companyDeliveries.forEach((d) => {
          this.companyStatusDrafts[d.deliveryId] = Number(d.status);
        });
      } catch (e) {
        this.error = e.message || '未知错误';
        this.companyDeliveries = [];
        this.companyDeliveryTotal = 0;
        this.companyDeliveryHasNext = false;
      } finally {
        this.loading = false;
      }
    },
    async applyCompanyDeliveryFilter() {
      this.companyDeliveryPage = 1;
      await this.loadCompanyDeliveries();
    },
    async prevCompanyDeliveryPage() {
      if (this.companyDeliveryPage <= 1) return;
      this.companyDeliveryPage -= 1;
      await this.loadCompanyDeliveries();
    },
    async nextCompanyDeliveryPage() {
      if (!this.companyDeliveryHasNext) return;
      this.companyDeliveryPage += 1;
      await this.loadCompanyDeliveries();
    },
    async updateDeliveryStatus(delivery) {
      if (!ensureAuthed()) return;
      const nextStatus = Number(this.companyStatusDrafts[delivery.deliveryId]);
      if (!Number.isInteger(nextStatus)) {
        this.error = '请选择有效状态';
        return;
      }
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiUpdateDeliveryStatus(
            delivery.deliveryId,
            { status: nextStatus, remark: '企业更新投递进度' },
            getAuthHeader()
        );
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('更新状态失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const updated = await resp.json();
        const index = this.companyDeliveries.findIndex((d) => d.deliveryId === delivery.deliveryId);
        if (index >= 0) {
          this.companyDeliveries[index] = updated;
        }
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async loadInterviewsByDelivery(delivery) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchDeliveryInterviews(delivery.deliveryId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载面试安排失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.interviewsByDelivery[delivery.deliveryId] = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async createInterview(delivery) {
      if (!ensureAuthed()) return;
      const interviewTime = window.prompt('请输入面试时间（示例：2026-03-20T14:30:00）');
      if (!interviewTime) return;
      const location = window.prompt('请输入面试地点');
      if (!location) return;
      const note = window.prompt('请输入面试备注（可选）') || '';
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiCreateInterview(
            delivery.deliveryId,
            { interviewTime, location, note },
            getAuthHeader()
        );
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('安排面试失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadInterviewsByDelivery(delivery);
        await this.loadNotifications();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async ackOneInterview(interview) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await ackInterview(interview.interviewId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('确认面试失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadMyInterviews();
        await this.loadNotifications();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async loadStatusHistory(delivery) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchDeliveryStatusHistory(delivery.deliveryId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载状态历史失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.statusHistoryByDelivery[delivery.deliveryId] = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async withdrawMyDelivery(delivery) {
      if (!ensureAuthed()) return;
      if (!confirm('确认撤回这条投递记录吗？')) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiWithdrawDelivery(delivery.deliveryId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('撤回失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadMyDeliveries();
        await this.loadNotifications();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async deleteMyDelivery(delivery) {
      if (!ensureAuthed()) return;
      if (!confirm('确认删除这条投递记录吗？删除后不可恢复。')) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteDelivery(delivery.deliveryId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        delete this.statusHistoryByDelivery[delivery.deliveryId];
        await this.loadMyDeliveries();
      } catch (e) {
        this.error = e.message || '未知错误';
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
