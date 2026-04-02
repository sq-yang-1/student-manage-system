package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {

    private final PersonService personService;
    private final StuInfoService stuInfoService;
    private final UnitService unitService;
    private final FilesService filesService;
    private final StudentUnitMessageService messageService;
    private final AccountService accountService;
    private final OperationAuditService operationAuditService;
    private final PasswordEncoder passwordEncoder;

    public ProfileController(
            PersonService personService,
            StuInfoService stuInfoService,
            UnitService unitService,
            FilesService filesService,
            StudentUnitMessageService messageService,
            AccountService accountService,
            OperationAuditService operationAuditService,
            PasswordEncoder passwordEncoder
    ) {
        this.personService = personService;
        this.stuInfoService = stuInfoService;
        this.unitService = unitService;
        this.filesService = filesService;
        this.messageService = messageService;
        this.accountService = accountService;
        this.operationAuditService = operationAuditService;
        this.passwordEncoder = passwordEncoder;
    }

    public record ProfileResponse(
            Integer personId,
            String username,
            String mail,
            Integer style,
            StuInfo stuInfo,
            Unit unit,
            long resumeCount,
            long messageCount
    ) {
    }

    public record UpdateProfileRequest(
            @Email(message = "邮箱格式不正确")
            @Size(max = 128, message = "邮箱长度不能超过128")
            String mail,

            @Size(min = 6, max = 32, message = "新密码长度需在6~32之间")
            String newPassword,

            String currentPassword
    ) {
    }

    @GetMapping("/me")
    public ProfileResponse me(@AuthenticationPrincipal PersonPrincipal principal) {
        Person p = personService.getById(principal.getPerson().getPersonId());
        Integer personId = p.getPersonId();

        StuInfo stuInfo = stuInfoService.getById(personId);

        // 企业信息：通过 Unit.OwnerPersonID 精确关联
        Unit unit = unitService.getOne(
                new LambdaQueryWrapper<Unit>()
                        .eq(Unit::getOwnerPersonId, personId)
                        .last("LIMIT 1")
        );

        long resumeCount = filesService.count(
                new LambdaQueryWrapper<Files>().eq(Files::getPersonId, personId)
        );

        long messageCount;
        if (unit != null) {
            // 企业：统计该单位下所有留言
            messageCount = messageService.count(
                    new LambdaQueryWrapper<StudentUnitMessage>().eq(StudentUnitMessage::getUnitId, unit.getUnitId())
            );
        } else {
            // 学生：统计自己发出的留言
            messageCount = messageService.count(
                    new LambdaQueryWrapper<StudentUnitMessage>().eq(StudentUnitMessage::getStudentId, personId)
            );
        }

        return new ProfileResponse(
                p.getPersonId(),
                p.getUsername(),
                p.getMail(),
                p.getStyle(),
                stuInfo,
                unit,
                resumeCount,
                messageCount
        );
    }

    @PatchMapping("/me")
    public ProfileResponse updateMe(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest req
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        Person p = personService.getById(personId);
        if (p == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        }

        p.setMail(req.mail());

        boolean wantsPasswordUpdate = StringUtils.hasText(req.newPassword()) || StringUtils.hasText(req.currentPassword());
        if (wantsPasswordUpdate) {
            if (!StringUtils.hasText(req.currentPassword()) || !StringUtils.hasText(req.newPassword())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "修改密码时必须同时填写当前密码和新密码");
            }
            if (!passwordEncoder.matches(req.currentPassword(), p.getPassword())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前密码不正确");
            }
            p.setPassword(passwordEncoder.encode(req.newPassword()));
        }

        personService.updateById(p);
        operationAuditService.record(personId, style, "UPDATE_PROFILE", "Person", personId, wantsPasswordUpdate ? "用户更新邮箱并修改密码" : "用户更新邮箱");
        return me(principal);
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMyAccount(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        accountService.deleteUserByPersonId(personId);
        operationAuditService.record(personId, style, "DELETE_SELF", "Person", personId, "用户主动注销账号");
    }
}
