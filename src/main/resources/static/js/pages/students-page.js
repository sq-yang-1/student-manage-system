import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    deleteUser as apiDeleteUser,
    deliverResume as apiDeliverResume,
    fetchMessages,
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
        name: '',
        style: ''
      },
      students: [],
      units: [],
      selectedUnit: null,
      messages: [],
      newMessage: '',
      myResumes: [],
      deliveryForm: {
        fileId: '',
        note: ''
      },
      deliveryOk: ''
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.name = localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    this.loadMain();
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
    go(path) {
      window.location.href = path;
    },
    logout() {
      clearAuth();
      redirectToLogin();
    },
    async loadMain() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const style = Number(this.currentUser.style);
        const shouldLoadUnits = style === 1;
        const resp = shouldLoadUnits
          ? await fetchUnits(getAuthHeader())
          : await fetchStudents(getAuthHeader());

        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);

        const data = await resp.json();
        if (shouldLoadUnits) {
          this.units = data;
          this.students = [];
          this.selectedUnit = null;
          this.messages = [];
          this.myResumes = [];
          this.deliveryForm.fileId = '';
          this.deliveryForm.note = '';
          this.deliveryOk = '';
        } else {
          this.students = data;
          this.units = [];
          this.selectedUnit = null;
          this.messages = [];
          this.myResumes = [];
          this.deliveryForm.fileId = '';
          this.deliveryForm.note = '';
          this.deliveryOk = '';
        }
      } catch (e) {
        this.error = e.message || '未知错误';
        this.students = [];
        this.units = [];
        this.selectedUnit = null;
        this.messages = [];
      } finally {
        this.loading = false;
      }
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
    }
  }
}).mount('#app');
