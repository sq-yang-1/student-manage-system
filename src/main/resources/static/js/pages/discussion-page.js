import {buildAuthedUrl, clearAuth, ensureAuthed, getAuthHeader, redirectToLogin} from '../common/auth.js';
import {handleUnauthorized, readErrorText} from '../common/http.js';
import {
    createDiscussionReply,
    createDiscussionTopic,
    deleteDiscussionReply,
    deleteDiscussionTopic,
    downloadDiscussionAttachment,
    fetchDiscussionReplies,
    fetchDiscussionTopics,
    previewDiscussionAttachment,
    updateDiscussionReply,
    updateDiscussionTopic
} from '../students/api.js';

const { createApp } = window.Vue;

createApp({
  data() {
    return {
      loading: false,
      error: '',
      currentUser: {
        username: '',
        style: ''
      },
      topicForm: {
        title: '',
        content: ''
      },
      topicAttachments: [],
      replyForm: {
        content: ''
      },
      replyAttachments: [],
      filters: {
        mine: false,
        status: '',
        keyword: '',
        page: 1,
        size: 10
      },
      hasNext: false,
      topics: [],
      selectedTopic: null,
      replies: [],
      topicOk: '',
      replyOk: '',
      liveState: '',
      notificationStream: null
    };
  },
  mounted() {
    if (!ensureAuthed()) return;
    this.currentUser.username = localStorage.getItem('username') || localStorage.getItem('name') || '';
    this.currentUser.style = localStorage.getItem('style') || '';
    this.startNotificationStream();
    this.loadPage();
  },
  beforeUnmount() {
    this.closeNotificationStream();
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
      this.closeNotificationStream();
      clearAuth();
      redirectToLogin();
    },
    startNotificationStream() {
      if (!window.EventSource || !ensureAuthed()) return;
      this.closeNotificationStream();
      try {
        const stream = new window.EventSource(buildAuthedUrl('/api/v1/notifications/stream'));
        stream.addEventListener('connected', () => {
          this.liveState = '实时答疑已连接';
        });
        stream.addEventListener('notification', async () => {
          this.liveState = '检测到讨论区更新，已自动刷新';
          await this.loadTopics();
        });
        stream.onerror = () => {
          this.liveState = '实时连接中断，浏览器会自动重连';
        };
        this.notificationStream = stream;
      } catch (e) {
        this.liveState = '当前浏览器不支持实时答疑';
      }
    },
    closeNotificationStream() {
      if (this.notificationStream) {
        this.notificationStream.close();
        this.notificationStream = null;
      }
    },
    topicStatusText(status) {
      return String(status).toUpperCase() === 'RESOLVED' ? '已解决' : '未解决';
    },
    statusClass(status) {
      return String(status).toUpperCase() === 'RESOLVED' ? 'resolved' : 'pending';
    },
    onTopicAttachmentsChange(e) {
      this.topicAttachments = Array.from(e?.target?.files || []);
    },
    onReplyAttachmentsChange(e) {
      this.replyAttachments = Array.from(e?.target?.files || []);
    },
    buildMultipartPayload(payload, files) {
      const fd = new FormData();
      Object.entries(payload || {}).forEach(([key, value]) => {
        fd.append(key, value == null ? '' : String(value));
      });
      (files || []).forEach((file) => fd.append('attachments', file));
      return fd;
    },
    clearTopicAttachments() {
      this.topicAttachments = [];
      if (this.$refs.topicAttachmentsInput) {
        this.$refs.topicAttachmentsInput.value = '';
      }
    },
    clearReplyAttachments() {
      this.replyAttachments = [];
      if (this.$refs.replyAttachmentsInput) {
        this.$refs.replyAttachmentsInput.value = '';
      }
    },
    attachmentText(attachments) {
      const count = Array.isArray(attachments) ? attachments.length : 0;
      return count ? `附件 ${count}` : '无附件';
    },
    async loadPage() {
      await this.loadTopics();
    },
    async loadTopics() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchDiscussionTopics(this.filters, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载主题失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.topics = await resp.json();
        this.hasNext = String(resp.headers.get('X-Has-Next') || 'false') === 'true';

        if (this.selectedTopic) {
          const found = this.topics.find((item) => item.topicId === this.selectedTopic.topicId);
          if (found) {
            this.selectedTopic = found;
            await this.loadReplies(found.topicId);
          } else {
            this.selectedTopic = null;
            this.replies = [];
          }
        }
      } catch (e) {
        this.error = e.message || '未知错误';
        this.topics = [];
        this.hasNext = false;
      } finally {
        this.loading = false;
      }
    },
    async applyFilters() {
      this.filters.page = 1;
      await this.loadTopics();
    },
    async prevPage() {
      if (this.filters.page <= 1) return;
      this.filters.page -= 1;
      await this.loadTopics();
    },
    async nextPage() {
      if (!this.hasNext) return;
      this.filters.page += 1;
      await this.loadTopics();
    },
    async createTopic() {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      this.topicOk = '';
      try {
        const payload = this.topicAttachments.length
          ? this.buildMultipartPayload(this.topicForm, this.topicAttachments)
          : this.topicForm;
        const resp = await createDiscussionTopic(payload, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('发布主题失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.topicForm.title = '';
        this.topicForm.content = '';
        this.clearTopicAttachments();
        await this.loadTopics();
        this.topicOk = '主题已发布';
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async selectTopic(topic) {
      this.selectedTopic = topic;
      this.replyForm.content = '';
      this.clearReplyAttachments();
      this.replyOk = '';
      await this.loadReplies(topic.topicId);
    },
    async loadReplies(topicId) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await fetchDiscussionReplies(topicId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('加载回复失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.replies = await resp.json();
      } catch (e) {
        this.error = e.message || '未知错误';
        this.replies = [];
      } finally {
        this.loading = false;
      }
    },
    async createReply() {
      if (!ensureAuthed() || !this.selectedTopic) return;
      this.loading = true;
      this.error = '';
      this.replyOk = '';
      try {
        const payload = this.replyAttachments.length
          ? this.buildMultipartPayload(this.replyForm, this.replyAttachments)
          : this.replyForm;
        const resp = await createDiscussionReply(this.selectedTopic.topicId, payload, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('发送回复失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.replyForm.content = '';
        this.clearReplyAttachments();
        await this.loadTopics();
        this.replyOk = '回复已发送';
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async editTopic(topic) {
      const title = window.prompt('请输入新的主题标题', topic.title || '');
      if (title === null) return;
      const content = window.prompt('请输入新的主题内容', topic.content || '');
      if (content === null) return;

      this.loading = true;
      this.error = '';
      try {
        const resp = await updateDiscussionTopic(topic.topicId, { title, content }, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('编辑主题失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadTopics();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async deleteTopic(topic) {
      if (!confirm('确认删除该主题及其全部回复吗？')) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await deleteDiscussionTopic(topic.topicId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除主题失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        this.selectedTopic = null;
        this.replies = [];
        await this.loadTopics();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async editReply(reply) {
      const content = window.prompt('请输入新的回复内容', reply.content || '');
      if (content === null) return;

      this.loading = true;
      this.error = '';
      try {
        const resp = await updateDiscussionReply(reply.replyId, { content }, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('编辑回复失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadTopics();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async deleteReply(reply) {
      if (!confirm('确认删除这条回复吗？')) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await deleteDiscussionReply(reply.replyId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok && resp.status !== 204) {
          const text = await readErrorText(resp);
          throw new Error('删除回复失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        await this.loadTopics();
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    },
    async previewAttachment(attachment) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await previewDiscussionAttachment(attachment.attachmentId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('附件预览失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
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
    async downloadAttachment(attachment) {
      if (!ensureAuthed()) return;
      this.loading = true;
      this.error = '';
      try {
        const resp = await downloadDiscussionAttachment(attachment.attachmentId, getAuthHeader());
        if (handleUnauthorized(resp)) return;
        if (!resp.ok) {
          const text = await readErrorText(resp);
          throw new Error('附件下载失败（HTTP ' + resp.status + '）' + (text ? '：' + text : ''));
        }
        const blob = await resp.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = attachment.fileName || ('discussion_attachment_' + attachment.attachmentId);
        document.body.appendChild(a);
        a.click();
        a.remove();
        window.URL.revokeObjectURL(url);
      } catch (e) {
        this.error = e.message || '未知错误';
      } finally {
        this.loading = false;
      }
    }
  }
}).mount('#app');
