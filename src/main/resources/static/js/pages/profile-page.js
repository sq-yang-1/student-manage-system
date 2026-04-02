import {clearAuth, ensureAuthed, getAuthHeader, getRoles, redirectToLogin, saveAuth} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    deleteMyAccount as apiDeleteMyAccount,
    fetchMyJobPreference,
    fetchProfile,
    switchRole,
    updateMyJobPreference,
    updateMyProfile,
    updateMyStuInfo
} from '../students/api.js';

const { createApp } = window.Vue;

createApp({
  data() {
    return {
      loading: false,
      error: '',
      currentUser: {
        username: '',
        style: '',
        roles: []
      },
      profile: null,
      profileForm: {
        mail: '',
        currentPassword: '',
        newPassword: ''
      },
      stuInfoForm: {
        name: '',
        sex: '',
        no: '',
        className: '',
        grade: '',
        col: '',
        teacher: ''
      },
      jobInfoForm: {
        name: '',
        sex: '',
        email: '',
        phone: '',
        address: '',
        addrNum: '',
        education: '',
        strong: '',
        experience: '',
        introduction: '',
        type: '',
        workPosition: '',
        workCity: '',
        wage: '',
        other: ''
      },
      profileOk: '',
      stuInfoOk: '',
      jobInfoOk: '',
      roleOk: ''
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.username = localStorage.getItem('username') || localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    this.currentUser.roles = getRoles();
    this.loadProfile();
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
    availableRoles() {
      const roles = Array.isArray(this.currentUser.roles) && this.currentUser.roles.length
        ? this.currentUser.roles
        : [Number(this.currentUser.style || 1)];
      return [...new Set(roles.map((item) => Number(item)).filter((item) => item === 1 || item === 2 || item === 3 || item === 4))];
    },
    assignedRoleText() {
      return this.availableRoles().map((item) => this.roleName(item)).join(' / ');
    },
    logout() {
      clearAuth();
      redirectToLogin();
    },
    async loadProfile() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      this.profileOk = '';
      this.stuInfoOk = '';
      this.jobInfoOk = '';
      this.roleOk = '';
      try {
        const resp = await fetchProfile(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.profile = await resp.json();
        this.profileForm.mail = this.profile?.mail || '';
        this.profileForm.currentPassword = '';
        this.profileForm.newPassword = '';

        const stuInfo = this.profile?.stuInfo || {};
        this.stuInfoForm.name = stuInfo.name || '';
        this.stuInfoForm.sex = stuInfo.sex || '';
        this.stuInfoForm.no = stuInfo.no || '';
        this.stuInfoForm.className = stuInfo.className || '';
        this.stuInfoForm.grade = stuInfo.grade || '';
        this.stuInfoForm.col = stuInfo.col || '';
        this.stuInfoForm.teacher = stuInfo.teacher || '';

        if (Number(this.currentUser.style) === 1) {
          const prefResp = await fetchMyJobPreference(getAuthHeader());
          if (!handleUnauthorized(prefResp) && prefResp.ok) {
            const pref = await prefResp.json();
            this.jobInfoForm.name = pref.name || '';
            this.jobInfoForm.sex = pref.sex || '';
            this.jobInfoForm.email = pref.email || '';
            this.jobInfoForm.phone = pref.phone || '';
            this.jobInfoForm.address = pref.address || '';
            this.jobInfoForm.addrNum = pref.addrNum || '';
            this.jobInfoForm.education = pref.education || '';
            this.jobInfoForm.strong = pref.strong || '';
            this.jobInfoForm.experience = pref.experience || '';
            this.jobInfoForm.introduction = pref.introduction || '';
            this.jobInfoForm.type = pref.type || '';
            this.jobInfoForm.workPosition = pref.workPosition || '';
            this.jobInfoForm.workCity = pref.workCity || '';
            this.jobInfoForm.wage = pref.wage || '';
            this.jobInfoForm.other = pref.other || '';
          }
        }
      } catch (e) {
        this.error = e.message || '未知错误';
        this.profile = null;
      } finally {
        this.loading = false;
      }
    },
    async switchActiveRole(nextRole) {
      const targetRole = Number(nextRole);
      if (!targetRole || targetRole === Number(this.currentUser.style)) return;
      this.loading = true;
      this.error = '';
      this.roleOk = '';
      try {
        const resp = await switchRole(targetRole, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('切换角色失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const data = await resp.json();
        saveAuth(data);
        this.currentUser.username = data.username || data.name || this.currentUser.username;
        this.currentUser.style = String(data.style ?? '');
        this.currentUser.roles = Array.isArray(data.roles) ? data.roles : [];
        this.roleOk = '当前激活角色已切换为：' + this.roleName(data.style);
        await this.loadProfile();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async saveProfile() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      this.profileOk = '';
      try {
        const resp = await updateMyProfile({
          mail: this.profileForm.mail,
          currentPassword: this.profileForm.currentPassword,
          newPassword: this.profileForm.newPassword
        }, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('保存账号信息失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.profile = await resp.json();
        this.profileForm.mail = this.profile?.mail || '';
        this.profileForm.currentPassword = '';
        this.profileForm.newPassword = '';
        this.profileOk = '账号信息已保存';
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async saveStuInfo() {
      if (!ensureAuthed() || Number(this.currentUser.style) !== 1) return;
      this.loading = true;
      this.error = '';
      this.stuInfoOk = '';
      try {
        const resp = await updateMyStuInfo(this.stuInfoForm, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('保存基础信息失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadProfile();
        this.stuInfoOk = '基础信息已保存';
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async saveJobInfo() {
      if (!ensureAuthed() || Number(this.currentUser.style) !== 1) return;
      this.loading = true;
      this.error = '';
      this.jobInfoOk = '';
      try {
        const resp = await updateMyJobPreference(this.jobInfoForm, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('保存求职档案失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.jobInfoOk = '求职档案已保存';
      } catch (e) {
        this.error = e.message || '未知错误';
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
