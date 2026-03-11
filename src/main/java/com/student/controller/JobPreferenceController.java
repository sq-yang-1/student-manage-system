package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.GetJobInfo;
import com.student.entity.PersonStyle;
import com.student.security.PersonPrincipal;
import com.student.service.GetJobInfoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/job-preference")
public class JobPreferenceController {

    private final GetJobInfoService getJobInfoService;

    public JobPreferenceController(GetJobInfoService getJobInfoService) {
        this.getJobInfoService = getJobInfoService;
    }

    public record PreferenceResponse(
            Integer personId,
            String type,
            String workPosition,
            String workCity,
            String wage,
            String education,
            String strong,
            String introduction,
            String other
    ) {
        public static PreferenceResponse from(GetJobInfo info) {
            return new PreferenceResponse(
                    info.getPersonId(),
                    info.getType(),
                    info.getWorkPosition(),
                    info.getWorkCity(),
                    info.getWage(),
                    info.getEducation(),
                    info.getStrong(),
                    info.getIntroduction(),
                    info.getOther()
            );
        }
    }

    public record UpdatePreferenceRequest(
            @Size(max = 64) String type,
            @Size(max = 128) String workPosition,
            @Size(max = 64) String workCity,
            @Size(max = 64) String wage,
            @Size(max = 64) String education,
            @Size(max = 255) String strong,
            @Size(max = 1000) String introduction,
            @Size(max = 1000) String other
    ) {
    }

    @GetMapping("/me")
    public PreferenceResponse me(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer style = principal.getPerson().getStyle();
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可查看求职偏好");
        }

        Integer personId = principal.getPerson().getPersonId();
        GetJobInfo info = getJobInfoService.getOne(
                new LambdaQueryWrapper<GetJobInfo>()
                        .eq(GetJobInfo::getPersonId, personId)
                        .last("LIMIT 1")
        );
        if (info == null) {
            info = new GetJobInfo();
            info.setPersonId(personId);
            info.setType("");
            info.setWorkPosition("");
            info.setWorkCity("");
            info.setWage("");
            info.setEducation("");
            info.setStrong("");
            info.setIntroduction("");
            info.setOther("");
            getJobInfoService.save(info);
        }
        return PreferenceResponse.from(info);
    }

    @PatchMapping("/me")
    public PreferenceResponse update(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody UpdatePreferenceRequest req
    ) {
        Integer style = principal.getPerson().getStyle();
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可维护求职偏好");
        }

        Integer personId = principal.getPerson().getPersonId();
        GetJobInfo info = getJobInfoService.getOne(
                new LambdaQueryWrapper<GetJobInfo>()
                        .eq(GetJobInfo::getPersonId, personId)
                        .last("LIMIT 1")
        );
        if (info == null) {
            info = new GetJobInfo();
            info.setPersonId(personId);
        }

        info.setType(req.type());
        info.setWorkPosition(req.workPosition());
        info.setWorkCity(req.workCity());
        info.setWage(req.wage());
        info.setEducation(req.education());
        info.setStrong(req.strong());
        info.setIntroduction(req.introduction());
        info.setOther(req.other());

        if (info.getGetJobInfoId() == null) {
            getJobInfoService.save(info);
        } else {
            getJobInfoService.updateById(info);
        }
        return PreferenceResponse.from(info);
    }
}
