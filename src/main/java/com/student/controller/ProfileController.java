package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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

    public ProfileController(
            PersonService personService,
            StuInfoService stuInfoService,
            UnitService unitService,
            FilesService filesService,
            StudentUnitMessageService messageService,
            AccountService accountService,
            OperationAuditService operationAuditService
    ) {
        this.personService = personService;
        this.stuInfoService = stuInfoService;
        this.unitService = unitService;
        this.filesService = filesService;
        this.messageService = messageService;
        this.accountService = accountService;
        this.operationAuditService = operationAuditService;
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
                p.getName(),
                p.getMail(),
                p.getStyle(),
                stuInfo,
                unit,
                resumeCount,
                messageCount
        );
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
