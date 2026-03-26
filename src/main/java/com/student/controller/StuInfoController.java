package com.student.controller;

import com.student.entity.PersonStyle;
import com.student.entity.StuInfo;
import com.student.security.PersonPrincipal;
import com.student.service.OperationAuditService;
import com.student.service.RecommendationEngineService;
import com.student.service.StuInfoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/stuinfo")
public class StuInfoController {

    private final StuInfoService stuInfoService;
    private final OperationAuditService operationAuditService;
    private final RecommendationEngineService recommendationEngineService;

    public StuInfoController(
            StuInfoService stuInfoService,
            OperationAuditService operationAuditService,
            RecommendationEngineService recommendationEngineService
    ) {
        this.stuInfoService = stuInfoService;
        this.operationAuditService = operationAuditService;
        this.recommendationEngineService = recommendationEngineService;
    }

    public record UpdateStuInfoRequest(
            @Size(max = 64, message = "姓名长度不能超过64") String name,
            @Size(max = 16, message = "性别长度不能超过16") String sex,
            @Size(max = 64, message = "学号长度不能超过64") String no,
            @Size(max = 64, message = "班级长度不能超过64") String className,
            @Size(max = 32, message = "年级长度不能超过32") String grade,
            @Size(max = 64, message = "学院长度不能超过64") String col,
            @Size(max = 64, message = "教师长度不能超过64") String teacher
    ) {
    }

    @GetMapping("/me")
    public StuInfo me(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer personId = principal.getPerson().getPersonId();
        return stuInfoService.getById(personId);
    }

    @PatchMapping("/me")
    public StuInfo update(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody UpdateStuInfoRequest req
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可维护个人基础信息");
        }

        StuInfo info = stuInfoService.getById(personId);
        if (info == null) {
            info = new StuInfo();
            info.setPersonId(personId);
        }
        info.setName(req.name());
        info.setSex(req.sex());
        info.setNo(req.no());
        info.setClassName(req.className());
        info.setGrade(req.grade());
        info.setCol(req.col());
        info.setTeacher(req.teacher());

        if (stuInfoService.getById(personId) == null) {
            stuInfoService.save(info);
        } else {
            stuInfoService.updateById(info);
        }
        recommendationEngineService.invalidateStudent(personId);
        operationAuditService.record(personId, style, "UPDATE_STUINFO", "StuInfo", personId, "学生更新基础信息");
        return info;
    }
}
