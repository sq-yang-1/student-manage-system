package com.student;

import com.student.entity.*;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Week1HardeningIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AccessGuardService accessGuardService;
    @MockBean
    private StudentUnitMessageService messageService;
    @MockBean
    private PersonService personService;
    @MockBean
    private ResumeDeliveryService resumeDeliveryService;
    @MockBean
    private FilesService filesService;
    @MockBean
    private UnitService unitService;
    @MockBean
    private JobPostService jobPostService;
    @MockBean
    private GetJobInfoService getJobInfoService;
    @MockBean
    private JobBehaviorService jobBehaviorService;
    @MockBean
    private RecommendationEngineService recommendationEngineService;
    @MockBean
    private InternshipLogService internshipLogService;
    @MockBean
    private OperationAuditService operationAuditService;
    @MockBean
    private ResumeDeliveryStatusHistoryService historyService;
    @MockBean
    private InterviewService interviewService;
    @MockBean
    private NotificationService notificationService;
    @MockBean
    private StuInfoService stuInfoService;
    @MockBean
    private AccountService accountService;
    @MockBean
    private StudentService studentService;
    @MockBean
    private CaptchaService captchaService;
    @MockBean
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        reset(accessGuardService, messageService, personService, resumeDeliveryService, filesService, unitService, jobPostService, getJobInfoService, jobBehaviorService, recommendationEngineService, internshipLogService, operationAuditService, historyService, interviewService, notificationService, captchaService, passwordEncoder);
    }

    @Test
    void unauthorized_should_return_standard_error_payload() throws Exception {
        mockMvc.perform(get("/api/v1/jobs/mine"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.traceId", not(isEmptyOrNullString())));
    }

    @Test
    void validation_error_should_return_standard_error_payload() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.traceId", not(isEmptyOrNullString())));
    }

    @Test
    void captcha_endpoint_returns_image_data() throws Exception {
        when(captchaService.generateChallenge()).thenReturn(
                new CaptchaService.CaptchaChallenge("cid-1", "data:image/svg+xml;base64,abc", 300)
        );

        mockMvc.perform(get("/api/v1/auth/captcha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.captchaId").value("cid-1"))
                .andExpect(jsonPath("$.imageData").value("data:image/svg+xml;base64,abc"))
                .andExpect(jsonPath("$.expiresInSeconds").value(300));
    }

    @Test
    void forgot_password_success_updates_password() throws Exception {
        Person p = new Person();
        p.setPersonId(101);
        p.setUsername("alice");
        p.setMail("alice@example.com");
        p.setPassword("old");
        when(personService.getOne(any())).thenReturn(p);
        when(passwordEncoder.encode("newpass123")).thenReturn("encoded");
        when(personService.updateById(any(Person.class))).thenReturn(true);

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"alice",
                                  "mail":"alice@example.com",
                                  "newPassword":"newpass123",
                                  "captchaId":"cid-1",
                                  "captchaCode":"ABCDE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("密码已重置，请使用新密码登录"));

        verify(captchaService).verifyOrThrow("cid-1", "ABCDE");
        verify(passwordEncoder).encode("newpass123");
        ArgumentCaptor<Person> captor = ArgumentCaptor.forClass(Person.class);
        verify(personService).updateById(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals("encoded", captor.getValue().getPassword());
    }

    @Test
    void forgot_password_rejects_bad_captcha() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "验证码错误"))
                .when(captchaService).verifyOrThrow("bad", "wrong");

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"alice",
                                  "mail":"alice@example.com",
                                  "newPassword":"newpass123",
                                  "captchaId":"bad",
                                  "captchaCode":"wrong"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("验证码错误"));
    }

    @Test
    void message_list_company_owner_can_query_student_messages() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        when(messageService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/units/10/messages")
                        .param("studentId", "101")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isOk());
    }

    @Test
    void message_list_non_owner_company_forbidden() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生或企业/管理员可查看会话"))
                .when(accessGuardService).requireStudentRole(eq(PersonStyle.COMPANY), any());

        mockMvc.perform(get("/api/v1/units/10/messages")
                        .with(auth(301, PersonStyle.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void message_list_student_only_own() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        when(messageService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/units/10/messages")
                        .param("studentId", "999")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isOk());
    }

    @Test
    void message_create_company_requires_student_id() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);

        mockMvc.perform(post("/api/v1/units/10/messages")
                        .with(auth(300, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"hello\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void message_create_company_not_owner_forbidden() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "企业账号只能向所属单位发送消息"))
                .when(accessGuardService).requireUnitOwner(eq(PersonStyle.COMPANY), eq(301), eq(unit), any());

        mockMvc.perform(post("/api/v1/units/10/messages")
                        .with(auth(301, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"hello\",\"studentId\":101}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void message_create_student_ignores_passed_student_id() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doNothing().when(accessGuardService).requireStudentRole(eq(PersonStyle.STUDENT), any());
        doAnswer(inv -> {
            StudentUnitMessage m = inv.getArgument(0);
            m.setMessageId(1);
            return true;
        }).when(messageService).save(any(StudentUnitMessage.class));

        mockMvc.perform(post("/api/v1/units/10/messages")
                        .with(auth(101, PersonStyle.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"hello\",\"studentId\":999}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(101));

        ArgumentCaptor<StudentUnitMessage> captor = ArgumentCaptor.forClass(StudentUnitMessage.class);
        verify(messageService).save(captor.capture());
        StudentUnitMessage saved = captor.getValue();
        org.junit.jupiter.api.Assertions.assertEquals(101, saved.getStudentId());
    }

    @Test
    void message_create_non_student_non_company_forbidden() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生或企业可发送消息"))
                .when(accessGuardService).requireStudentRole(eq(PersonStyle.ADMIN), any());

        mockMvc.perform(post("/api/v1/units/10/messages")
                        .with(auth(1, PersonStyle.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"hello\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void message_conversations_requires_owner_or_admin() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员或单位所属企业可查看会话"))
                .when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(301), eq(unit), any());

        mockMvc.perform(get("/api/v1/units/10/conversations")
                        .with(auth(301, PersonStyle.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void message_conversations_support_pagination_headers() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doNothing().when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(300), eq(unit), any());

        StudentUnitMessage m1 = new StudentUnitMessage();
        m1.setMessageId(1);
        m1.setStudentId(101);
        m1.setUnitId(10);
        m1.setFromRole(1);
        m1.setContent("a");
        m1.setIsRead(0);
        m1.setCreatedAt(LocalDateTime.now());

        StudentUnitMessage m2 = new StudentUnitMessage();
        m2.setMessageId(2);
        m2.setStudentId(102);
        m2.setUnitId(10);
        m2.setFromRole(1);
        m2.setContent("b");
        m2.setIsRead(0);
        m2.setCreatedAt(LocalDateTime.now().minusMinutes(1));
        when(messageService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of(m1, m2));

        Person p101 = new Person();
        p101.setPersonId(101);
        p101.setUsername("stu101");
        Person p102 = new Person();
        p102.setPersonId(102);
        p102.setUsername("stu102");
        when(personService.getById(101)).thenReturn(p101);
        when(personService.getById(102)).thenReturn(p102);

        mockMvc.perform(get("/api/v1/units/10/conversations")
                        .param("page", "1")
                        .param("size", "1")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Has-Next", "true"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void message_batch_read_requires_owner_or_admin() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员或单位所属企业可批量已读"))
                .when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(301), eq(unit), any());

        mockMvc.perform(patch("/api/v1/units/10/conversations/read-batch")
                        .with(auth(301, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentIds\":[101,102]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void message_batch_read_success_returns_no_content() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doNothing().when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(300), eq(unit), any());

        mockMvc.perform(patch("/api/v1/units/10/conversations/read-batch")
                        .with(auth(300, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentIds\":[101]}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delivery_create_student_only() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可投递简历"))
                .when(accessGuardService).requireStudentRole(eq(PersonStyle.COMPANY), any());

        mockMvc.perform(post("/api/v1/units/10/deliveries")
                        .with(auth(300, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileId\":1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void delivery_create_requires_own_resume_file() throws Exception {
        doNothing().when(accessGuardService).requireStudentRole(eq(PersonStyle.STUDENT), any());
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit(10, 300));
        when(filesService.getOne(any())).thenReturn(null);

        mockMvc.perform(post("/api/v1/units/10/deliveries")
                        .with(auth(101, PersonStyle.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileId\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void delivery_list_by_unit_requires_owner_or_admin() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员或企业所属账号可查看投递记录"))
                .when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(301), eq(unit), any());

        mockMvc.perform(get("/api/v1/units/10/deliveries")
                        .with(auth(301, PersonStyle.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void delivery_list_by_unit_rejects_invalid_status_filter() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doNothing().when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(300), eq(unit), any());

        mockMvc.perform(get("/api/v1/units/10/deliveries")
                        .param("status", "99")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void delivery_list_by_unit_support_pagination_headers() throws Exception {
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doNothing().when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(300), eq(unit), any());

        ResumeDelivery d1 = new ResumeDelivery();
        d1.setDeliveryId(1);
        d1.setStudentId(101);
        d1.setUnitId(10);
        d1.setFileId(1);
        d1.setStatus(0);
        d1.setCreatedAt(LocalDateTime.now());
        ResumeDelivery d2 = new ResumeDelivery();
        d2.setDeliveryId(2);
        d2.setStudentId(102);
        d2.setUnitId(10);
        d2.setFileId(2);
        d2.setStatus(0);
        d2.setCreatedAt(LocalDateTime.now().minusMinutes(1));
        when(resumeDeliveryService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of(d1, d2));

        Files f1 = new Files();
        f1.setFileId(1);
        f1.setFileName("r1.pdf");
        Files f2 = new Files();
        f2.setFileId(2);
        f2.setFileName("r2.pdf");
        when(filesService.getById(1)).thenReturn(f1);
        when(filesService.getById(2)).thenReturn(f2);

        Person p1 = new Person();
        p1.setPersonId(101);
        p1.setUsername("stu101");
        Person p2 = new Person();
        p2.setPersonId(102);
        p2.setUsername("stu102");
        when(personService.getById(101)).thenReturn(p1);
        when(personService.getById(102)).thenReturn(p2);

        mockMvc.perform(get("/api/v1/units/10/deliveries")
                        .param("page", "1")
                        .param("size", "1")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Has-Next", "true"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void delivery_download_not_found_when_record_missing() throws Exception {
        when(resumeDeliveryService.getById(1)).thenReturn(null);

        mockMvc.perform(get("/api/v1/deliveries/1/resume/download")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void delivery_download_requires_permission() throws Exception {
        ResumeDelivery d = new ResumeDelivery();
        d.setDeliveryId(1);
        d.setUnitId(10);
        d.setStudentId(101);
        d.setFileId(1);
        when(resumeDeliveryService.getById(1)).thenReturn(d);
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限下载该简历"))
                .when(accessGuardService).requireDeliveryAccess(eq(PersonStyle.COMPANY), eq(301), eq(d), eq(unit), any());

        mockMvc.perform(get("/api/v1/deliveries/1/resume/download")
                        .with(auth(301, PersonStyle.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void delivery_my_list_student_only() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可查看我的投递"))
                .when(accessGuardService).requireStudentRole(eq(PersonStyle.COMPANY), any());

        mockMvc.perform(get("/api/v1/deliveries/my")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void delivery_preview_blocks_path_traversal() throws Exception {
        ResumeDelivery d = new ResumeDelivery();
        d.setDeliveryId(1);
        d.setUnitId(10);
        d.setStudentId(101);
        d.setFileId(1);
        when(resumeDeliveryService.getById(1)).thenReturn(d);
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);

        Files f = new Files();
        f.setFileId(1);
        f.setPersonId(101);
        f.setFileName("resume.pdf");
        f.setFileUrl("../101/resume.pdf");
        when(filesService.getOne(any())).thenReturn(f);

        mockMvc.perform(get("/api/v1/deliveries/1/resume/preview")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void delivery_status_update_allows_valid_transition_for_owner_company() throws Exception {
        ResumeDelivery d = new ResumeDelivery();
        d.setDeliveryId(1);
        d.setUnitId(10);
        d.setStudentId(101);
        d.setFileId(1);
        d.setStatus(ResumeDeliveryStatus.DELIVERING);
        when(resumeDeliveryService.getById(1)).thenReturn(d);
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doNothing().when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(300), eq(unit), any());
        when(resumeDeliveryService.updateById(any())).thenReturn(true);

        mockMvc.perform(patch("/api/v1/deliveries/1/status")
                        .with(auth(300, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":1,\"remark\":\"已查看\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(1))
                .andExpect(jsonPath("$.statusName").value("已查看"));
    }

    @Test
    void delivery_status_update_rejects_invalid_transition() throws Exception {
        ResumeDelivery d = new ResumeDelivery();
        d.setDeliveryId(1);
        d.setUnitId(10);
        d.setStudentId(101);
        d.setFileId(1);
        d.setStatus(ResumeDeliveryStatus.DELIVERING);
        when(resumeDeliveryService.getById(1)).thenReturn(d);
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doNothing().when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(300), eq(unit), any());

        mockMvc.perform(patch("/api/v1/deliveries/1/status")
                        .with(auth(300, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":3,\"remark\":\"跳过面试\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void delivery_status_update_forbidden_for_non_owner_company() throws Exception {
        ResumeDelivery d = new ResumeDelivery();
        d.setDeliveryId(1);
        d.setUnitId(10);
        d.setStudentId(101);
        d.setFileId(1);
        d.setStatus(ResumeDeliveryStatus.DELIVERING);
        when(resumeDeliveryService.getById(1)).thenReturn(d);
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员或企业所属账号可更新投递状态"))
                .when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(301), eq(unit), any());

        mockMvc.perform(patch("/api/v1/deliveries/1/status")
                        .with(auth(301, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void delivery_status_history_requires_delivery_access() throws Exception {
        ResumeDelivery d = new ResumeDelivery();
        d.setDeliveryId(1);
        d.setUnitId(10);
        d.setStudentId(101);
        d.setFileId(1);
        when(resumeDeliveryService.getById(1)).thenReturn(d);
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限查看该投递状态历史"))
                .when(accessGuardService).requireDeliveryAccess(eq(PersonStyle.STUDENT), eq(102), eq(d), eq(unit), any());

        mockMvc.perform(get("/api/v1/deliveries/1/status-history")
                        .with(auth(102, PersonStyle.STUDENT)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void delivery_status_history_returns_records_for_owner_student() throws Exception {
        ResumeDelivery d = new ResumeDelivery();
        d.setDeliveryId(1);
        d.setUnitId(10);
        d.setStudentId(101);
        d.setFileId(1);
        when(resumeDeliveryService.getById(1)).thenReturn(d);
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doNothing().when(accessGuardService).requireDeliveryAccess(eq(PersonStyle.STUDENT), eq(101), eq(d), eq(unit), any());

        ResumeDeliveryStatusHistory h = new ResumeDeliveryStatusHistory();
        h.setHistoryId(1);
        h.setDeliveryId(1);
        h.setFromStatus(ResumeDeliveryStatus.DELIVERING);
        h.setToStatus(ResumeDeliveryStatus.VIEWED);
        h.setOperatorPersonId(300);
        h.setCreatedAt(LocalDateTime.now());
        when(historyService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of(h));

        Person operator = new Person();
        operator.setPersonId(300);
        operator.setUsername("company300");
        when(personService.getById(300)).thenReturn(operator);

        mockMvc.perform(get("/api/v1/deliveries/1/status-history")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].toStatus").value(1))
                .andExpect(jsonPath("$[0].toStatusName").value("已查看"));
    }

    @Test
    void interview_create_requires_owner_or_admin() throws Exception {
        ResumeDelivery d = new ResumeDelivery();
        d.setDeliveryId(1);
        d.setUnitId(10);
        d.setStudentId(101);
        when(resumeDeliveryService.getById(1)).thenReturn(d);
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员或企业所属账号可安排面试"))
                .when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(301), eq(unit), any());

        mockMvc.perform(post("/api/v1/deliveries/1/interviews")
                        .with(auth(301, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"interviewTime":"2026-03-20T10:00:00","location":"A栋301","note":"带简历"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void interview_create_success_for_owner_company() throws Exception {
        ResumeDelivery d = new ResumeDelivery();
        d.setDeliveryId(1);
        d.setUnitId(10);
        d.setStudentId(101);
        when(resumeDeliveryService.getById(1)).thenReturn(d);
        Unit unit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(unit);
        doNothing().when(accessGuardService).requireAdminOrUnitOwner(eq(PersonStyle.COMPANY), eq(300), eq(unit), any());
        doAnswer(inv -> {
            Interview i = inv.getArgument(0);
            i.setInterviewId(1);
            return true;
        }).when(interviewService).save(any(Interview.class));

        mockMvc.perform(post("/api/v1/deliveries/1/interviews")
                        .with(auth(300, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"interviewTime":"2026-03-20T10:00:00","location":"A栋301","note":"带简历"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.interviewId").value(1))
                .andExpect(jsonPath("$.statusName").value("待确认"));
    }

    @Test
    void interview_ack_only_student_owner() throws Exception {
        Interview i = new Interview();
        i.setInterviewId(1);
        i.setStudentId(101);
        i.setUnitId(10);
        i.setStatus(0);
        when(interviewService.getById(1)).thenReturn(i);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可确认面试安排"))
                .when(accessGuardService).requireStudentRole(eq(PersonStyle.COMPANY), any());

        mockMvc.perform(patch("/api/v1/interviews/1/ack")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void notification_unread_count_returns_data() throws Exception {
        when(notificationService.count(any())).thenReturn(3L);

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(3));
    }

    @Test
    void notification_mark_read_forbidden_for_other_user() throws Exception {
        Notification n = new Notification();
        n.setNotificationId(1);
        n.setPersonId(102);
        n.setIsRead(0);
        when(notificationService.getById(1)).thenReturn(n);

        mockMvc.perform(patch("/api/v1/notifications/1/read")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void operation_audit_list_requires_admin_role() throws Exception {
        mockMvc.perform(get("/api/v1/admin/audits")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void operation_audit_list_returns_paginated_records_for_admin() throws Exception {
        OperationAudit a1 = new OperationAudit();
        a1.setAuditId(1);
        a1.setOperatorPersonId(1);
        a1.setOperatorStyle(PersonStyle.ADMIN);
        a1.setAction("DELETE_UNIT");
        a1.setTargetType("Unit");
        a1.setTargetId(10);
        a1.setDetail("管理员删除单位");
        a1.setCreatedAt(LocalDateTime.now());
        OperationAudit a2 = new OperationAudit();
        a2.setAuditId(2);
        a2.setOperatorPersonId(1);
        a2.setOperatorStyle(PersonStyle.ADMIN);
        a2.setAction("DELETE_JOB");
        a2.setTargetType("JobPost");
        a2.setTargetId(20);
        a2.setDetail("管理员删除岗位");
        a2.setCreatedAt(LocalDateTime.now().minusMinutes(1));
        when(operationAuditService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of(a1, a2));

        Person operator = new Person();
        operator.setPersonId(1);
        operator.setUsername("admin1");
        when(personService.listByIds(any())).thenReturn(List.of(operator));

        mockMvc.perform(get("/api/v1/admin/audits")
                        .param("page", "1")
                        .param("size", "1")
                        .with(auth(1, PersonStyle.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.records.length()").value(1));
    }

    @Test
    void operation_audit_list_returns_empty_page_without_error() throws Exception {
        when(operationAuditService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/admin/audits")
                        .with(auth(1, PersonStyle.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.records.length()").value(0));

        verify(personService, never()).listByIds(any());
    }

    @Test
    void unit_list_supports_pagination_headers() throws Exception {
        Unit u1 = unit(10, 300);
        Unit u2 = unit(11, 301);
        when(unitService.list()).thenReturn(List.of(u1, u2));

        mockMvc.perform(get("/api/v1/units")
                        .param("page", "1")
                        .param("size", "1")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Has-Next", "true"))
                .andExpect(header().string("X-Page", "1"))
                .andExpect(header().string("X-Size", "1"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void student_list_supports_pagination_headers() throws Exception {
        Person s1 = new Person();
        s1.setPersonId(101);
        s1.setUsername("stu101");
        Person s2 = new Person();
        s2.setPersonId(102);
        s2.setUsername("stu102");
        when(personService.listByStyle(PersonStyle.STUDENT)).thenReturn(List.of(s1, s2));

        mockMvc.perform(get("/api/v1/students")
                        .param("page", "1")
                        .param("size", "1")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Has-Next", "true"))
                .andExpect(header().string("X-Page", "1"))
                .andExpect(header().string("X-Size", "1"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void job_list_supports_pagination_headers() throws Exception {
        when(jobPostService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(List.of(job(1, 10), job(2, 10)));
        when(unitService.getById(10)).thenReturn(unit(10, 300));

        mockMvc.perform(get("/api/v1/jobs")
                        .param("all", "true")
                        .param("page", "1")
                        .param("size", "1")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Has-Next", "true"))
                .andExpect(header().string("X-Page", "1"))
                .andExpect(header().string("X-Size", "1"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void job_my_jobs_company_supports_pagination_headers() throws Exception {
        doNothing().when(accessGuardService).requireCompanyOrAdmin(eq(PersonStyle.COMPANY), any());
        when(accessGuardService.requireOwnedUnit(eq(300), any())).thenReturn(unit(10, 300));
        when(jobPostService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(List.of(job(1, 10), job(2, 10)));

        mockMvc.perform(get("/api/v1/jobs/mine")
                        .param("page", "1")
                        .param("size", "1")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Has-Next", "true"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void job_my_jobs_admin_supports_pagination_headers() throws Exception {
        doNothing().when(accessGuardService).requireCompanyOrAdmin(eq(PersonStyle.ADMIN), any());
        when(jobPostService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(List.of(job(1, 10), job(2, 10)));
        when(unitService.getById(10)).thenReturn(unit(10, 300));

        mockMvc.perform(get("/api/v1/jobs/mine")
                        .param("page", "1")
                        .param("size", "1")
                        .with(auth(1, PersonStyle.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Has-Next", "true"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void job_my_jobs_requires_company_or_admin() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅企业或管理员可查看企业岗位"))
                .when(accessGuardService).requireCompanyOrAdmin(eq(PersonStyle.STUDENT), any());

        mockMvc.perform(get("/api/v1/jobs/mine")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void job_my_jobs_company_requires_owned_unit() throws Exception {
        doNothing().when(accessGuardService).requireCompanyOrAdmin(eq(PersonStyle.COMPANY), any());
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前企业账号未绑定单位信息"))
                .when(accessGuardService).requireOwnedUnit(eq(300), any());

        mockMvc.perform(get("/api/v1/jobs/mine")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void job_create_admin_requires_unit_id() throws Exception {
        doNothing().when(accessGuardService).requireCompanyOrAdmin(eq(PersonStyle.ADMIN), any());

        mockMvc.perform(post("/api/v1/jobs")
                        .with(auth(1, PersonStyle.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Java后端实习生",
                                  "status":1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void job_delete_company_cannot_delete_other_unit_job() throws Exception {
        JobPost job = new JobPost();
        job.setJobId(1);
        job.setUnitId(10);
        when(jobPostService.getById(1)).thenReturn(job);

        Unit owned = unit(20, 300);
        when(accessGuardService.requireOwnedUnit(eq(300), any())).thenReturn(owned);

        mockMvc.perform(delete("/api/v1/jobs/1")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void job_recommendations_student_only() throws Exception {
        mockMvc.perform(get("/api/v1/jobs/recommendations")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void job_recommendations_limit_is_clamped() throws Exception {
        when(recommendationEngineService.recommendForStudent(eq(101), eq(50))).thenReturn(List.of(
                new RecommendationEngineService.RecommendationResult(
                        job(1, 10),
                        unit(10, 300),
                        80,
                        60,
                        72,
                        12,
                        84,
                        List.of(new RecommendationEngineService.WeightedReason("离线向量匹配", 20))
                )
        ));

        mockMvc.perform(get("/api/v1/jobs/recommendations")
                        .param("limit", "999")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].job.jobId").value(1));
    }

    @Test
    void job_behavior_track_student_only() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可记录岗位行为"))
                .when(accessGuardService).requireStudentRole(eq(PersonStyle.COMPANY), any());

        mockMvc.perform(post("/api/v1/jobs/1/behavior")
                        .with(auth(300, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"behaviorType\":\"CLICK\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void job_recommendation_report_returns_data() throws Exception {
        doNothing().when(accessGuardService).requireStudentRole(eq(PersonStyle.STUDENT), any());
        when(jobBehaviorService.count(any())).thenReturn(10L, 3L, 1L);

        mockMvc.perform(get("/api/v1/jobs/recommendations/report")
                        .with(auth(101, PersonStyle.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exposures").value(10))
                .andExpect(jsonPath("$.clicks").value(3))
                .andExpect(jsonPath("$.delivers").value(1));
    }

    @Test
    void internship_log_create_student_only() throws Exception {
        mockMvc.perform(post("/api/v1/internship-logs")
                        .with(auth(300, PersonStyle.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "unitId":10,
                                  "logDate":"2026-03-20",
                                  "title":"日报",
                                  "content":"完成接口联调",
                                  "workHours":8
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void internship_log_create_success() throws Exception {
        Person student = new Person();
        student.setPersonId(101);
        student.setUsername("stu101");
        when(personService.getById(101)).thenReturn(student);
        Unit relatedUnit = unit(10, 300);
        when(accessGuardService.requireUnit(eq(10), any())).thenReturn(relatedUnit);
        when(unitService.getById(10)).thenReturn(relatedUnit);
        when(resumeDeliveryService.count(any())).thenReturn(1L);
        doAnswer(invocation -> {
            InternshipLog log = invocation.getArgument(0);
            log.setLogId(1);
            return true;
        }).when(internshipLogService).save(any(InternshipLog.class));

        mockMvc.perform(post("/api/v1/internship-logs")
                        .with(auth(101, PersonStyle.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "unitId":10,
                                  "logDate":"2026-03-20",
                                  "title":"第一周总结",
                                  "content":"完成环境熟悉与接口联调",
                                  "workHours":8
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.logId").value(1))
                .andExpect(jsonPath("$.studentId").value(101))
                .andExpect(jsonPath("$.unitId").value(10))
                .andExpect(jsonPath("$.title").value("第一周总结"));
    }

    @Test
    void internship_log_list_company_sees_owned_unit_logs() throws Exception {
        Unit owned = unit(10, 300);
        when(accessGuardService.requireOwnedUnit(eq(300), any())).thenReturn(owned);

        InternshipLog log = new InternshipLog();
        log.setLogId(5);
        log.setStudentId(101);
        log.setUnitId(10);
        log.setLogDate(java.time.LocalDate.of(2026, 3, 20));
        log.setTitle("阶段进展");
        log.setContent("完成基础模块联调");
        log.setWorkHours(8);
        log.setCreatedAt(LocalDateTime.now());
        log.setUpdatedAt(LocalDateTime.now());
        when(internshipLogService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of(log));

        Person student = new Person();
        student.setPersonId(101);
        student.setUsername("stu101");
        when(personService.getById(101)).thenReturn(student);
        when(unitService.getById(10)).thenReturn(owned);

        mockMvc.perform(get("/api/v1/internship-logs")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].logId").value(5))
                .andExpect(jsonPath("$[0].unitId").value(10))
                .andExpect(jsonPath("$[0].studentName").value("stu101"));
    }

    @Test
    void job_delete_should_logically_offline_instead_of_remove() throws Exception {
        JobPost existing = job(7, 10);
        when(jobPostService.getById(7)).thenReturn(existing);
        when(accessGuardService.requireOwnedUnit(eq(300), any())).thenReturn(unit(10, 300));
        when(jobPostService.updateById(any(JobPost.class))).thenReturn(true);

        mockMvc.perform(delete("/api/v1/jobs/7")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<JobPost> captor = ArgumentCaptor.forClass(JobPost.class);
        verify(jobPostService).updateById(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(0, captor.getValue().getStatus());
        verify(jobPostService, never()).removeById(any(Integer.class));
    }

    @Test
    void job_sync_returns_incremental_changes_for_company() throws Exception {
        Unit owned = unit(10, 300);
        when(accessGuardService.requireOwnedUnit(eq(300), any())).thenReturn(owned);
        JobPost existing = job(9, 10);
        existing.setUpdatedAt(LocalDateTime.of(2026, 3, 26, 10, 30));
        existing.setValidUntil(LocalDateTime.of(2026, 4, 1, 0, 0));
        when(jobPostService.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of(existing));
        when(unitService.getById(10)).thenReturn(owned);

        mockMvc.perform(get("/api/v1/jobs/sync")
                        .param("updatedSince", "2026-03-26T00:00:00")
                        .with(auth(300, PersonStyle.COMPANY)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.items[0].jobId").value(9))
                .andExpect(jsonPath("$.items[0].unitId").value(10))
                .andExpect(jsonPath("$.items[0].unitName").value("示例企业"))
                .andExpect(jsonPath("$.items[0].status").value(1))
                .andExpect(jsonPath("$.items[0].validUntil").value("2026-04-01T00:00:00"));
    }

    private Unit unit(Integer unitId, Integer ownerPersonId) {
        Unit unit = new Unit();
        unit.setUnitId(unitId);
        unit.setOwnerPersonId(ownerPersonId);
        unit.setUnitType("互联网");
        unit.setUnitName("示例企业");
        return unit;
    }

    private JobPost job(Integer jobId, Integer unitId) {
        JobPost job = new JobPost();
        job.setJobId(jobId);
        job.setUnitId(unitId);
        job.setStatus(1);
        job.setTitle("Java实习生");
        job.setCreatedAt(LocalDateTime.now());
        job.setUpdatedAt(LocalDateTime.now());
        return job;
    }

    private RequestPostProcessor auth(Integer personId, Integer style) {
        Person p = new Person();
        p.setPersonId(personId);
        p.setStyle(style);
        p.setUsername("u" + personId);
        p.setPassword("pwd");
        PersonPrincipal principal = new PersonPrincipal(p);
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities()
        );
        return SecurityMockMvcRequestPostProcessors.authentication(authentication);
    }
}
