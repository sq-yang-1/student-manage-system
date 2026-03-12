export async function fetchProfile(headers) {
  return await fetch('/api/v1/profile/me', { headers });
}

export async function fetchStuInfo(headers) {
  return await fetch('/api/v1/stuinfo/me', { headers });
}

export async function fetchResumes(headers) {
  return await fetch('/api/v1/resume', { headers });
}

export async function uploadResume(file, headers) {
  const fd = new FormData();
  fd.append('file', file);
  fd.append('kind', 'resume');
  return await fetch('/api/v1/resume', {
    method: 'POST',
    headers,
    body: fd
  });
}

export async function downloadResume(fileId, headers) {
  return await fetch('/api/v1/resume/' + fileId + '/download', { headers });
}

export async function fetchStudents(headers, page = 1, size = 20) {
  const qs = new URLSearchParams();
  qs.set('page', String(page || 1));
  qs.set('size', String(size || 20));
  return await fetch('/api/v1/students?' + qs.toString(), { headers });
}

export async function fetchUnits(headers, page = 1, size = 20) {
  const qs = new URLSearchParams();
  qs.set('page', String(page || 1));
  qs.set('size', String(size || 20));
  return await fetch('/api/v1/units?' + qs.toString(), { headers });
}

export async function fetchUnitDetail(unitId, headers) {
  return await fetch('/api/v1/units/' + unitId, { headers });
}

export async function fetchMessages(unitId, headers, studentId = null) {
  const query = studentId ? ('?studentId=' + encodeURIComponent(studentId)) : '';
  return await fetch('/api/v1/units/' + unitId + '/messages' + query, { headers });
}

export async function sendMessage(unitId, content, headers, studentId = null) {
  const payload = { content };
  if (studentId) {
    payload.studentId = Number(studentId);
  }
  return await fetch('/api/v1/units/' + unitId + '/messages', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function fetchConversations(unitId, headers, keyword = '', unreadOnly = false, page = 1, size = 20) {
  const qs = new URLSearchParams();
  if (keyword && String(keyword).trim()) {
    qs.set('keyword', String(keyword).trim());
  }
  if (unreadOnly) {
    qs.set('unreadOnly', 'true');
  }
  qs.set('page', String(page || 1));
  qs.set('size', String(size || 20));
  const suffix = qs.toString() ? ('?' + qs.toString()) : '';
  return await fetch('/api/v1/units/' + unitId + '/conversations' + suffix, { headers });
}

export async function batchReadConversations(unitId, studentIds, headers) {
  const payload = Array.isArray(studentIds) && studentIds.length ? { studentIds } : {};
  return await fetch('/api/v1/units/' + unitId + '/conversations/read-batch', {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function deliverResume(unitId, payload, headers) {
  return await fetch('/api/v1/units/' + unitId + '/deliveries', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function fetchUnitDeliveries(unitId, headers, status = null, page = 1, size = 20) {
  const qs = new URLSearchParams();
  if (status !== null && status !== undefined && status !== '') {
    qs.set('status', String(status));
  }
  qs.set('page', String(page || 1));
  qs.set('size', String(size || 20));
  const suffix = qs.toString() ? ('?' + qs.toString()) : '';
  return await fetch('/api/v1/units/' + unitId + '/deliveries' + suffix, { headers });
}

export async function fetchMyDeliveries(headers) {
  return await fetch('/api/v1/deliveries/my', { headers });
}

export async function updateDeliveryStatus(deliveryId, payload, headers) {
  return await fetch('/api/v1/deliveries/' + deliveryId + '/status', {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function fetchDeliveryStatusHistory(deliveryId, headers) {
  return await fetch('/api/v1/deliveries/' + deliveryId + '/status-history', { headers });
}

export async function createInterview(deliveryId, payload, headers) {
  return await fetch('/api/v1/deliveries/' + deliveryId + '/interviews', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function fetchDeliveryInterviews(deliveryId, headers) {
  return await fetch('/api/v1/deliveries/' + deliveryId + '/interviews', { headers });
}

export async function fetchMyInterviews(headers) {
  return await fetch('/api/v1/interviews/my', { headers });
}

export async function ackInterview(interviewId, headers) {
  return await fetch('/api/v1/interviews/' + interviewId + '/ack', {
    method: 'PATCH',
    headers
  });
}

export async function fetchNotifications(unreadOnly, limit, headers) {
  return await fetch('/api/v1/notifications?unreadOnly=' + (unreadOnly ? 'true' : 'false') + '&limit=' + limit, { headers });
}

export async function fetchNotificationUnreadCount(headers) {
  return await fetch('/api/v1/notifications/unread-count', { headers });
}

export async function readNotification(notificationId, headers) {
  return await fetch('/api/v1/notifications/' + notificationId + '/read', {
    method: 'PATCH',
    headers
  });
}

export async function readAllNotifications(headers) {
  return await fetch('/api/v1/notifications/read-all', {
    method: 'PATCH',
    headers
  });
}

export async function downloadDeliveredResume(deliveryId, headers) {
  return await fetch('/api/v1/deliveries/' + deliveryId + '/resume/download', { headers });
}

export async function previewDeliveredResume(deliveryId, headers) {
  return await fetch('/api/v1/deliveries/' + deliveryId + '/resume/preview', { headers });
}

export async function fetchJobs(all, headers, page = 1, size = 20) {
  const qs = new URLSearchParams();
  qs.set('all', all ? 'true' : 'false');
  qs.set('page', String(page || 1));
  qs.set('size', String(size || 20));
  return await fetch('/api/v1/jobs?' + qs.toString(), { headers });
}

export async function fetchMyJobs(headers, page = 1, size = 20) {
  const qs = new URLSearchParams();
  qs.set('page', String(page || 1));
  qs.set('size', String(size || 20));
  return await fetch('/api/v1/jobs/mine?' + qs.toString(), { headers });
}

export async function createJob(payload, headers) {
  return await fetch('/api/v1/jobs', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function deleteJob(jobId, headers) {
  return await fetch('/api/v1/jobs/' + jobId, {
    method: 'DELETE',
    headers
  });
}

export async function fetchJobRecommendations(limit, headers) {
  return await fetch('/api/v1/jobs/recommendations?limit=' + limit, { headers });
}

export async function trackRecommendationExposures(jobIds, headers) {
  return await fetch('/api/v1/jobs/recommendations/exposures', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify({ jobIds })
  });
}

export async function trackJobBehavior(jobId, behaviorType, source, sourceRank, headers) {
  return await fetch('/api/v1/jobs/' + jobId + '/behavior', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify({ behaviorType, source, sourceRank })
  });
}

export async function fetchRecommendationReport(headers) {
  return await fetch('/api/v1/jobs/recommendations/report', { headers });
}

export async function fetchMyJobPreference(headers) {
  return await fetch('/api/v1/job-preference/me', { headers });
}

export async function updateMyJobPreference(payload, headers) {
  return await fetch('/api/v1/job-preference/me', {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function fetchUsers(page, size, headers) {
  return await fetch('/api/v1/admin/users?page=' + page + '&size=' + size, { headers });
}

export async function createUser(payload, headers) {
  return await fetch('/api/v1/admin/users', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function deleteUser(personId, headers) {
  return await fetch('/api/v1/admin/users/' + personId, {
    method: 'DELETE',
    headers
  });
}

export async function deleteMyAccount(headers) {
  return await fetch('/api/v1/profile/me', {
    method: 'DELETE',
    headers
  });
}

export async function deleteUnit(unitId, headers) {
  return await fetch('/api/v1/units/' + unitId, {
    method: 'DELETE',
    headers
  });
}

export async function fetchOperationAudits(params, headers) {
  const qs = new URLSearchParams();
  if (params) {
    if (params.action) qs.set('action', String(params.action));
    if (params.operatorId) qs.set('operatorId', String(params.operatorId));
    if (params.targetType) qs.set('targetType', String(params.targetType));
    if (params.dateFrom) qs.set('dateFrom', String(params.dateFrom));
    if (params.dateTo) qs.set('dateTo', String(params.dateTo));
    qs.set('page', String(params.page || 1));
    qs.set('size', String(params.size || 20));
  }
  const suffix = qs.toString() ? ('?' + qs.toString()) : '';
  return await fetch('/api/v1/admin/audits' + suffix, { headers });
}
