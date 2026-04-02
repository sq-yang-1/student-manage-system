import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    batchReadConversations,
    deleteUser as apiDeleteUser,
    deliverResume as apiDeliverResume,
    fetchConversations,
    fetchMessages,
    fetchProfile,
    fetchResumes,
    fetchStudents,
    fetchUnitDetail,
    fetchUnits,
    sendMessage as apiSendMessage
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
      students: [],
      studentPage: 1,
      studentSize: 20,
      studentTotal: 0,
      studentHasNext: false,
      units: [],
      unitPage: 1,
      unitSize: 20,
      unitTotal: 0,
      unitHasNext: false,
      selectedUnit: null,
      messages: [],
      newMessage: '',
      myResumes: [],
      deliveryForm: {
        fileId: '',
        note: ''
      },
      deliveryOk: '',
      companyUnitId: null,
      selectedStudent: null,
      companyMessages: [],
      companyNewMessage: '',
      companyConversations: [],
      companyConversationKeyword: '',
      companyConversationUnreadOnly: false,
      companyConversationPage: 1,
      companyConversationSize: 20,
      companyConversationTotal: 0,
      companyConversationHasNext: false,
      companyPollTimer: null,
      companyVisibilityHandler: null,
      pendingUnitId: null,
      pendingJobId: null
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.username = localStorage.getItem('username') || localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    const sp = new URLSearchParams(window.location.search || '');
    this.pendingUnitId = Number(sp.get('unitId') || 0) || null;
    this.pendingJobId = Number(sp.get('jobId') || 0) || null;
    if (Number(this.currentUser.style) === 3) {
      this.loadCompanyUnitId();
      this.bindVisibilityPolling();
      this.startCompanyPolling();
    }
    this.loadMain();
  },
  beforeUnmount() {
    this.unbindVisibilityPolling();
    this.stopCompanyPolling();
  },
  computed: {
    sortedCompanyConversations() {
      const list = Array.isArray(this.companyConversations)
        ? [...this.companyConversations]
        : [];
      list.sort((a, b) => {
        const unreadA = Number(a.unreadCount || 0);
        const unreadB = Number(b.unreadCount || 0);
        if (unreadA !== unreadB) return unreadB - unreadA;
        const ta = a.lastCreatedAt ? new Date(a.lastCreatedAt).getTime() : 0;
        const tb = b.lastCreatedAt ? new Date(b.lastCreatedAt).getTime() : 0;
        return tb - ta;
      });
      return list;
    },
    filteredCompanyConversations() {
      return this.sortedCompanyConversations;
    }
  },
  methods: {
    roleName(style) {
      const value = Number(style);
      if (value === 2) return '管理员';
      if (value === 3) return '企业用户';
      if (value === 4) return '教师用户';
      return '学生用户';
    },
    messageSenderLabel(message) {
      const currentStyle = Number(this.currentUser.style);
      if (currentStyle === 3) {
        return message.fromRole === 2 ? '我' : '学生';
      }
      return message.fromRole === 1 ? '我' : '企业';
    },
    go(path) {
      window.location.href = path;
    },
    logout() {
      clearAuth();
      redirectToLogin();
    },
    startCompanyPolling() {
      this.stopCompanyPolling();
      this.companyPollTimer = window.setInterval(async () => {
        if (Number(this.currentUser.style) !== 3) return;
        if (document.visibilityState !== 'visible') return;
        await this.loadCompanyConversations();
        if (this.selectedStudent) {
          await this.loadCompanyMessages();
        }
      }, 10000);
    },
    bindVisibilityPolling() {
      this.unbindVisibilityPolling();
      this.companyVisibilityHandler = () => {
        if (document.visibilityState === 'visible') {
          this.startCompanyPolling();
          this.loadCompanyConversations();
          if (this.selectedStudent) {
            this.loadCompanyMessages();
          }
        } else {
          this.stopCompanyPolling();
        }
      };
      document.addEventListener('visibilitychange', this.companyVisibilityHandler);
    },
    unbindVisibilityPolling() {
      if (this.companyVisibilityHandler) {
        document.removeEventListener('visibilitychange', this.companyVisibilityHandler);
        this.companyVisibilityHandler = null;
      }
    },
    stopCompanyPolling() {
      if (this.companyPollTimer) {
        window.clearInterval(this.companyPollTimer);
        this.companyPollTimer = null;
      }
    },
    async loadMain() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const style = Number(this.currentUser.style);
        const shouldLoadUnits = style === 1;
        const resp = shouldLoadUnits
          ? await fetchUnits(getAuthHeader(), this.unitPage, this.unitSize)
          : await fetchStudents(getAuthHeader(), this.studentPage, this.studentSize);

        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);

        const data = await resp.json();
        if (shouldLoadUnits) {
          this.unitTotal = Number(resp.headers.get('X-Total-Count') || data.length || 0);
          this.unitHasNext = String(resp.headers.get('X-Has-Next') || 'false') === 'true';
          this.units = data;
          this.studentTotal = 0;
          this.studentHasNext = false;
          this.students = [];
          this.selectedUnit = null;
          this.messages = [];
          this.myResumes = [];
          this.deliveryForm.fileId = '';
          this.deliveryForm.note = '';
          this.deliveryOk = '';
          this.selectedStudent = null;
          this.companyMessages = [];
          this.companyNewMessage = '';
          this.companyConversations = [];
          await this.openPendingUnitIfAny();
        } else {
          this.studentTotal = Number(resp.headers.get('X-Total-Count') || data.length || 0);
          this.studentHasNext = String(resp.headers.get('X-Has-Next') || 'false') === 'true';
          this.students = data;
          this.unitTotal = 0;
          this.unitHasNext = false;
          this.units = [];
          this.selectedUnit = null;
          this.messages = [];
          this.myResumes = [];
          this.deliveryForm.fileId = '';
          this.deliveryForm.note = '';
          this.deliveryOk = '';
          this.selectedStudent = null;
          this.companyMessages = [];
          this.companyNewMessage = '';
          this.companyConversations = [];
          if (style === 3) {
            await this.loadCompanyConversations();
          }
        }
      } catch (e) {
        this.error = e.message || '未知错误';
        this.studentTotal = 0;
        this.studentHasNext = false;
        this.unitTotal = 0;
        this.unitHasNext = false;
        this.students = [];
        this.units = [];
        this.selectedUnit = null;
        this.messages = [];
      } finally {
        this.loading = false;
      }
    },
    async openPendingUnitIfAny() {
      if (Number(this.currentUser.style) !== 1) return;
      if (!this.pendingUnitId) return;
      const unit = Array.isArray(this.units)
        ? this.units.find(u => Number(u.unitId) === Number(this.pendingUnitId))
        : null;
      await this.loadUnitDetail(unit || { unitId: this.pendingUnitId });
    },
    async prevUnitPage() {
      if (this.unitPage <= 1) return;
      this.unitPage -= 1;
      await this.loadMain();
    },
    async nextUnitPage() {
      if (!this.unitHasNext) return;
      this.unitPage += 1;
      await this.loadMain();
    },
    async prevStudentPage() {
      if (this.studentPage <= 1) return;
      this.studentPage -= 1;
      await this.loadMain();
    },
    async nextStudentPage() {
      if (!this.studentHasNext) return;
      this.studentPage += 1;
      await this.loadMain();
    },
    async loadUnitDetail(unit) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      this.deliveryOk = '';
      try {
        const resp = await fetchUnitDetail(unit.unitId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.selectedUnit = await resp.json();
        await this.loadMessages();
        if (Number(this.currentUser.style) === 1) {
          await this.loadMyResumes();
        }
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async loadMessages() {
      if (!ensureAuthed() || !this.selectedUnit) return;
      try {
        const resp = await fetchMessages(this.selectedUnit.unitId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.messages = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.messages = [];
      }
    },
    async loadCompanyUnitId() {
      if (!ensureAuthed()) return;
      try {
        const resp = await fetchProfile(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        const profile = await resp.json();
        this.companyUnitId = profile && profile.unit ? profile.unit.unitId : null;
      } catch (e) {
        this.companyUnitId = null;
      }
    },
    async openStudentDiscussion(student) {
      if (!ensureAuthed()) return;
      this.selectedStudent = student;
      this.companyNewMessage = '';
      this.error = '';
      await this.loadCompanyMessages();
      await this.loadCompanyConversations();
    },
    async loadCompanyConversations() {
      if (!ensureAuthed()) return;
      if (!this.companyUnitId) {
        await this.loadCompanyUnitId();
      }
      if (!this.companyUnitId) {
        this.companyConversations = [];
        return;
      }
      try {
        const resp = await fetchConversations(
          this.companyUnitId,
          getAuthHeader(),
          this.companyConversationKeyword,
          this.companyConversationUnreadOnly,
          this.companyConversationPage,
          this.companyConversationSize
        );
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.companyConversations = await resp.json();
        this.companyConversationTotal = Number(resp.headers.get('X-Total-Count') || this.companyConversations.length || 0);
        this.companyConversationHasNext = String(resp.headers.get('X-Has-Next') || 'false') === 'true';
      } catch (e) {
        this.companyConversations = [];
        this.companyConversationTotal = 0;
        this.companyConversationHasNext = false;
      }
    },
    async prevConversationPage() {
      if (this.companyConversationPage <= 1) return;
      this.companyConversationPage -= 1;
      await this.loadCompanyConversations();
    },
    async nextConversationPage() {
      if (!this.companyConversationHasNext) return;
      this.companyConversationPage += 1;
      await this.loadCompanyConversations();
    },
    async applyConversationFilters() {
      this.companyConversationPage = 1;
      await this.loadCompanyConversations();
    },
    async markAllCompanyConversationsRead() {
      if (!ensureAuthed()) return;
      if (!this.companyUnitId) {
        await this.loadCompanyUnitId();
      }
      if (!this.companyUnitId) {
        this.error = '当前企业账号未绑定单位，无法批量已读';
        return;
      }
      this.loading = true;
      this.error = '';
      try {
        const resp = await batchReadConversations(this.companyUnitId, [], getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('批量已读失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadCompanyConversations();
        if (this.selectedStudent) {
          await this.loadCompanyMessages();
        }
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    openDiscussionByConversation(conversation) {
      const student = this.students.find(s => Number(s.personId) === Number(conversation.studentId));
      if (student) {
        this.openStudentDiscussion(student);
        return;
      }
      this.openStudentDiscussion({
        personId: conversation.studentId,
        name: conversation.studentName,
        username: conversation.studentName
      });
    },
    unreadCountByStudent(studentId) {
      const hit = this.companyConversations.find(c => Number(c.studentId) === Number(studentId));
      return hit ? Number(hit.unreadCount || 0) : 0;
    },
    handleStudentMessageKeydown(e) {
      // Enter sends message; Shift+Enter inserts newline.
      if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        this.sendMessage();
      }
    },
    handleCompanyMessageKeydown(e) {
      // Enter sends message; Shift+Enter inserts newline.
      if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        this.sendCompanyMessage();
      }
    },
    async loadCompanyMessages() {
      if (!ensureAuthed() || !this.selectedStudent) return;
      if (!this.companyUnitId) {
        await this.loadCompanyUnitId();
      }
      if (!this.companyUnitId) {
        this.error = '当前企业账号未绑定单位，无法进入讨论区';
        this.companyMessages = [];
        return;
      }
      try {
        const resp = await fetchMessages(
          this.companyUnitId,
          getAuthHeader(),
          this.selectedStudent.personId
        );
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.companyMessages = await resp.json();
        this.scrollCompanyDiscussionToBottom();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.companyMessages = [];
      }
    },
    scrollCompanyDiscussionToBottom() {
      this.$nextTick(() => {
        const el = document.getElementById('company-message-box');
        if (!el) return;
        el.scrollTop = el.scrollHeight;
      });
    },
    async sendCompanyMessage() {
      if (!ensureAuthed() || !this.selectedStudent || !this.companyNewMessage.trim()) return;
      if (!this.companyUnitId) {
        await this.loadCompanyUnitId();
      }
      if (!this.companyUnitId) {
        this.error = '当前企业账号未绑定单位，无法发送消息';
        return;
      }
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiSendMessage(
          this.companyUnitId,
          this.companyNewMessage.trim(),
          getAuthHeader(),
          this.selectedStudent.personId
        );
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('发送失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.companyNewMessage = '';
        await this.loadCompanyMessages();
        await this.loadCompanyConversations();
        this.scrollCompanyDiscussionToBottom();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async sendMessage() {
      if (!ensureAuthed() || !this.selectedUnit || !this.newMessage.trim()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiSendMessage(this.selectedUnit.unitId, this.newMessage.trim(), getAuthHeader());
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
    async loadMyResumes() {
      if (!ensureAuthed()) return;
      try {
        const resp = await fetchResumes(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.myResumes = await resp.json();
      } catch (e) {
        this.myResumes = [];
      }
    },
    async deliverResume() {
      if (!ensureAuthed() || !this.selectedUnit) return;
      const fileId = Number(this.deliveryForm.fileId);
      if (!fileId) return;

      this.loading = true;
      this.error = '';
      this.deliveryOk = '';
      try {
        const resp = await apiDeliverResume(this.selectedUnit.unitId, {
          fileId,
          jobId: this.pendingJobId || null,
          note: this.deliveryForm.note ? this.deliveryForm.note.trim() : ''
        }, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (resp.status === 409) throw new Error('你已向该企业投递过这份简历');
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('投递失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const data = await resp.json();
        this.deliveryOk = '投递成功：' + (data.fileName || '简历') + ' 已投递到 ' + this.selectedUnit.unitName;
        this.deliveryForm.note = '';
        this.pendingJobId = null;
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async deleteStudent(student) {
      if (!ensureAuthed()) return;
      if (!confirm(`确认删除学生 ${student.name || student.username}（ID=${student.personId}）吗？此操作会删除该用户的所有相关信息。`)) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteUser(student.personId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadMain();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    manageArchive(student) {
      if (!student || !student.personId) return;
      window.location.href = '/register.html?personId=' + encodeURIComponent(student.personId);
    }
  }
}).mount('#app');
