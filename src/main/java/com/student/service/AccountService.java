package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final PersonService personService;
    private final StuInfoService stuInfoService;
    private final UnitService unitService;
    private final FilesService filesService;
    private final StudentUnitMessageService messageService;
    private final GetJobInfoService getJobInfoService;

    public AccountService(
            PersonService personService,
            StuInfoService stuInfoService,
            UnitService unitService,
            FilesService filesService,
            StudentUnitMessageService messageService,
            GetJobInfoService getJobInfoService
    ) {
        this.personService = personService;
        this.stuInfoService = stuInfoService;
        this.unitService = unitService;
        this.filesService = filesService;
        this.messageService = messageService;
        this.getJobInfoService = getJobInfoService;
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
        getJobInfoService.remove(new LambdaQueryWrapper<GetJobInfo>().eq(GetJobInfo::getPersonId, personId));

        filesService.remove(
                new LambdaQueryWrapper<Files>().eq(Files::getPersonId, personId)
        );

        messageService.remove(
                new LambdaQueryWrapper<StudentUnitMessage>().eq(StudentUnitMessage::getStudentId, personId)
        );

        // 2. 如果是企业账号，按 Unit.OwnerPersonID 删除单位及其留言
        if (p.getStyle() != null && p.getStyle() == PersonStyle.COMPANY) {
            Unit unit = unitService.getOne(
                    new LambdaQueryWrapper<Unit>()
                            .eq(Unit::getOwnerPersonId, personId)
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
