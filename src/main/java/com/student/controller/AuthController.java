package com.student.controller;

import com.student.entity.Person;
import com.student.entity.PersonStyle;
import com.student.entity.StuInfo;
import com.student.entity.Unit;
import com.student.security.JwtService;
import com.student.security.PersonPrincipal;
import com.student.security.PersonPrincipalFactory;
import com.student.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final PersonService personService;
    private final StuInfoService stuInfoService;
    private final UnitService unitService;
    private final GetJobInfoService getJobInfoService;
    private final CaptchaService captchaService;
    private final PasswordEncoder passwordEncoder;
    private final PersonPrincipalFactory principalFactory;
    private final PersonRoleAssignmentService roleAssignmentService;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            PersonService personService,
            StuInfoService stuInfoService,
            UnitService unitService,
            GetJobInfoService getJobInfoService,
            CaptchaService captchaService,
            PasswordEncoder passwordEncoder,
            PersonPrincipalFactory principalFactory,
            PersonRoleAssignmentService roleAssignmentService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.personService = personService;
        this.stuInfoService = stuInfoService;
        this.unitService = unitService;
        this.getJobInfoService = getJobInfoService;
        this.captchaService = captchaService;
        this.passwordEncoder = passwordEncoder;
        this.principalFactory = principalFactory;
        this.roleAssignmentService = roleAssignmentService;
    }

    public record LoginRequest(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password,
            @NotBlank(message = "验证码ID不能为空") String captchaId,
            @NotBlank(message = "验证码不能为空") String captchaCode
    ) {
    }

    public record LoginResponse(
            String token,
            String tokenType,
            Integer personId,
            String username,
            Integer style,
            java.util.List<Integer> roles
    ) {
    }

    public record SwitchRoleRequest(
            @NotNull(message = "角色不能为空")
            Integer style
    ) {
    }

    public record RegisterRequest(
            @NotBlank(message = "用户名不能为空")
            @Size(max = 11, message = "用户名长度不能超过11")
            String username,

            @NotBlank(message = "密码不能为空")
            @Size(min = 6, max = 32, message = "密码长度需在6~32之间")
            String password,

            @Email(message = "邮箱格式不正确")
            @Size(max = 32, message = "邮箱长度不能超过32")
            String mail,

            @NotBlank(message = "姓名不能为空")
            @Size(max = 11, message = "姓名长度不能超过11")
            String name,

            @Size(max = 11, message = "性别长度不能超过11")
            String sex,

            @NotBlank(message = "学号不能为空")
            @Size(max = 32, message = "学号长度不能超过32")
            String no,

            @Size(max = 11, message = "班级长度不能超过11")
            String className,

            @Size(max = 11, message = "年级长度不能超过11")
            String grade,

            @Size(max = 32, message = "学院长度不能超过32")
            String col,

            @Size(max = 11, message = "教师长度不能超过11")
            String teacher,

            @Min(value = 1, message = "学生注册用户类型固定为1")
            @Max(value = 1, message = "学生注册用户类型固定为1")
            Integer style,

            @NotBlank(message = "验证码ID不能为空")
            String captchaId,

            @NotBlank(message = "验证码不能为空")
            String captchaCode
    ) {
    }

    public record RegisterResponse(
            Integer personId,
            String username,
            String name
    ) {
    }

    public record CompanyRegisterRequest(
            @NotBlank(message = "用户名不能为空")
            @Size(max = 11, message = "用户名长度不能超过11")
            String username,

            @NotBlank(message = "密码不能为空")
            @Size(min = 6, max = 32, message = "密码长度需在6~32之间")
            String password,

            @Email(message = "邮箱格式不正确")
            @Size(max = 64, message = "邮箱长度不能超过64")
            String mail,

            @NotBlank(message = "单位名称不能为空")
            @Size(max = 64, message = "单位名称长度不能超过64")
            String unitName,

            @Size(max = 32, message = "单位类型长度不能超过32")
            String unitType,

            @Size(max = 32, message = "联系人长度不能超过32")
            String contactPerson,

            @Size(max = 32, message = "联系电话长度不能超过32")
            String phone,

            @Size(max = 255, message = "地址长度不能超过255")
            String address,

            @Size(max = 32, message = "城市长度不能超过32")
            String city,

            @Size(max = 32, message = "省份长度不能超过32")
            String province,

            @Size(max = 128, message = "官网长度不能超过128")
            String website,

            String description,

            @NotBlank(message = "验证码ID不能为空")
            String captchaId,

            @NotBlank(message = "验证码不能为空")
            String captchaCode
    ) {
    }

    public record CompanyRegisterResponse(
            Integer personId,
            String username,
            Integer unitId,
            String unitName
    ) {
    }

    public record CaptchaResponse(
            String captchaId,
            String imageData,
            Integer expiresInSeconds
    ) {
    }

    public record ForgotPasswordRequest(
            @NotBlank(message = "用户名不能为空")
            String username,

            @NotBlank(message = "邮箱不能为空")
            @Email(message = "邮箱格式不正确")
            String mail,

            @NotBlank(message = "新密码不能为空")
            @Size(min = 6, max = 32, message = "新密码长度需在6~32之间")
            String newPassword,

            @NotBlank(message = "验证码ID不能为空")
            String captchaId,

            @NotBlank(message = "验证码不能为空")
            String captchaCode
    ) {
    }

    public record MessageResponse(String message) {
    }

    @GetMapping("/captcha")
    public CaptchaResponse captcha() {
        CaptchaService.CaptchaChallenge challenge = captchaService.generateChallenge();
        return new CaptchaResponse(
                challenge.captchaId(),
                challenge.imageData(),
                challenge.expiresInSeconds()
        );
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        captchaService.verifyOrThrow(req.captchaId(), req.captchaCode());
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.username(), req.password())
            );
            PersonPrincipal principal = (PersonPrincipal) auth.getPrincipal();
            return toLoginResponse(principal);
        } catch (BadCredentialsException ex) {
            throw new UnauthorizedException();
        }
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RegisterResponse register(@Valid @RequestBody RegisterRequest req) {
        captchaService.verifyOrThrow(req.captchaId(), req.captchaCode());
        if (personService.existsByUsername(req.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }

        Person p = new Person();
        p.setUsername(req.username());
        p.setPassword(passwordEncoder.encode(req.password()));
        p.setMail(req.mail());
        p.setStyle(PersonStyle.STUDENT);
        personService.save(p);
        roleAssignmentService.replaceAssignments(p.getPersonId(), PersonStyle.STUDENT, java.util.List.of());

        StuInfo info = new StuInfo();
        info.setPersonId(p.getPersonId());
        info.setName(req.name());
        info.setSex(req.sex());
        info.setNo(req.no());
        info.setClassName(req.className());
        info.setGrade(req.grade());
        info.setCol(req.col());
        info.setTeacher(req.teacher());
        stuInfoService.save(info);
        getJobInfoService.ensureStudentProfile(p.getPersonId(), req.name(), req.mail(), req.sex());

        return new RegisterResponse(p.getPersonId(), req.username(), req.name());
    }

    @PostMapping("/register/company")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CompanyRegisterResponse registerCompany(@Valid @RequestBody CompanyRegisterRequest req) {
        captchaService.verifyOrThrow(req.captchaId(), req.captchaCode());
        if (personService.existsByUsername(req.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }
        if (unitService.existsByUnitName(req.unitName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "单位名称已存在");
        }

        Person p = new Person();
        p.setUsername(req.username());
        p.setPassword(passwordEncoder.encode(req.password()));
        p.setMail(req.mail());
        p.setStyle(PersonStyle.COMPANY);
        personService.save(p);
        roleAssignmentService.replaceAssignments(p.getPersonId(), PersonStyle.COMPANY, java.util.List.of());

        Unit unit = new Unit();
        unit.setUnitName(req.unitName());
        unit.setUnitType(req.unitType());
        unit.setContactPerson(req.contactPerson());
        unit.setPhone(req.phone());
        unit.setEmail(req.mail());
        unit.setOwnerPersonId(p.getPersonId());
        unit.setAddress(req.address());
        unit.setCity(req.city());
        unit.setProvince(req.province());
        unit.setWebsite(req.website());
        unit.setDescription(req.description());
        unit.setStatus(1);
        unitService.save(unit);

        return new CompanyRegisterResponse(p.getPersonId(), req.username(), unit.getUnitId(), unit.getUnitName());
    }

    @PostMapping("/forgot-password")
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        captchaService.verifyOrThrow(req.captchaId(), req.captchaCode());

        Person person = personService.getOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Person>()
                        .eq(Person::getUsername, req.username())
                        .last("LIMIT 1")
        );
        if (person == null || person.getMail() == null || !person.getMail().equalsIgnoreCase(req.mail().trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名与邮箱不匹配");
        }

        person.setPassword(passwordEncoder.encode(req.newPassword()));
        personService.updateById(person);
        return new MessageResponse("密码已重置，请使用新密码登录");
    }

    @GetMapping("/me")
    public LoginResponse me(@AuthenticationPrincipal PersonPrincipal principal) {
        Person current = personService.getById(principal.getPerson().getPersonId());
        if (current == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户不存在");
        }
        return toLoginResponse(principalFactory.create(current, principal.getActiveRole()));
    }

    @PostMapping("/switch-role")
    public LoginResponse switchRole(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody SwitchRoleRequest req
    ) {
        Person current = personService.getById(principal.getPerson().getPersonId());
        if (current == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户不存在");
        }
        PersonPrincipal switched = principalFactory.create(current, req.style());
        if (!switched.getAssignedRoles().contains(req.style())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前账号未分配该角色");
        }
        return toLoginResponse(switched);
    }

    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public static class UnauthorizedException extends RuntimeException {
    }

    private LoginResponse toLoginResponse(PersonPrincipal principal) {
        String token = jwtService.generateToken(principal);
        return new LoginResponse(
                token,
                "Bearer",
                principal.getPerson().getPersonId(),
                principal.getPerson().getUsername(),
                principal.getActiveRole(),
                principal.getAssignedRoles()
        );
    }
}
