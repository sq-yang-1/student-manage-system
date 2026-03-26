package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.GetJobInfo;
import com.student.entity.PersonStyle;
import com.student.security.PersonPrincipal;
import com.student.service.GetJobInfoService;
import com.student.service.RecommendationEngineService;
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
    private final RecommendationEngineService recommendationEngineService;

    public JobPreferenceController(
            GetJobInfoService getJobInfoService,
            RecommendationEngineService recommendationEngineService
    ) {
        this.getJobInfoService = getJobInfoService;
        this.recommendationEngineService = recommendationEngineService;
    }

    public record PreferenceResponse(
            Integer personId,
            String name,
            String sex,
            String email,
            String phone,
            String address,
            String addrNum,
            String experience,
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
                    info.getName(),
                    info.getSex(),
                    info.getEmail(),
                    info.getPhone(),
                    info.getAddress(),
                    info.getAddrNum(),
                    info.getExperience(),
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
            @Size(max = 64) String name,
            @Size(max = 16) String sex,
            @Size(max = 128) String email,
            @Size(max = 32) String phone,
            @Size(max = 255) String address,
            @Size(max = 64) String addrNum,
            @Size(max = 2000) String experience,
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
            info.setName("");
            info.setSex("");
            info.setEmail("");
            info.setPhone("");
            info.setAddress("");
            info.setAddrNum("");
            info.setExperience("");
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

        info.setName(req.name());
        info.setSex(req.sex());
        info.setEmail(req.email());
        info.setPhone(req.phone());
        info.setAddress(req.address());
        info.setAddrNum(req.addrNum());
        info.setExperience(req.experience());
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
        recommendationEngineService.invalidateStudent(personId);
        return PreferenceResponse.from(info);
    }
}
