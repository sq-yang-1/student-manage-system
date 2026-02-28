package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.Files;
import com.student.entity.Person;
import com.student.entity.StuInfo;
import com.student.entity.StudentUnitMessage;
import com.student.entity.Unit;
import com.student.security.PersonPrincipal;
import com.student.service.FilesService;
import com.student.service.PersonService;
import com.student.service.StuInfoService;
import com.student.service.StudentUnitMessageService;
import com.student.service.UnitService;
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

    public ProfileController(
            PersonService personService,
            StuInfoService stuInfoService,
            UnitService unitService,
            FilesService filesService,
            StudentUnitMessageService messageService,
            AccountService accountService
    ) {
        this.personService = personService;
        this.stuInfoService = stuInfoService;
        this.unitService = unitService;
        this.filesService = filesService;
        this.messageService = messageService;
        this.accountService = accountService;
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

        // 企业信息：通过邮箱粗略关联
        Unit unit = null;
        if (p.getMail() != null) {
            unit = unitService.getOne(
                    new LambdaQueryWrapper<Unit>()
                            .eq(Unit::getEmail, p.getMail())
                            .last("LIMIT 1")
            );
        }

        long resumeCount = filesService.count(
                new LambdaQueryWrapper<Files>().eq(Files::getPersonId, String.valueOf(personId))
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
        accountService.deleteUserByPersonId(principal.getPerson().getPersonId());
    }
}

