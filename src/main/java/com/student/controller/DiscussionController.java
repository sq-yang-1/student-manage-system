package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.AclPermission;
import com.student.security.AclTarget;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/discussions")
public class DiscussionController {

    private final DiscussionTopicService discussionTopicService;
    private final DiscussionReplyService discussionReplyService;
    private final DiscussionAttachmentService discussionAttachmentService;
    private final DiscussionModerationService discussionModerationService;
    private final PersonService personService;
    private final StuInfoService stuInfoService;
    private final NotificationFacadeService notificationFacadeService;
    private final OperationAuditService operationAuditService;
    private final PersonRoleAssignmentService roleAssignmentService;
    private final AclService aclService;

    @Value("${app.files.upload-dir:uploads}")
    private String uploadDir;

    public DiscussionController(
            DiscussionTopicService discussionTopicService,
            DiscussionReplyService discussionReplyService,
            DiscussionAttachmentService discussionAttachmentService,
            DiscussionModerationService discussionModerationService,
            PersonService personService,
            StuInfoService stuInfoService,
            NotificationFacadeService notificationFacadeService,
            OperationAuditService operationAuditService,
            PersonRoleAssignmentService roleAssignmentService,
            AclService aclService
    ) {
        this.discussionTopicService = discussionTopicService;
        this.discussionReplyService = discussionReplyService;
        this.discussionAttachmentService = discussionAttachmentService;
        this.discussionModerationService = discussionModerationService;
        this.personService = personService;
        this.stuInfoService = stuInfoService;
        this.notificationFacadeService = notificationFacadeService;
        this.operationAuditService = operationAuditService;
        this.roleAssignmentService = roleAssignmentService;
        this.aclService = aclService;
    }

    public record AttachmentResponse(
            Integer attachmentId,
            String fileName,
            String fileKind,
            LocalDateTime createdAt
    ) {
        public static AttachmentResponse from(DiscussionAttachment attachment) {
            return new AttachmentResponse(
                    attachment.getAttachmentId(),
                    attachment.getFileName(),
                    attachment.getFileKind(),
                    attachment.getCreatedAt()
            );
        }
    }

    public record TopicResponse(
            Integer topicId,
            Integer authorPersonId,
            String authorName,
            Integer authorStyle,
            String title,
            String content,
            String status,
            Long replyCount,
            Boolean canEdit,
            Boolean canReply,
            List<AttachmentResponse> attachments,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            LocalDateTime resolvedAt
    ) {
    }

    public record ReplyResponse(
            Integer replyId,
            Integer topicId,
            Integer authorPersonId,
            String authorName,
            Integer authorStyle,
            String content,
            Boolean canEdit,
            List<AttachmentResponse> attachments,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record TopicRequest(
            @NotBlank(message = "标题不能为空")
            @Size(max = 128, message = "标题最多128字")
            String title,

            @NotBlank(message = "内容不能为空")
            @Size(max = 2000, message = "内容最多2000字")
            String content
    ) {
    }

    public record ReplyRequest(
            @NotBlank(message = "回复内容不能为空")
            @Size(max = 2000, message = "回复内容最多2000字")
            String content
    ) {
    }

    @GetMapping("/topics")
    public List<TopicResponse> listTopics(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam(value = "mine", required = false, defaultValue = "false") boolean mine,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.READ, "无权限查看讨论区");
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();

        String normalizedStatus = normalizeStatus(status);
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);

        List<DiscussionTopic> all = discussionTopicService.list(new LambdaQueryWrapper<DiscussionTopic>()
                .orderByDesc(DiscussionTopic::getUpdatedAt)
                .orderByDesc(DiscussionTopic::getCreatedAt));

        List<TopicResponse> filtered = all.stream()
                .filter(topic -> !mine || viewerId.equals(topic.getAuthorPersonId()))
                .filter(topic -> normalizedStatus == null || normalizedStatus.equalsIgnoreCase(topic.getStatus()))
                .filter(topic -> matchTopicKeyword(topic, normalizedKeyword))
                .map(topic -> toTopicResponse(topic, viewerId, viewerStyle))
                .toList();

        List<TopicResponse> paged = paginate(filtered, page, size);
        writePageHeaders(response, filtered.size(), page, size);
        return paged;
    }

    @PostMapping(value = "/topics", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public TopicResponse createTopic(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody TopicRequest req
    ) {
        return createTopicInternal(principal, req.title(), req.content(), null);
    }

    @PostMapping(value = "/topics", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public TopicResponse createTopicMultipart(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestPart("title") String title,
            @RequestPart("content") String content,
            @RequestPart(value = "attachments", required = false) MultipartFile[] attachments
    ) {
        return createTopicInternal(principal, title, content, attachments);
    }

    @PatchMapping("/topics/{topicId}")
    public TopicResponse updateTopic(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("topicId") Integer topicId,
            @Valid @RequestBody TopicRequest req
    ) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.UPDATE, "无权限编辑讨论主题");
        discussionModerationService.verifyText(req.title());
        discussionModerationService.verifyText(req.content());

        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        DiscussionTopic topic = requireTopic(topicId);
        requireTopicOwnerOrAdmin(viewerId, viewerStyle, topic, "仅作者本人或管理员可编辑主题");

        topic.setTitle(req.title().trim());
        topic.setContent(req.content().trim());
        topic.setUpdatedAt(LocalDateTime.now());
        discussionTopicService.updateById(topic);

        operationAuditService.record(viewerId, viewerStyle, "UPDATE_DISCUSSION_TOPIC", "DiscussionTopic", topicId, "更新讨论主题");
        return toTopicResponse(topic, viewerId, viewerStyle);
    }

    @DeleteMapping("/topics/{topicId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTopic(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("topicId") Integer topicId
    ) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.DELETE, "无权限删除讨论主题");
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        DiscussionTopic topic = requireTopic(topicId);
        requireTopicOwnerOrAdmin(viewerId, viewerStyle, topic, "仅作者本人或管理员可删除主题");

        deleteAttachmentsByTopic(topicId);
        discussionReplyService.list(new LambdaQueryWrapper<DiscussionReply>().eq(DiscussionReply::getTopicId, topicId))
                .forEach(reply -> deleteAttachmentsByReply(reply.getReplyId()));
        discussionReplyService.remove(new LambdaQueryWrapper<DiscussionReply>()
                .eq(DiscussionReply::getTopicId, topicId));
        discussionTopicService.removeById(topicId);

        operationAuditService.record(viewerId, viewerStyle, "DELETE_DISCUSSION_TOPIC", "DiscussionTopic", topicId, "删除讨论主题");
    }

    @GetMapping("/topics/{topicId}/replies")
    public List<ReplyResponse> listReplies(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("topicId") Integer topicId
    ) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.READ, "无权限查看讨论回复");
        DiscussionTopic topic = requireTopic(topicId);
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();

        return discussionReplyService.list(new LambdaQueryWrapper<DiscussionReply>()
                        .eq(DiscussionReply::getTopicId, topicId)
                        .orderByAsc(DiscussionReply::getCreatedAt))
                .stream()
                .map(reply -> toReplyResponse(reply, viewerId, viewerStyle, topic))
                .toList();
    }

    @PostMapping(value = "/topics/{topicId}/replies", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReplyResponse createReply(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("topicId") Integer topicId,
            @Valid @RequestBody ReplyRequest req
    ) {
        return createReplyInternal(principal, topicId, req.content(), null);
    }

    @PostMapping(value = "/topics/{topicId}/replies", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReplyResponse createReplyMultipart(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("topicId") Integer topicId,
            @RequestPart("content") String content,
            @RequestPart(value = "attachments", required = false) MultipartFile[] attachments
    ) {
        return createReplyInternal(principal, topicId, content, attachments);
    }

    @PatchMapping("/replies/{replyId}")
    public ReplyResponse updateReply(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("replyId") Integer replyId,
            @Valid @RequestBody ReplyRequest req
    ) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.UPDATE, "无权限编辑讨论回复");
        discussionModerationService.verifyText(req.content());

        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        DiscussionReply reply = requireReply(replyId);
        if (!viewerId.equals(reply.getAuthorPersonId()) && !isAdmin(viewerStyle)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅回复作者本人或管理员可编辑回复");
        }

        DiscussionTopic topic = requireTopic(reply.getTopicId());
        reply.setContent(req.content().trim());
        reply.setUpdatedAt(LocalDateTime.now());
        discussionReplyService.updateById(reply);

        topic.setUpdatedAt(LocalDateTime.now());
        discussionTopicService.updateById(topic);

        operationAuditService.record(viewerId, viewerStyle, "UPDATE_DISCUSSION_REPLY", "DiscussionReply", replyId, "编辑讨论回复");
        return toReplyResponse(reply, viewerId, viewerStyle, topic);
    }

    @DeleteMapping("/replies/{replyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReply(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("replyId") Integer replyId
    ) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.DELETE, "无权限删除讨论回复");
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        DiscussionReply reply = requireReply(replyId);
        if (!viewerId.equals(reply.getAuthorPersonId()) && !isAdmin(viewerStyle)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅回复作者本人或管理员可删除回复");
        }

        DiscussionTopic topic = requireTopic(reply.getTopicId());
        deleteAttachmentsByReply(replyId);
        discussionReplyService.removeById(replyId);
        recalculateTopicStatus(topic);

        operationAuditService.record(viewerId, viewerStyle, "DELETE_DISCUSSION_REPLY", "DiscussionReply", replyId, "删除讨论回复");
    }

    @GetMapping("/attachments/{attachmentId}/download")
    public ResponseEntity<byte[]> downloadAttachment(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("attachmentId") Integer attachmentId
    ) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.READ, "无权限下载讨论附件");
        DiscussionAttachment attachment = requireAttachment(attachmentId);
        Path target = resolveAttachmentPath(attachment);
        byte[] bytes;
        try {
            bytes = java.nio.file.Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "附件不存在或无法读取");
        }
        String filename = attachment.getFileName() == null ? "attachment" : attachment.getFileName();
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded);
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }

    @GetMapping("/attachments/{attachmentId}/preview")
    public ResponseEntity<byte[]> previewAttachment(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("attachmentId") Integer attachmentId
    ) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.READ, "无权限预览讨论附件");
        DiscussionAttachment attachment = requireAttachment(attachmentId);
        Path target = resolveAttachmentPath(attachment);
        byte[] bytes;
        try {
            bytes = java.nio.file.Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "附件不存在或无法读取");
        }
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            String detected = java.nio.file.Files.probeContentType(target);
            if (StringUtils.hasText(detected)) {
                mediaType = MediaType.parseMediaType(detected);
            }
        } catch (Exception ignored) {
        }
        String filename = attachment.getFileName() == null ? "attachment" : attachment.getFileName();
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename*=UTF-8''" + encoded);
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }

    private TopicResponse createTopicInternal(PersonPrincipal principal, String title, String content, MultipartFile[] attachments) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.CREATE, "无权限发布讨论主题");
        discussionModerationService.verifyText(title);
        discussionModerationService.verifyText(content);

        Integer authorPersonId = principal.getPerson().getPersonId();
        Integer authorStyle = principal.getPerson().getStyle();

        DiscussionTopic topic = new DiscussionTopic();
        topic.setAuthorPersonId(authorPersonId);
        topic.setAuthorStyle(authorStyle);
        topic.setTitle(requiredTrimmed(title, "标题不能为空", 128));
        topic.setContent(requiredTrimmed(content, "内容不能为空", 2000));
        topic.setStatus(DiscussionTopicStatus.PENDING);
        topic.setCreatedAt(LocalDateTime.now());
        topic.setUpdatedAt(LocalDateTime.now());
        discussionTopicService.save(topic);
        storeAttachments(authorPersonId, topic.getTopicId(), null, attachments);

        if (authorStyle != null && authorStyle == PersonStyle.STUDENT) {
            notifyMentorPool(topic);
        }
        operationAuditService.record(authorPersonId, authorStyle, "CREATE_DISCUSSION_TOPIC", "DiscussionTopic", topic.getTopicId(), "创建讨论主题");
        return toTopicResponse(topic, authorPersonId, authorStyle);
    }

    private ReplyResponse createReplyInternal(PersonPrincipal principal, Integer topicId, String content, MultipartFile[] attachments) {
        aclService.requirePermission(principal, AclTarget.DISCUSSION, AclPermission.CREATE, "无权限发布讨论回复");
        discussionModerationService.verifyText(content);

        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        DiscussionTopic topic = requireTopic(topicId);

        DiscussionReply reply = new DiscussionReply();
        reply.setTopicId(topicId);
        reply.setAuthorPersonId(viewerId);
        reply.setAuthorStyle(viewerStyle);
        reply.setContent(requiredTrimmed(content, "回复内容不能为空", 2000));
        reply.setCreatedAt(LocalDateTime.now());
        reply.setUpdatedAt(LocalDateTime.now());
        discussionReplyService.save(reply);
        storeAttachments(viewerId, null, reply.getReplyId(), attachments);

        updateTopicStatusAfterReply(topic, viewerId, viewerStyle);
        operationAuditService.record(viewerId, viewerStyle, "CREATE_DISCUSSION_REPLY", "DiscussionReply", reply.getReplyId(), "回复讨论主题");

        if (!viewerId.equals(topic.getAuthorPersonId()) && isMentorStyle(viewerId, viewerStyle)) {
            notifyTopicAuthor(topic, reply);
        }
        return toReplyResponse(reply, viewerId, viewerStyle, topic);
    }

    private TopicResponse toTopicResponse(DiscussionTopic topic, Integer viewerId, Integer viewerStyle) {
        Person author = personService.getById(topic.getAuthorPersonId());
        long replyCount = discussionReplyService.count(new LambdaQueryWrapper<DiscussionReply>()
                .eq(DiscussionReply::getTopicId, topic.getTopicId()));
        return new TopicResponse(
                topic.getTopicId(),
                topic.getAuthorPersonId(),
                author == null ? null : author.getUsername(),
                topic.getAuthorStyle(),
                topic.getTitle(),
                topic.getContent(),
                topic.getStatus(),
                replyCount,
                viewerId.equals(topic.getAuthorPersonId()) || isAdmin(viewerStyle),
                true,
                loadTopicAttachments(topic.getTopicId()),
                topic.getCreatedAt(),
                topic.getUpdatedAt(),
                topic.getResolvedAt()
        );
    }

    private ReplyResponse toReplyResponse(DiscussionReply reply, Integer viewerId, Integer viewerStyle, DiscussionTopic topic) {
        Person author = personService.getById(reply.getAuthorPersonId());
        return new ReplyResponse(
                reply.getReplyId(),
                topic.getTopicId(),
                reply.getAuthorPersonId(),
                author == null ? null : author.getUsername(),
                reply.getAuthorStyle(),
                reply.getContent(),
                viewerId.equals(reply.getAuthorPersonId()) || isAdmin(viewerStyle),
                loadReplyAttachments(reply.getReplyId()),
                reply.getCreatedAt(),
                reply.getUpdatedAt()
        );
    }

    private boolean matchTopicKeyword(DiscussionTopic topic, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        Person author = personService.getById(topic.getAuthorPersonId());
        String authorName = author == null || author.getUsername() == null ? "" : author.getUsername().toLowerCase(Locale.ROOT);
        String title = topic.getTitle() == null ? "" : topic.getTitle().toLowerCase(Locale.ROOT);
        String content = topic.getContent() == null ? "" : topic.getContent().toLowerCase(Locale.ROOT);
        return title.contains(keyword) || content.contains(keyword) || authorName.contains(keyword);
    }

    private void updateTopicStatusAfterReply(DiscussionTopic topic, Integer viewerId, Integer viewerStyle) {
        topic.setUpdatedAt(LocalDateTime.now());
        if (isMentorStyle(viewerId, viewerStyle)) {
            topic.setStatus(DiscussionTopicStatus.RESOLVED);
            topic.setResolvedAt(LocalDateTime.now());
        } else if (viewerId.equals(topic.getAuthorPersonId())) {
            topic.setStatus(DiscussionTopicStatus.PENDING);
            topic.setResolvedAt(null);
        }
        discussionTopicService.updateById(topic);
    }

    private void notifyTopicAuthor(DiscussionTopic topic, DiscussionReply reply) {
        Notification notification = new Notification();
        notification.setPersonId(topic.getAuthorPersonId());
        notification.setType(NotificationType.DISCUSSION_REPLY);
        notification.setTitle("讨论区有新的导师答复");
        notification.setContent("主题《" + topic.getTitle() + "》收到新的回复：" + reply.getContent());
        notification.setRefType("DiscussionTopic");
        notification.setRefId(topic.getTopicId());
        notificationFacadeService.saveNotification(notification);
    }

    private void notifyMentorPool(DiscussionTopic topic) {
        for (Integer mentorId : resolveMentorPool(topic.getAuthorPersonId())) {
            if (mentorId.equals(topic.getAuthorPersonId())) {
                continue;
            }
            Notification notification = new Notification();
            notification.setPersonId(mentorId);
            notification.setType(NotificationType.DISCUSSION_PENDING);
            notification.setTitle("有新的学生答疑待处理");
            notification.setContent("学生发起了主题《" + topic.getTitle() + "》，请及时答复。");
            notification.setRefType("DiscussionTopic");
            notification.setRefId(topic.getTopicId());
            notificationFacadeService.saveNotification(notification);
        }
    }

    private List<Integer> resolveMentorPool(Integer studentId) {
        StuInfo stuInfo = stuInfoService.getById(studentId);
        String mentorName = stuInfo == null ? null : stuInfo.getTeacher();

        List<Person> people = personService.list().stream()
                .filter(this::hasTeacherRole)
                .sorted(Comparator.comparing(Person::getPersonId, Comparator.nullsLast(Integer::compareTo)))
                .toList();

        List<Integer> matched = new ArrayList<>();
        if (StringUtils.hasText(mentorName)) {
            for (Person person : people) {
                if (mentorName.trim().equalsIgnoreCase(person.getUsername())) {
                    matched.add(person.getPersonId());
                }
            }
        }
        if (!matched.isEmpty()) {
            return matched;
        }
        if (!people.isEmpty()) {
            return people.stream().map(Person::getPersonId).toList();
        }
        return personService.listByStyle(PersonStyle.ADMIN).stream().map(Person::getPersonId).toList();
    }

    private void recalculateTopicStatus(DiscussionTopic topic) {
        boolean hasMentorReply = discussionReplyService.list(new LambdaQueryWrapper<DiscussionReply>()
                        .eq(DiscussionReply::getTopicId, topic.getTopicId()))
                .stream()
                .anyMatch(reply -> isMentorStyle(reply.getAuthorPersonId(), reply.getAuthorStyle()));
        topic.setUpdatedAt(LocalDateTime.now());
        if (hasMentorReply) {
            topic.setStatus(DiscussionTopicStatus.RESOLVED);
            if (topic.getResolvedAt() == null) {
                topic.setResolvedAt(LocalDateTime.now());
            }
        } else {
            topic.setStatus(DiscussionTopicStatus.PENDING);
            topic.setResolvedAt(null);
        }
        discussionTopicService.updateById(topic);
    }

    private DiscussionTopic requireTopic(Integer topicId) {
        DiscussionTopic topic = discussionTopicService.getById(topicId);
        if (topic == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "讨论主题不存在");
        }
        return topic;
    }

    private DiscussionReply requireReply(Integer replyId) {
        DiscussionReply reply = discussionReplyService.getById(replyId);
        if (reply == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "讨论回复不存在");
        }
        return reply;
    }

    private DiscussionAttachment requireAttachment(Integer attachmentId) {
        DiscussionAttachment attachment = discussionAttachmentService.getById(attachmentId);
        if (attachment == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "讨论附件不存在");
        }
        return attachment;
    }

    private void requireTopicOwnerOrAdmin(Integer viewerId, Integer viewerStyle, DiscussionTopic topic, String message) {
        if (!viewerId.equals(topic.getAuthorPersonId()) && !isAdmin(viewerStyle)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
        }
    }

    private boolean isAdmin(Integer style) {
        return style != null && style == PersonStyle.ADMIN;
    }

    private boolean isMentorStyle(Integer personId, Integer style) {
        return (style != null && (style == PersonStyle.TEACHER || style == PersonStyle.ADMIN))
                || roleAssignmentService.listRoleCodes(personId, style).contains(PersonStyle.TEACHER);
    }

    private boolean hasTeacherRole(Person person) {
        return person != null
                && roleAssignmentService.listRoleCodes(person.getPersonId(), person.getStyle()).contains(PersonStyle.TEACHER);
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        if (!DiscussionTopicStatus.isValid(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "讨论状态不合法");
        }
        return status.trim().toUpperCase(Locale.ROOT);
    }

    private List<AttachmentResponse> loadTopicAttachments(Integer topicId) {
        return discussionAttachmentService.list(new LambdaQueryWrapper<DiscussionAttachment>()
                        .eq(DiscussionAttachment::getTopicId, topicId)
                        .orderByAsc(DiscussionAttachment::getAttachmentId))
                .stream()
                .map(AttachmentResponse::from)
                .toList();
    }

    private List<AttachmentResponse> loadReplyAttachments(Integer replyId) {
        return discussionAttachmentService.list(new LambdaQueryWrapper<DiscussionAttachment>()
                        .eq(DiscussionAttachment::getReplyId, replyId)
                        .orderByAsc(DiscussionAttachment::getAttachmentId))
                .stream()
                .map(AttachmentResponse::from)
                .toList();
    }

    private void storeAttachments(Integer uploaderId, Integer topicId, Integer replyId, MultipartFile[] attachments) {
        if (attachments == null || attachments.length == 0) {
            return;
        }
        for (MultipartFile attachment : attachments) {
            if (attachment == null || attachment.isEmpty()) {
                continue;
            }
            String originalName = StringUtils.cleanPath(attachment.getOriginalFilename() == null ? "attachment" : attachment.getOriginalFilename());
            if (originalName.contains("..")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "附件文件名不合法");
            }

            String storedName = UUID.randomUUID() + "_" + originalName.replaceAll("[\\\\/]+", "_");
            Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path attachmentDir = baseDir.resolve("discussions").resolve(String.valueOf(uploaderId)).normalize();
            Path target = attachmentDir.resolve(storedName).normalize();
            if (!target.startsWith(attachmentDir)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "附件路径不合法");
            }

            try {
                java.nio.file.Files.createDirectories(attachmentDir);
                attachment.transferTo(target);
            } catch (IOException ex) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "保存讨论附件失败");
            }

            DiscussionAttachment record = new DiscussionAttachment();
            record.setTopicId(topicId);
            record.setReplyId(replyId);
            record.setUploaderPersonId(uploaderId);
            record.setFileName(originalName);
            record.setFileUrl("discussions/" + uploaderId + "/" + storedName);
            record.setFileKind(StringUtils.hasText(attachment.getContentType()) ? attachment.getContentType() : "application/octet-stream");
            record.setCreatedAt(LocalDateTime.now());
            discussionAttachmentService.save(record);
        }
    }

    private void deleteAttachmentsByTopic(Integer topicId) {
        discussionAttachmentService.list(new LambdaQueryWrapper<DiscussionAttachment>()
                        .eq(DiscussionAttachment::getTopicId, topicId))
                .forEach(this::deleteAttachmentRecord);
    }

    private void deleteAttachmentsByReply(Integer replyId) {
        discussionAttachmentService.list(new LambdaQueryWrapper<DiscussionAttachment>()
                        .eq(DiscussionAttachment::getReplyId, replyId))
                .forEach(this::deleteAttachmentRecord);
    }

    private void deleteAttachmentRecord(DiscussionAttachment attachment) {
        try {
            java.nio.file.Files.deleteIfExists(resolveAttachmentPath(attachment));
        } catch (Exception ignored) {
        }
        discussionAttachmentService.removeById(attachment.getAttachmentId());
    }

    private Path resolveAttachmentPath(DiscussionAttachment attachment) {
        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = baseDir.resolve(attachment.getFileUrl()).normalize();
        Path attachmentRoot = baseDir.resolve("discussions").normalize();
        if (!target.startsWith(attachmentRoot)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限访问该附件");
        }
        return target;
    }

    private String requiredTrimmed(String value, String message, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return trimmed;
    }

    private <T> List<T> paginate(List<T> source, Integer page, Integer size) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        int safePage = page == null ? 1 : Math.max(1, page);
        int safeSize = size == null ? 20 : Math.max(1, Math.min(size, 500));
        int from = (safePage - 1) * safeSize;
        if (from >= source.size()) {
            return List.of();
        }
        int to = Math.min(source.size(), from + safeSize);
        return source.subList(from, to);
    }

    private void writePageHeaders(HttpServletResponse response, int total, Integer page, Integer size) {
        if (response == null) {
            return;
        }
        int safePage = page == null ? 1 : Math.max(1, page);
        int safeSize = size == null ? 20 : Math.max(1, Math.min(size, 500));
        int from = (safePage - 1) * safeSize;
        boolean hasNext = from + safeSize < total;
        response.setHeader("X-Total-Count", String.valueOf(total));
        response.setHeader("X-Page", String.valueOf(safePage));
        response.setHeader("X-Size", String.valueOf(safeSize));
        response.setHeader("X-Has-Next", String.valueOf(hasNext));
    }
}
