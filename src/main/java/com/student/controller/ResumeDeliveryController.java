package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.PersonPrincipal;
import com.student.service.FilesService;
import com.student.service.PersonService;
import com.student.service.ResumeDeliveryService;
import com.student.service.UnitService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ResumeDeliveryController {

    private final ResumeDeliveryService resumeDeliveryService;
    private final FilesService filesService;
    private final UnitService unitService;
    private final PersonService personService;

    @Value("${app.files.upload-dir:uploads}")
    private String uploadDir;

    public ResumeDeliveryController(
            ResumeDeliveryService resumeDeliveryService,
            FilesService filesService,
            UnitService unitService,
            PersonService personService
    ) {
        this.resumeDeliveryService = resumeDeliveryService;
        this.filesService = filesService;
        this.unitService = unitService;
        this.personService = personService;
    }

    public record CreateDeliveryRequest(
            @NotNull(message = "文件ID不能为空") Integer fileId,
            @Size(max = 500, message = "备注最多500字") String note
    ) {
    }

    public record DeliveryResponse(
            Integer deliveryId,
            Integer studentId,
            String studentName,
            Integer unitId,
            Integer fileId,
            String fileName,
            String note,
            Integer status,
            LocalDateTime createdAt
    ) {
        public static DeliveryResponse from(ResumeDelivery d, Files f, Person p) {
            return new DeliveryResponse(
                    d.getDeliveryId(),
                    d.getStudentId(),
                    p == null ? null : p.getName(),
                    d.getUnitId(),
                    d.getFileId(),
                    f == null ? null : f.getFileName(),
                    d.getNote(),
                    d.getStatus(),
                    d.getCreatedAt()
            );
        }
    }

    @PostMapping("/units/{unitId}/deliveries")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryResponse create(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @Valid @RequestBody CreateDeliveryRequest req
    ) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可投递简历");
        }

        Unit unit = unitService.getById(unitId);
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "企业不存在");
        }

        Files resumeFile = filesService.getOne(new LambdaQueryWrapper<Files>()
                .eq(Files::getFileId, req.fileId())
                .eq(Files::getPersonId, studentId)
                .last("LIMIT 1"));
        if (resumeFile == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "简历文件不存在或不属于当前用户");
        }

        boolean exists = resumeDeliveryService.exists(new LambdaQueryWrapper<ResumeDelivery>()
                .eq(ResumeDelivery::getStudentId, studentId)
                .eq(ResumeDelivery::getUnitId, unitId)
                .eq(ResumeDelivery::getFileId, req.fileId()));
        if (exists) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该简历已投递给该企业，请勿重复投递");
        }

        ResumeDelivery delivery = new ResumeDelivery();
        delivery.setStudentId(studentId);
        delivery.setUnitId(unitId);
        delivery.setFileId(req.fileId());
        delivery.setNote(req.note());
        delivery.setStatus(0);
        delivery.setCreatedAt(LocalDateTime.now());
        delivery.setUpdatedAt(LocalDateTime.now());
        resumeDeliveryService.save(delivery);

        Person student = personService.getById(studentId);
        return DeliveryResponse.from(delivery, resumeFile, student);
    }

    @GetMapping("/deliveries/my")
    public List<DeliveryResponse> myDeliveries(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可查看我的投递");
        }

        Person student = personService.getById(studentId);
        return resumeDeliveryService.list(new LambdaQueryWrapper<ResumeDelivery>()
                        .eq(ResumeDelivery::getStudentId, studentId)
                        .orderByDesc(ResumeDelivery::getCreatedAt))
                .stream()
                .map(d -> {
                    Files f = filesService.getById(d.getFileId());
                    return DeliveryResponse.from(d, f, student);
                })
                .toList();
    }

    @GetMapping("/units/{unitId}/deliveries")
    public List<DeliveryResponse> listByUnit(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId
    ) {
        Unit unit = unitService.getById(unitId);
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "企业不存在");
        }

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        boolean isAdmin = style != null && style == PersonStyle.ADMIN;
        boolean isCompanyOwner = style != null
                && style == PersonStyle.COMPANY
                && unit.getOwnerPersonId() != null
                && unit.getOwnerPersonId().equals(personId);
        if (!isAdmin && !isCompanyOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员或企业所属账号可查看投递记录");
        }

        return resumeDeliveryService.list(new LambdaQueryWrapper<ResumeDelivery>()
                        .eq(ResumeDelivery::getUnitId, unitId)
                        .orderByDesc(ResumeDelivery::getCreatedAt))
                .stream()
                .map(d -> {
                    Files f = filesService.getById(d.getFileId());
                    Person p = personService.getById(d.getStudentId());
                    return DeliveryResponse.from(d, f, p);
                })
                .toList();
    }

    @GetMapping("/deliveries/{deliveryId}/resume/download")
    public ResponseEntity<byte[]> downloadDeliveredResume(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId
    ) {
        ResumeDelivery delivery = resumeDeliveryService.getById(deliveryId);
        if (delivery == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "投递记录不存在");
        }

        Unit unit = unitService.getById(delivery.getUnitId());
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "企业不存在");
        }

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        boolean isOwnerStudent = delivery.getStudentId().equals(personId);
        boolean isAdmin = style != null && style == PersonStyle.ADMIN;
        boolean isCompanyOwner = style != null
                && style == PersonStyle.COMPANY
                && unit.getOwnerPersonId() != null
                && unit.getOwnerPersonId().equals(personId);
        if (!isOwnerStudent && !isAdmin && !isCompanyOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限下载该简历");
        }

        Files record = filesService.getOne(new LambdaQueryWrapper<Files>()
                .eq(Files::getFileId, delivery.getFileId())
                .eq(Files::getPersonId, delivery.getStudentId())
                .last("LIMIT 1"));
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "简历文件不存在");
        }
        if (!StringUtils.hasText(record.getFileUrl())) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "文件路径缺失");
        }

        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = baseDir.resolve(record.getFileUrl()).normalize();
        Path studentDir = baseDir.resolve(String.valueOf(delivery.getStudentId())).normalize();
        if (!target.startsWith(studentDir)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限下载该简历");
        }

        byte[] bytes;
        try {
            bytes = java.nio.file.Files.readAllBytes(target);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文件不存在或无法读取");
        }

        String filename = record.getFileName() == null ? "resume" : record.getFileName();
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replaceAll("\\+", "%20");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded);
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }

    @GetMapping("/deliveries/{deliveryId}/resume/preview")
    public ResponseEntity<byte[]> previewDeliveredResume(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId
    ) {
        ResumeDelivery delivery = resumeDeliveryService.getById(deliveryId);
        if (delivery == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "投递记录不存在");
        }

        Unit unit = unitService.getById(delivery.getUnitId());
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "企业不存在");
        }

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        boolean isOwnerStudent = delivery.getStudentId().equals(personId);
        boolean isAdmin = style != null && style == PersonStyle.ADMIN;
        boolean isCompanyOwner = style != null
                && style == PersonStyle.COMPANY
                && unit.getOwnerPersonId() != null
                && unit.getOwnerPersonId().equals(personId);
        if (!isOwnerStudent && !isAdmin && !isCompanyOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限查看该简历");
        }

        Files record = filesService.getOne(new LambdaQueryWrapper<Files>()
                .eq(Files::getFileId, delivery.getFileId())
                .eq(Files::getPersonId, delivery.getStudentId())
                .last("LIMIT 1"));
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "简历文件不存在");
        }
        if (!StringUtils.hasText(record.getFileUrl())) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "文件路径缺失");
        }

        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = baseDir.resolve(record.getFileUrl()).normalize();
        Path studentDir = baseDir.resolve(String.valueOf(delivery.getStudentId())).normalize();
        if (!target.startsWith(studentDir)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限查看该简历");
        }

        byte[] bytes;
        try {
            bytes = java.nio.file.Files.readAllBytes(target);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文件不存在或无法读取");
        }

        String filename = record.getFileName() == null ? "resume" : record.getFileName();
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replaceAll("\\+", "%20");

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            String detected = java.nio.file.Files.probeContentType(target);
            if (StringUtils.hasText(detected)) {
                mediaType = MediaType.parseMediaType(detected);
            }
        } catch (Exception ignored) {
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename*=UTF-8''" + encoded);
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }
}
