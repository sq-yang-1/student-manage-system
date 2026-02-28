package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.Files;
import com.student.entity.Person;
import com.student.entity.StudentUnitMessage;
import com.student.entity.Unit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final PersonService personService;
    private final StuInfoService stuInfoService;
    private final UnitService unitService;
    private final FilesService filesService;
    private final StudentUnitMessageService messageService;

    public AccountService(
            PersonService personService,
            StuInfoService stuInfoService,
            UnitService unitService,
            FilesService filesService,
            StudentUnitMessageService messageService
    ) {
        this.personService = personService;
        this.stuInfoService = stuInfoService;
        this.unitService = unitService;
        this.filesService = filesService;
        this.messageService = messageService;
    }

    /**
     * 删除账号（学生或企业），并清理关联数据。
     */
    @Transactional
    public void deleteUserByPersonId(Integer personId) {
        Person p = personService.getById(personId);
        if (p == null) {
            return;
        }

        // 1. 删除学生关联信息
        stuInfoService.removeById(personId);

        filesService.remove(
                new LambdaQueryWrapper<Files>().eq(Files::getPersonId, String.valueOf(personId))
        );

        messageService.remove(
                new LambdaQueryWrapper<StudentUnitMessage>().eq(StudentUnitMessage::getStudentId, personId)
        );

        // 2. 如果是企业账号（通过邮箱与 Unit.Email 关联），删除单位及其留言
        if (p.getMail() != null) {
            Unit unit = unitService.getOne(
                    new LambdaQueryWrapper<Unit>()
                            .eq(Unit::getEmail, p.getMail())
                            .last("LIMIT 1")
            );
            if (unit != null) {
                messageService.remove(
                        new LambdaQueryWrapper<StudentUnitMessage>().eq(StudentUnitMessage::getUnitId, unit.getUnitId())
                );
                unitService.removeById(unit.getUnitId());
            }
        }

        // 3. 删除账号本身
        personService.removeById(personId);
    }
}

