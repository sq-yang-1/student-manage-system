import {getToken, redirectToStudents, saveAuth} from '../common/auth.js';
import {createLoginState} from './state.js';
import {fetchCaptchaApi, forgotPasswordApi, loginApi, registerApi} from './api.js';

const { createApp } = window.Vue;

createApp({
  data() {
    return createLoginState();
  },
  mounted() {
    if (getToken()) {
      redirectToStudents();
      return;
    }
    this.refreshCaptcha();
    this.refreshResetCaptcha();
  },
  methods: {
    async switchMode(next) {
      this.mode = next;
      this.error = '';
      this.ok = '';
      if (next === 'login' && this.reg.username) {
        this.username = this.reg.username;
      }
      if (next === 'reset' && this.username) {
        this.reset.username = this.username;
      }
      if (next === 'login' || next === 'register') {
        await this.refreshCaptcha();
      } else {
        await this.refreshResetCaptcha();
      }
    },
    async refreshCaptcha() {
      try {
        const data = await fetchCaptchaApi();
        this.captcha.captchaId = data.captchaId || '';
        this.captcha.imageData = data.imageData || '';
        this.captcha.expiresInSeconds = data.expiresInSeconds || 0;
        this.captcha.code = '';
      } catch (e) {
        this.error = e?.message || '验证码加载失败';
      }
    },
    async refreshResetCaptcha() {
      try {
        const data = await fetchCaptchaApi();
        this.reset.captchaId = data.captchaId || '';
        this.reset.imageData = data.imageData || '';
        this.reset.expiresInSeconds = data.expiresInSeconds || 0;
        this.reset.captchaCode = '';
      } catch (e) {
        this.error = e?.message || '验证码加载失败';
      }
    },
    async login() {
      this.loading = true;
      this.error = '';
      this.ok = '';
      try {
        const data = await loginApi(this.username, this.password, this.captcha.captchaId, this.captcha.code);
        saveAuth(data);
        redirectToStudents();
      } catch (e) {
        this.error = e?.message || '登录失败';
        await this.refreshCaptcha();
      } finally {
        this.loading = false;
      }
    },
    async register() {
      this.loading = true;
      this.error = '';
      this.ok = '';
      try {
        const data = await registerApi(this.regType, this.reg, this.company, this.captcha.captchaId, this.captcha.code);
        if (this.regType === 'company') {
          this.ok = '企业注册成功：' + data.username + '（单位：' + (data.unitName || this.company.unitName) + '），请使用该账号登录。';
        } else {
          this.ok = '学生注册成功：' + data.username + '（学号：' + this.reg.no + '），请使用该账号登录。';
        }
        this.reg.password = '';
        await this.switchMode('login');
      } catch (e) {
        this.error = e?.message || '注册失败';
        await this.refreshCaptcha();
      } finally {
        this.loading = false;
      }
    },
    async resetPassword() {
      this.loading = true;
      this.error = '';
      this.ok = '';
      try {
        const data = await forgotPasswordApi(this.reset);
        this.ok = data.message || '密码已重置，请使用新密码登录';
        this.reset.newPassword = '';
        await this.switchMode('login');
      } catch (e) {
        this.error = e?.message || '找回密码失败';
        await this.refreshResetCaptcha();
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
