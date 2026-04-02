import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    createUser as apiCreateUser,
    deleteUser as apiDeleteUser,
    downloadUserResume as apiDownloadUserResume,
    fetchStudents,
    fetchUserAcl,
    fetchUserArchive,
    fetchUserResumes,
    fetchUsers,
    previewUserResume as apiPreviewUserResume,
    updateUser as apiUpdateUser,
    updateUserAcl,
    updateUserArchive
} from '../students/api.js';
import {getPageNumbers} from '../students/pagination.js';

const { createApp } = window.Vue;
const ACL_PERMISSION_OPTIONS = [
  { bit: 1, label: '增' },
  { bit: 2, label: '删' },
  { bit: 4, label: '改' },
  { bit: 8, label: '查' }
];

function createEmptyArchiveForm() {
  return {
    realName: '',
    sex: '',
    studentNo: '',
    className: '',
    grade: '',
    col: '',
    teacher: '',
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
      users: [],
      registerForm: {
        username: '',
        password: '',
        mail: '',
        style: 1,
        extraRoles: []
      },
      editForm: {
        personId: null
      },
      filters: {
        keyword: '',
        style: '',
        studentNo: ''
      },
      registerOk: '',
      pagination: {
        currentPage: 1,
        pageSize: 10,
        total: 0,
        totalPages: 0
      },
      archiveTargetId: '',
      archiveUser: null,
      archiveForm: createEmptyArchiveForm(),
      archiveOk: '',
      archiveStudentHints: [],
      archiveResumes: [],
      aclUser: null,
      aclEntries: [],
      aclOk: ''
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.username = localStorage.getItem('username') || localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';

    const personId = new URLSearchParams(window.location.search || '').get('personId');
    if (personId) {
      this.archiveTargetId = personId;
    }

    if (this.canManageUsers()) {
      this.loadUsers();
    } else if (this.canManageArchives()) {
      this.loadArchiveStudentHints();
    }

    if (this.canManageArchives() && this.archiveTargetId) {
      this.loadArchive();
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
    canManageUsers() {
      return Number(this.currentUser.style) === 2;
    },
    canManageArchives() {
      const style = Number(this.currentUser.style);
      return style === 2 || style === 4;
    },
    userAdminLabel() {
      return this.canManageUsers() ? '用户与档案' : '学生档案';
    },
    roleOptionList() {
      return [
        { value: 1, label: '学生用户' },
        { value: 2, label: '管理员' },
        { value: 4, label: '教师用户' }
      ];
    },
    extraRoleOptions() {
      return [
        { value: 1, label: '学生用户' },
        { value: 2, label: '管理员' },
        { value: 4, label: '教师用户' }
      ].filter((item) => Number(item.value) !== Number(this.registerForm.style));
    },
    normalizeExtraRoles() {
      const deduped = [...new Set((this.registerForm.extraRoles || []).map((item) => Number(item)).filter((item) => item === 1 || item === 2 || item === 4))];
      this.registerForm.extraRoles = deduped.filter((item) => item !== Number(this.registerForm.style));
    },
    roleSummary(user) {
      const roles = Array.isArray(user?.roles) && user.roles.length
        ? user.roles
        : [Number(user?.style || 1)];
      return roles.map((item) => this.roleName(item)).join(' / ');
    },
    aclPermissionOptions() {
      return ACL_PERMISSION_OPTIONS;
    },
    permissionStateText(state) {
      const safeState = Number(state || 0);
      const labels = ACL_PERMISSION_OPTIONS
        .filter((item) => (safeState & item.bit) === item.bit)
        .map((item) => item.label);
      return labels.length ? labels.join(' / ') : '无';
    },
    async loadUsers() {
      if (!ensureAuthed() || !this.canManageUsers()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchUsers({
          page: this.pagination.currentPage,
          size: this.pagination.pageSize,
          keyword: this.filters.keyword,
          style: this.filters.style,
          studentNo: this.filters.studentNo
        }, getAuthHeader());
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
    async loadArchiveStudentHints() {
      if (!ensureAuthed() || !this.canManageArchives() || this.canManageUsers()) return;
      try {
        const resp = await fetchStudents(getAuthHeader(), 1, 200);
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) return;
        this.archiveStudentHints = await resp.json();
      } catch (e) {
        this.archiveStudentHints = [];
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
    applyFilters() {
      this.pagination.currentPage = 1;
      this.loadUsers();
    },
    getPageNumbers() {
      return getPageNumbers(this.pagination.currentPage, this.pagination.totalPages);
    },
    startEdit(user) {
      this.editForm.personId = user.personId;
      this.registerForm.username = user.username || '';
      this.registerForm.password = '';
      this.registerForm.mail = user.mail || '';
      this.registerForm.style = Number(user.style || 1);
      this.registerForm.extraRoles = (Array.isArray(user.roles) ? user.roles : [])
        .map((item) => Number(item))
        .filter((item) => item !== Number(this.registerForm.style) && item !== 3);
      this.normalizeExtraRoles();
      this.registerOk = '';
      this.error = '';
    },
    cancelEdit() {
      this.editForm.personId = null;
      this.registerForm.username = '';
      this.registerForm.password = '';
      this.registerForm.mail = '';
      this.registerForm.style = 1;
      this.registerForm.extraRoles = [];
      this.registerOk = '';
    },
    async submitUser() {
      this.normalizeExtraRoles();
      if (this.editForm.personId) {
        await this.updateUser();
        return;
      }
      await this.createUser();
    },
    async createUser() {
      if (!ensureAuthed() || !this.canManageUsers()) return;
      this.loading = true;
      this.error = '';
      this.registerOk = '';
      try {
        const resp = await apiCreateUser({
          username: this.registerForm.username,
          password: this.registerForm.password,
          mail: this.registerForm.mail || null,
          style: this.registerForm.style,
          extraRoles: this.registerForm.extraRoles
        }, getAuthHeader());

        if (handleUnauthorized(resp)) return;
        if (resp.status === 403) throw new Error('无权限（仅管理员可用）');
        if (resp.status === 409) throw new Error('用户名已存在');
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('创建失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }

        const created = await resp.json();
        this.registerOk = '创建成功：' + created.username + '（ID=' + created.personId + '）';
        this.cancelEdit();
        this.registerOk = '创建成功：' + created.username + '（ID=' + created.personId + '）';
        await this.loadUsers();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async updateUser() {
      if (!ensureAuthed() || !this.canManageUsers() || !this.editForm.personId) return;
      this.loading = true;
      this.error = '';
      this.registerOk = '';
      try {
        const resp = await apiUpdateUser(this.editForm.personId, {
          username: this.registerForm.username,
          password: this.registerForm.password || null,
          mail: this.registerForm.mail || null,
          style: this.registerForm.style,
          extraRoles: this.registerForm.extraRoles
        }, getAuthHeader());

        if (handleUnauthorized(resp)) return;
        if (resp.status === 403) throw new Error('无权限（仅管理员可用）');
        if (resp.status === 409) throw new Error('用户名已存在');
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('更新失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }

        const updated = await resp.json();
        this.cancelEdit();
        this.registerOk = '更新成功：' + updated.username + '（ID=' + updated.personId + '）';
        await this.loadUsers();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async deleteUser(user) {
      if (!ensureAuthed() || !this.canManageUsers()) return;
      if (!confirm(`确认删除用户 ${user.username}（ID=${user.personId}）吗？此操作不可恢复。`)) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteUser(user.personId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        if (String(this.archiveTargetId) === String(user.personId)) {
          this.resetArchive();
        }
        if (String(this.aclUser?.personId || '') === String(user.personId)) {
          this.resetAcl();
        }
        await this.loadUsers();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    resetArchive() {
      this.archiveUser = null;
      this.archiveForm = createEmptyArchiveForm();
      this.archiveResumes = [];
      this.archiveOk = '';
    },
    resetAcl() {
      this.aclUser = null;
      this.aclEntries = [];
      this.aclOk = '';
    },
    openArchive(user) {
      this.archiveTargetId = String(user.personId);
      this.loadArchive();
    },
    openAcl(user) {
      this.loadUserAcl(user.personId);
    },
    applyArchive(archive) {
      this.archiveUser = archive?.user || null;
      const stuInfo = archive?.stuInfo || {};
      const jobInfo = archive?.jobInfo || {};
      this.archiveForm = {
        realName: stuInfo.name || jobInfo.name || '',
        sex: stuInfo.sex || jobInfo.sex || '',
        studentNo: stuInfo.no || '',
        className: stuInfo.className || '',
        grade: stuInfo.grade || '',
        col: stuInfo.col || '',
        teacher: stuInfo.teacher || '',
        email: jobInfo.email || this.archiveUser?.mail || '',
        phone: jobInfo.phone || '',
        address: jobInfo.address || '',
        addrNum: jobInfo.addrNum || '',
        education: jobInfo.education || '',
        strong: jobInfo.strong || '',
        experience: jobInfo.experience || '',
        introduction: jobInfo.introduction || '',
        type: jobInfo.type || '',
        workPosition: jobInfo.workPosition || '',
        workCity: jobInfo.workCity || '',
        wage: jobInfo.wage || '',
        other: jobInfo.other || ''
      };
    },
    async loadArchiveResumes(personId) {
      if (!ensureAuthed() || !this.canManageArchives() || !personId) return;
      try {
        const resp = await fetchUserResumes(personId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          this.archiveResumes = [];
          return;
        }
        this.archiveResumes = await resp.json();
      } catch (e) {
        this.archiveResumes = [];
      }
    },
    async previewArchiveResume(file) {
      if (!ensureAuthed() || !this.archiveUser || !file?.fileId) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiPreviewUserResume(this.archiveUser.personId, file.fileId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('预览简历失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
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
    async downloadArchiveResume(file) {
      if (!ensureAuthed() || !this.archiveUser || !file?.fileId) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDownloadUserResume(this.archiveUser.personId, file.fileId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('下载简历失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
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
    applyAclData(data) {
      this.aclUser = {
        personId: data?.personId,
        username: data?.username || '',
        style: data?.style,
        activeRole: data?.activeRole,
        roles: Array.isArray(data?.roles) ? data.roles : []
      };
      this.aclEntries = (data?.entries || []).map((item) => ({
        targetCode: item.targetCode,
        targetLabel: item.targetLabel || item.targetCode,
        defaultState: Number(item.defaultState || 0),
        effectiveState: Number(item.effectiveState || 0),
        overrideState: item.overrideState == null ? Number(item.effectiveState || 0) : Number(item.overrideState || 0),
        overrideEnabled: Boolean(item.overrideEnabled)
      }));
    },
    async loadUserAcl(personId) {
      if (!ensureAuthed() || !this.canManageUsers()) return;
      this.loading = true;
      this.error = '';
      this.aclOk = '';
      try {
        const resp = await fetchUserAcl(personId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (resp.status === 404) throw new Error('未找到该用户');
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载 ACL 失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const data = await resp.json();
        this.applyAclData(data);
      } catch (e) {
        this.error = e.message || '未知错误';
        this.resetAcl();
      } finally {
        this.loading = false;
      }
    },
    setAclOverride(entry, enabled) {
      entry.overrideEnabled = Boolean(enabled);
      if (entry.overrideEnabled && (entry.overrideState == null || Number.isNaN(Number(entry.overrideState)))) {
        entry.overrideState = Number(entry.effectiveState || entry.defaultState || 0);
      }
    },
    setAclPermission(entry, bit, checked) {
      const current = Number(entry.overrideState || 0);
      entry.overrideState = checked ? (current | bit) : (current & ~bit);
    },
    async saveAcl() {
      if (!ensureAuthed() || !this.canManageUsers() || !this.aclUser?.personId) return;
      this.loading = true;
      this.error = '';
      this.aclOk = '';
      try {
        const payload = {
          entries: this.aclEntries.map((item) => ({
            targetCode: item.targetCode,
            aclState: Number(item.overrideState || 0),
            overrideEnabled: Boolean(item.overrideEnabled)
          }))
        };
        const resp = await updateUserAcl(this.aclUser.personId, payload, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('保存 ACL 失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const data = await resp.json();
        this.applyAclData(data);
        this.aclOk = '用户权限覆盖已保存';
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async loadArchive() {
      if (!ensureAuthed() || !this.canManageArchives()) return;
      const personId = Number(this.archiveTargetId);
      if (!personId) {
        this.error = '请输入有效的学生ID';
        return;
      }
      this.loading = true;
      this.error = '';
      this.archiveOk = '';
      try {
        const resp = await fetchUserArchive(personId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (resp.status === 404) throw new Error('未找到该学生档案');
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载档案失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const data = await resp.json();
        this.applyArchive(data);
        await this.loadArchiveResumes(personId);
      } catch (e) {
        this.error = e.message || '未知错误';
        this.resetArchive();
      } finally {
        this.loading = false;
      }
    },
    async saveArchive() {
      if (!ensureAuthed() || !this.canManageArchives() || !this.archiveUser) return;
      this.loading = true;
      this.error = '';
      this.archiveOk = '';
      try {
        const resp = await updateUserArchive(this.archiveUser.personId, this.archiveForm, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('保存档案失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const data = await resp.json();
        this.applyArchive(data);
        await this.loadArchiveResumes(this.archiveUser?.personId);
        this.archiveOk = '学生档案已保存';
        if (this.canManageUsers()) {
          await this.loadUsers();
        }
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
