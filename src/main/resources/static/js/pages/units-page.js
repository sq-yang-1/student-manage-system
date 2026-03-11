import {clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {deleteUnit as apiDeleteUnit, fetchUnits} from '../students/api.js';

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
      units: [],
      selectedUnit: null,
      showUnitModal: false
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.name = localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    if (Number(this.currentUser.style) === 2) {
      this.loadUnits();
    }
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
    async loadUnits() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchUnits(getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (resp.status === 403) throw new Error('无权限（仅管理员可用）');
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        this.units = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.units = [];
      } finally {
        this.loading = false;
      }
    },
    showUnitDetailModal(unit) {
      this.selectedUnit = unit;
      this.showUnitModal = true;
    },
    closeUnitModal() {
      this.showUnitModal = false;
      this.selectedUnit = null;
    },
    async deleteUnit(unit) {
      if (!ensureAuthed()) return;
      if (!confirm(`确认删除企业 ${unit.unitName}（ID=${unit.unitId}）吗？此操作不可恢复。`)) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await apiDeleteUnit(unit.unitId, getAuthHeader());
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
    }
  }
}).mount('#app');
