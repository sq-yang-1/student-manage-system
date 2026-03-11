export function createLoginState() {
  return {
    mode: 'login',
    username: '',
    password: '',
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
    loading: false,
    error: '',
    ok: ''
  };
}
