package com.student.controller;

import com.student.entity.StuInfo;
import com.student.security.PersonPrincipal;
import com.student.service.StuInfoService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stuinfo")
public class StuInfoController {

    private final StuInfoService stuInfoService;

    public StuInfoController(StuInfoService stuInfoService) {
        this.stuInfoService = stuInfoService;
    }

    @GetMapping("/me")
    public StuInfo me(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer personId = principal.getPerson().getPersonId();
        return stuInfoService.getById(personId);
    }
}

