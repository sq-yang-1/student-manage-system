import {getToken, redirectToStudents, saveAuth} from '../common/auth.js';
import {createLoginState} from './state.js';
import {loginApi, registerApi} from './api.js';

const { createApp } = window.Vue;

createApp({
  data() {
    return createLoginState();
  },
  mounted() {
    if (getToken()) {
      redirectToStudents();
    }
  },
  methods: {
    switchMode(next) {
      this.mode = next;
      this.error = '';
      this.ok = '';
      if (next === 'login' && this.reg.username) {
        this.username = this.reg.username;
      }
    },
    async login() {
      this.loading = true;
      this.error = '';
      this.ok = '';
      try {
        const data = await loginApi(this.username, this.password);
        saveAuth(data);
        redirectToStudents();
      } catch (e) {
        this.error = e?.message || '登录失败';
      } finally {
        this.loading = false;
      }
    },
    async register() {
      this.loading = true;
      this.error = '';
      this.ok = '';
      try {
        const data = await registerApi(this.regType, this.reg, this.company);
        if (this.regType === 'company') {
          this.ok = '企业注册成功：' + data.username + '（单位：' + (data.unitName || this.company.unitName) + '），请使用该账号登录。';
        } else {
          this.ok = '学生注册成功：' + data.username + '（学号：' + this.reg.no + '），请使用该账号登录。';
        }
        this.reg.password = '';
        this.switchMode('login');
      } catch (e) {
        this.error = e?.message || '注册失败';
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
