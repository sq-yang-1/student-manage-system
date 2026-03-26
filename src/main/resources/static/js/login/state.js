export function createLoginState() {
  return {
    mode: 'login',
    username: '',
    password: '',
    captcha: {
      captchaId: '',
      imageData: '',
      code: '',
      expiresInSeconds: 0
    },
    regType: 'student',
    reg: {
      username: '',
      password: '',
      mail: '',
      name: '',
      sex: '',
      no: '',
      className: '',
      grade: '',
      col: '',
      teacher: '',
      style: 1
    },
    company: {
      unitName: '',
      unitType: '',
      contactPerson: '',
      phone: '',
      address: '',
      city: '',
      province: '',
      website: '',
      description: ''
    },
    reset: {
      username: '',
      mail: '',
      newPassword: '',
      captchaId: '',
      imageData: '',
      captchaCode: '',
      expiresInSeconds: 0
    },
    loading: false,
    error: '',
    ok: ''
  };
}
