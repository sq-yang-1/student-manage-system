export function createStudentsState() {
  return {
    students: [],
    users: [],
    units: [],
    selectedUnit: null,
    showUnitModal: false,
    messages: [],
    newMessage: '',
    resumes: [],
    stuInfo: null,
    resumeFile: null,
    loading: false,
    error: '',
    activeMenu: 'students',
    currentUser: {
      username: '',
      style: ''
    },
    registerForm: {
      username: '',
      password: '',
      mail: '',
      style: 1
    },
    registerOk: '',
    resumeOk: '',
    profile: null,
    pagination: {
      currentPage: 1,
      pageSize: 10,
      total: 0,
      totalPages: 0
    }
  };
}
