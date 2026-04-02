package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.GetJobInfo;
import com.student.entity.Person;
import com.student.entity.PersonStyle;
import com.student.entity.StuInfo;
import com.student.security.AclPermission;
import com.student.security.AclTarget;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/users")
public class PersonAdminController {

    private final PersonService personService;
    private final StuInfoService stuInfoService;
    private final PasswordEncoder passwordEncoder;
    private final AccountService accountService;
    private final GetJobInfoService getJobInfoService;
    private final OperationAuditService operationAuditService;
    private final PersonRoleAssignmentService roleAssignmentService;
    private final AclService aclService;

    public PersonAdminController(
            PersonService personService,
            StuInfoService stuInfoService,
            PasswordEncoder passwordEncoder,
            AccountService accountService,
            GetJobInfoService getJobInfoService,
            OperationAuditService operationAuditService,
            PersonRoleAssignmentService roleAssignmentService,
            AclService aclService
    ) {
        this.personService = personService;
        this.stuInfoService = stuInfoService;
        this.passwordEncoder = passwordEncoder;
        this.accountService = accountService;
        this.getJobInfoService = getJobInfoService;
        this.operationAuditService = operationAuditService;
        this.roleAssignmentService = roleAssignmentService;
        this.aclService = aclService;
    }

    public record CreateUserRequest(
            @NotBlank(message = "用户名不能为空")
            @Size(max = 11, message = "用户名长度不能超过11")
            String username,

            @NotBlank(message = "密码不能为空")
            @Size(min = 6, max = 32, message = "密码长度需在6~32之间")
            String password,

            @Email(message = "邮箱格式不正确")
            @Size(max = 32, message = "邮箱长度不能超过32")
            String mail,

            @Min(value = 1, message = "用户类型只能为1~4")
            @Max(value = 4, message = "用户类型只能为1~4")
            Integer style,

            List<Integer> extraRoles
    ) {
    }

    public record UserResponse(
            Integer personId,
            String username,
            String mail,
            Integer style,
            String studentNo,
            List<Integer> roles
    ) {
        public static UserResponse from(Person p, StuInfo stuInfo, List<Integer> roles) {
            return new UserResponse(
                    p.getPersonId(),
                    p.getUsername(),
                    p.getMail(),
                    p.getStyle(),
                    stuInfo == null ? null : stuInfo.getNo(),
                    roles
            );
        }
    }

    public record UpdateUserRequest(
            @NotBlank(message = "用户名不能为空")
            @Size(max = 11, message = "用户名长度不能超过11")
            String username,

            @Email(message = "邮箱格式不正确")
            @Size(max = 32, message = "邮箱长度不能超过32")
            String mail,

            @Min(value = 1, message = "用户类型只能为1~4")
            @Max(value = 4, message = "用户类型只能为1~4")
            Integer style,

            @Size(min = 6, max = 32, message = "密码长度需在6~32之间")
            String password,

            List<Integer> extraRoles
    ) {
    }

    public record UserArchiveResponse(
            UserResponse user,
            StuInfo stuInfo,
            GetJobInfo jobInfo
    ) {
    }

    public record UpdateArchiveRequest(
            @Size(max = 64, message = "姓名长度不能超过64") String realName,
            @Size(max = 16, message = "性别长度不能超过16") String sex,
            @Size(max = 64, message = "学号长度不能超过64") String studentNo,
            @Size(max = 64, message = "班级长度不能超过64") String className,
            @Size(max = 32, message = "年级长度不能超过32") String grade,
            @Size(max = 64, message = "学院长度不能超过64") String col,
            @Size(max = 64, message = "指导教师长度不能超过64") String teacher,
            @Size(max = 128, message = "邮箱长度不能超过128") String email,
            @Size(max = 32, message = "电话长度不能超过32") String phone,
            @Size(max = 255, message = "地址长度不能超过255") String address,
            @Size(max = 64, message = "邮编长度不能超过64") String addrNum,
            @Size(max = 64, message = "学历长度不能超过64") String education,
            @Size(max = 255, message = "优势长度不能超过255") String strong,
            @Size(max = 2000, message = "经历长度不能超过2000") String experience,
            @Size(max = 1000, message = "介绍长度不能超过1000") String introduction,
            @Size(max = 64, message = "类型长度不能超过64") String type,
            @Size(max = 128, message = "期望岗位长度不能超过128") String workPosition,
            @Size(max = 64, message = "期望城市长度不能超过64") String workCity,
            @Size(max = 64, message = "期望薪资长度不能超过64") String wage,
            @Size(max = 1000, message = "其他说明长度不能超过1000") String other
    ) {
    }

    @GetMapping
    public Map<String, Object> listUsers(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer style,
            @RequestParam(required = false) String studentNo) {
        aclService.requirePermission(principal, AclTarget.USER_ADMIN, AclPermission.READ, "无权限查看用户列表");
        Map<String, Object> result = personService.pageUsers(page, size, keyword, style, studentNo);
        @SuppressWarnings("unchecked")
        java.util.List<Person> users = (java.util.List<Person>) result.get("users");
        result.put("users", users.stream()
                .map(user -> UserResponse.from(
                        user,
                        stuInfoService.getById(user.getPersonId()),
                        List.copyOf(roleAssignmentService.listRoleCodes(user.getPersonId(), user.getStyle()))
                ))
                .toList());
        return result;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserResponse createUser(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody CreateUserRequest req
    ) {
        aclService.requirePermission(principal, AclTarget.USER_ADMIN, AclPermission.CREATE, "无权限创建用户");
        if (req.style() != null && req.style() == PersonStyle.COMPANY) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "企业账号请通过企业注册流程创建，以便同步绑定单位信息");
        }
        if (personService.existsByUsername(req.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }

        Person p = new Person();
        p.setUsername(req.username());
        p.setPassword(passwordEncoder.encode(req.password()));
        p.setMail(req.mail());
        p.setStyle(req.style() == null ? PersonStyle.STUDENT : req.style());
        roleAssignmentService.normalizeRequestedRoles(p.getStyle(), req.extraRoles());

        personService.save(p);
        roleAssignmentService.replaceAssignments(p.getPersonId(), p.getStyle(), req.extraRoles());
        if (p.getStyle() != null && p.getStyle() == PersonStyle.STUDENT) {
            getJobInfoService.ensureStudentProfile(p.getPersonId(), p.getUsername(), p.getMail(), null);
        }
        operationAuditService.record(
                principal.getPerson().getPersonId(),
                principal.getPerson().getStyle(),
                "CREATE_USER",
                "Person",
                p.getPersonId(),
                "管理员创建用户"
        );
        return UserResponse.from(
                p,
                stuInfoService.getById(p.getPersonId()),
                List.copyOf(roleAssignmentService.listRoleCodes(p.getPersonId(), p.getStyle()))
        );
    }

    @PatchMapping("/{personId}")
    @Transactional
    public UserResponse updateUser(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable Integer personId,
            @Valid @RequestBody UpdateUserRequest req
    ) {
        aclService.requirePermission(principal, AclTarget.USER_ADMIN, AclPermission.UPDATE, "无权限更新用户");
        Person existing = personService.getById(personId);
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        if (!existing.getUsername().equals(req.username()) && personService.existsByUsername(req.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }

        Integer newStyle = req.style() == null ? existing.getStyle() : req.style();
        Integer oldStyle = existing.getStyle();
        boolean currentCompany = oldStyle != null && oldStyle == PersonStyle.COMPANY;
        boolean targetCompany = newStyle != null && newStyle == PersonStyle.COMPANY;
        if (currentCompany || targetCompany) {
            if (oldStyle == null || !oldStyle.equals(newStyle)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "企业账号涉及单位绑定，暂不支持在此直接改角色");
            }
        }

        existing.setUsername(req.username());
        existing.setMail(req.mail());
        existing.setStyle(newStyle);
        roleAssignmentService.normalizeRequestedRoles(existing.getStyle(), req.extraRoles());
        if (req.password() != null && !req.password().isBlank()) {
            existing.setPassword(passwordEncoder.encode(req.password()));
        }
        personService.updateById(existing);
        roleAssignmentService.replaceAssignments(existing.getPersonId(), existing.getStyle(), req.extraRoles());

        if (existing.getStyle() != null && existing.getStyle() == PersonStyle.STUDENT) {
            getJobInfoService.ensureStudentProfile(existing.getPersonId(), existing.getUsername(), existing.getMail(), null);
        }

        operationAuditService.record(
                principal.getPerson().getPersonId(),
                principal.getPerson().getStyle(),
                "UPDATE_USER",
                "Person",
                personId,
                "管理员更新用户信息"
        );
        return UserResponse.from(
                existing,
                stuInfoService.getById(existing.getPersonId()),
                List.copyOf(roleAssignmentService.listRoleCodes(existing.getPersonId(), existing.getStyle()))
        );
    }

    @DeleteMapping("/{personId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@AuthenticationPrincipal PersonPrincipal principal, @PathVariable Integer personId) {
        aclService.requirePermission(principal, AclTarget.USER_ADMIN, AclPermission.DELETE, "无权限删除用户");
        accountService.deleteUserByPersonId(personId);
        operationAuditService.record(
                principal.getPerson().getPersonId(),
                principal.getPerson().getStyle(),
                "DELETE_USER",
                "Person",
                personId,
                "管理员删除用户"
        );
    }

    @GetMapping("/{personId}/archive")
    public UserArchiveResponse archive(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable Integer personId
    ) {
        aclService.requirePermission(principal, AclTarget.STUDENT_ARCHIVE, AclPermission.READ, "无权限查看学生档案");
        Person person = requirePerson(personId);
        return new UserArchiveResponse(
                UserResponse.from(
                        person,
                        stuInfoService.getById(personId),
                        List.copyOf(roleAssignmentService.listRoleCodes(personId, person.getStyle()))
                ),
                stuInfoService.getById(personId),
                getJobInfoService.getOne(new LambdaQueryWrapper<GetJobInfo>()
                        .eq(GetJobInfo::getPersonId, personId)
                        .last("LIMIT 1"))
        );
    }

    @PatchMapping("/{personId}/archive")
    public UserArchiveResponse updateArchive(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable Integer personId,
            @Valid @RequestBody UpdateArchiveRequest req
    ) {
        aclService.requirePermission(principal, AclTarget.STUDENT_ARCHIVE, AclPermission.UPDATE, "无权限维护学生档案");
        Person person = requirePerson(personId);

        StuInfo stuInfo = stuInfoService.getById(personId);
        if (stuInfo == null) {
            stuInfo = new StuInfo();
            stuInfo.setPersonId(personId);
        }
        stuInfo.setName(req.realName());
        stuInfo.setSex(req.sex());
        stuInfo.setNo(req.studentNo());
        stuInfo.setClassName(req.className());
        stuInfo.setGrade(req.grade());
        stuInfo.setCol(req.col());
        stuInfo.setTeacher(req.teacher());
        if (stuInfoService.getById(personId) == null) {
            stuInfoService.save(stuInfo);
        } else {
            stuInfoService.updateById(stuInfo);
        }

        GetJobInfo jobInfo = getJobInfoService.getOne(new LambdaQueryWrapper<GetJobInfo>()
                .eq(GetJobInfo::getPersonId, personId)
                .last("LIMIT 1"));
        if (jobInfo == null) {
            jobInfo = new GetJobInfo();
            jobInfo.setPersonId(personId);
        }
        jobInfo.setName(req.realName());
        jobInfo.setSex(req.sex());
        jobInfo.setEmail(req.email());
        jobInfo.setPhone(req.phone());
        jobInfo.setAddress(req.address());
        jobInfo.setAddrNum(req.addrNum());
        jobInfo.setEducation(req.education());
        jobInfo.setStrong(req.strong());
        jobInfo.setExperience(req.experience());
        jobInfo.setIntroduction(req.introduction());
        jobInfo.setType(req.type());
        jobInfo.setWorkPosition(req.workPosition());
        jobInfo.setWorkCity(req.workCity());
        jobInfo.setWage(req.wage());
        jobInfo.setOther(req.other());
        if (jobInfo.getGetJobInfoId() == null) {
            getJobInfoService.save(jobInfo);
        } else {
            getJobInfoService.updateById(jobInfo);
        }

        operationAuditService.record(
                principal.getPerson().getPersonId(),
                principal.getPerson().getStyle(),
                "UPDATE_STUDENT_ARCHIVE",
                "Person",
                personId,
                "维护学生档案"
        );
        return archive(principal, personId);
    }

    private Person requirePerson(Integer personId) {
        Person person = personService.getById(personId);
        if (person == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        return person;
    }
}
