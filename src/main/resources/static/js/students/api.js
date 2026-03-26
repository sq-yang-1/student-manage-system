export async function fetchProfile(headers) {
  return await fetch('/api/v1/profile/me', { headers });
}

export async function updateMyProfile(payload, headers) {
  return await fetch('/api/v1/profile/me', {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function fetchStuInfo(headers) {
  return await fetch('/api/v1/stuinfo/me', { headers });
}

export async function updateMyStuInfo(payload, headers) {
  return await fetch('/api/v1/stuinfo/me', {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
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

export async function previewResume(fileId, headers) {
  return await fetch('/api/v1/resume/' + fileId + '/preview', { headers });
}

export async function exportResumeWorkbook(headers) {
  return await fetch('/api/v1/resume/export', { headers });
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

export async function withdrawDelivery(deliveryId, headers) {
  return await fetch('/api/v1/deliveries/' + deliveryId + '/withdraw', {
    method: 'PATCH',
    headers
  });
}

export async function deleteDelivery(deliveryId, headers) {
  return await fetch('/api/v1/deliveries/' + deliveryId, {
    method: 'DELETE',
    headers
  });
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

export async function rebuildJobRecommendations(headers) {
  return await fetch('/api/v1/jobs/recommendations/rebuild', {
    method: 'POST',
    headers
  });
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

export async function fetchUsers(pageOrParams, sizeOrHeaders, maybeHeaders) {
  let params = {};
  let headers = maybeHeaders;

  if (typeof pageOrParams === 'object' && pageOrParams !== null && !Array.isArray(pageOrParams)) {
    params = pageOrParams;
    headers = sizeOrHeaders;
  } else {
    params = {
      page: pageOrParams,
      size: sizeOrHeaders
    };
  }

  const qs = new URLSearchParams();
  qs.set('page', String(params.page || 1));
  qs.set('size', String(params.size || 10));
  if (params.keyword) qs.set('keyword', String(params.keyword));
  if (params.style !== null && params.style !== undefined && params.style !== '') qs.set('style', String(params.style));
  if (params.studentNo) qs.set('studentNo', String(params.studentNo));
  return await fetch('/api/v1/admin/users?' + qs.toString(), { headers });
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

export async function updateUser(personId, payload, headers) {
  return await fetch('/api/v1/admin/users/' + personId, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function fetchUserArchive(personId, headers) {
  return await fetch('/api/v1/admin/users/' + personId + '/archive', { headers });
}

export async function fetchUserResumes(personId, headers) {
  return await fetch('/api/v1/resume/admin/users/' + personId, { headers });
}

export async function previewUserResume(personId, fileId, headers) {
  return await fetch('/api/v1/resume/admin/users/' + personId + '/' + fileId + '/preview', { headers });
}

export async function downloadUserResume(personId, fileId, headers) {
  return await fetch('/api/v1/resume/admin/users/' + personId + '/' + fileId + '/download', { headers });
}

export async function fetchUserAcl(personId, headers) {
  return await fetch('/api/v1/admin/users/' + personId + '/acl', { headers });
}

export async function updateUserAcl(personId, payload, headers) {
  return await fetch('/api/v1/admin/users/' + personId + '/acl', {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function updateUserArchive(personId, payload, headers) {
  return await fetch('/api/v1/admin/users/' + personId + '/archive', {
    method: 'PATCH',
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

export async function fetchDiscussionTopics(params, headers) {
  const qs = new URLSearchParams();
  if (params) {
    if (params.mine) qs.set('mine', 'true');
    if (params.status) qs.set('status', String(params.status));
    if (params.keyword) qs.set('keyword', String(params.keyword));
    qs.set('page', String(params.page || 1));
    qs.set('size', String(params.size || 20));
  }
  const suffix = qs.toString() ? ('?' + qs.toString()) : '';
  return await fetch('/api/v1/discussions/topics' + suffix, { headers });
}

export async function createDiscussionTopic(payload, headers) {
  const isForm = payload instanceof FormData;
  return await fetch('/api/v1/discussions/topics', {
    method: 'POST',
    headers: isForm ? headers : {
      'Content-Type': 'application/json',
      ...headers
    },
    body: isForm ? payload : JSON.stringify(payload)
  });
}

export async function updateDiscussionTopic(topicId, payload, headers) {
  return await fetch('/api/v1/discussions/topics/' + topicId, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function deleteDiscussionTopic(topicId, headers) {
  return await fetch('/api/v1/discussions/topics/' + topicId, {
    method: 'DELETE',
    headers
  });
}

export async function fetchDiscussionReplies(topicId, headers) {
  return await fetch('/api/v1/discussions/topics/' + topicId + '/replies', { headers });
}

export async function createDiscussionReply(topicId, payload, headers) {
  const isForm = payload instanceof FormData;
  return await fetch('/api/v1/discussions/topics/' + topicId + '/replies', {
    method: 'POST',
    headers: isForm ? headers : {
      'Content-Type': 'application/json',
      ...headers
    },
    body: isForm ? payload : JSON.stringify(payload)
  });
}

export async function updateDiscussionReply(replyId, payload, headers) {
  return await fetch('/api/v1/discussions/replies/' + replyId, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function deleteDiscussionReply(replyId, headers) {
  return await fetch('/api/v1/discussions/replies/' + replyId, {
    method: 'DELETE',
    headers
  });
}

export async function previewDiscussionAttachment(attachmentId, headers) {
  return await fetch('/api/v1/discussions/attachments/' + attachmentId + '/preview', { headers });
}

export async function downloadDiscussionAttachment(attachmentId, headers) {
  return await fetch('/api/v1/discussions/attachments/' + attachmentId + '/download', { headers });
}

export async function fetchInternshipScores(params, headers) {
  const qs = new URLSearchParams();
  if (params) {
    if (params.studentId) qs.set('studentId', String(params.studentId));
    if (params.unitId) qs.set('unitId', String(params.unitId));
    qs.set('page', String(params.page || 1));
    qs.set('size', String(params.size || 20));
  }
  const suffix = qs.toString() ? ('?' + qs.toString()) : '';
  return await fetch('/api/v1/internship-scores' + suffix, { headers });
}

export async function fetchMyInternshipScores(headers) {
  return await fetch('/api/v1/internship-scores/me', { headers });
}

export async function fetchMyInternshipLogs(params, headers) {
  const qs = new URLSearchParams();
  if (params) {
    if (params.unitId) qs.set('unitId', String(params.unitId));
    qs.set('page', String(params.page || 1));
    qs.set('size', String(params.size || 20));
  }
  const suffix = qs.toString() ? ('?' + qs.toString()) : '';
  return await fetch('/api/v1/internship-logs/my' + suffix, { headers });
}

export async function fetchInternshipLogs(params, headers) {
  const qs = new URLSearchParams();
  if (params) {
    if (params.studentId) qs.set('studentId', String(params.studentId));
    if (params.unitId) qs.set('unitId', String(params.unitId));
    if (params.dateFrom) qs.set('dateFrom', String(params.dateFrom));
    if (params.dateTo) qs.set('dateTo', String(params.dateTo));
    qs.set('page', String(params.page || 1));
    qs.set('size', String(params.size || 20));
  }
  const suffix = qs.toString() ? ('?' + qs.toString()) : '';
  return await fetch('/api/v1/internship-logs' + suffix, { headers });
}

export async function createInternshipLog(payload, headers) {
  return await fetch('/api/v1/internship-logs', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function updateInternshipLog(logId, payload, headers) {
  return await fetch('/api/v1/internship-logs/' + logId, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function deleteInternshipLog(logId, headers) {
  return await fetch('/api/v1/internship-logs/' + logId, {
    method: 'DELETE',
    headers
  });
}

export async function saveInternshipScore(payload, headers) {
  return await fetch('/api/v1/internship-scores', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify(payload)
  });
}

export async function deleteInternshipScore(scoreId, headers) {
  return await fetch('/api/v1/internship-scores/' + scoreId, {
    method: 'DELETE',
    headers
  });
}

export async function switchRole(style, headers) {
  return await fetch('/api/v1/auth/switch-role', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    body: JSON.stringify({ style })
  });
}
