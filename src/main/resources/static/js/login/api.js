import {readErrorText} from '../common/http.js';

export async function fetchCaptchaApi() {
  const resp = await fetch('/api/v1/auth/captcha');
  if (!resp.ok) {
    const text = await readErrorText(resp);
    throw new Error('获取验证码失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
  }
  return await resp.json();
}

export async function loginApi(username, password, captchaId, captchaCode) {
  const resp = await fetch('/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password, captchaId, captchaCode })
  });

  if (resp.status === 401) {
    throw new Error('用户名或密码错误');
  }
  if (!resp.ok) {
    const text = await readErrorText(resp);
    throw new Error('登录失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
  }
  return await resp.json();
}

export async function registerApi(regType, reg, company, captchaId, captchaCode) {
  const url = regType === 'company' ? '/api/v1/auth/register/company' : '/api/v1/auth/register';
  const payload = regType === 'company'
    ? {
        username: reg.username,
        password: reg.password,
        mail: reg.mail || null,
        unitName: company.unitName,
        unitType: company.unitType || null,
        contactPerson: company.contactPerson || null,
        phone: company.phone || null,
        address: company.address || null,
        city: company.city || null,
        province: company.province || null,
        website: company.website || null,
        description: company.description || null,
        captchaId,
        captchaCode
      }
    : {
        username: reg.username,
        password: reg.password,
        mail: reg.mail || null,
        name: reg.name,
        sex: reg.sex || null,
        no: reg.no,
        className: reg.className || null,
        grade: reg.grade || null,
        col: reg.col || null,
        teacher: reg.teacher || null,
        style: reg.style,
        captchaId,
        captchaCode
      };

  const resp = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });

  if (resp.status === 409) {
    throw new Error('用户名或单位名称已存在');
  }
  if (!resp.ok) {
    const text = await readErrorText(resp);
    throw new Error('注册失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
  }

  return await resp.json();
}

export async function forgotPasswordApi(reset) {
  const resp = await fetch('/api/v1/auth/forgot-password', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      username: reset.username,
      mail: reset.mail,
      newPassword: reset.newPassword,
      captchaId: reset.captchaId,
      captchaCode: reset.captchaCode
    })
  });

  if (!resp.ok) {
    const text = await readErrorText(resp);
    throw new Error('找回密码失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
  }
  return await resp.json();
}
