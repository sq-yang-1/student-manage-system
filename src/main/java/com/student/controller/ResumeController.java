package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.Files;
import com.student.security.PersonPrincipal;
import com.student.service.FilesService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resume")
public class ResumeController {

    private final FilesService filesService;

    @Value("${app.files.upload-dir:uploads}")
    private String uploadDir;

    public ResumeController(FilesService filesService) {
        this.filesService = filesService;
    }

    public record ResumeFileResponse(
            Integer fileId,
            String fileName,
            String fileKind
    ) {
        public static ResumeFileResponse from(Files f) {
            return new ResumeFileResponse(f.getFileId(), f.getFileName(), f.getFileKind());
        }
    }

    @GetMapping
    public List<ResumeFileResponse> listMyResumes(@AuthenticationPrincipal PersonPrincipal principal) {
        String personId = String.valueOf(principal.getPerson().getPersonId());
        return filesService.list(new LambdaQueryWrapper<Files>()
                        .eq(Files::getPersonId, personId)
                        .orderByDesc(Files::getFileId))
                .stream()
                .map(ResumeFileResponse::from)
                .toList();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ResumeFileResponse uploadResume(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "kind", required = false) String kind
    ) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择文件");
        }

        String personId = String.valueOf(principal.getPerson().getPersonId());
        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "resume" : file.getOriginalFilename());
        if (originalName.contains("..")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "文件名不合法");
        }

        String contentType = file.getContentType();
        String fileKind = StringUtils.hasText(kind) ? kind : (contentType != null ? contentType : "application/octet-stream");

        String storedName = UUID.randomUUID() + "_" + originalName.replaceAll("[\\\\/]+", "_");
        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path userDir = baseDir.resolve(personId);
        Path target = userDir.resolve(storedName).normalize();
        if (!target.startsWith(userDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "文件路径不合法");
        }

        try {
            java.nio.file.Files.createDirectories(userDir);
            file.transferTo(target);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "保存文件失败");
        }

        Files record = new Files();
        record.setFileName(originalName);
        record.setFileKind(fileKind);
        record.setPersonId(personId);
        // 记录相对路径，便于迁移
        record.setFileUrl(personId + "/" + storedName);
        filesService.save(record);

        return ResumeFileResponse.from(record);
    }

    @GetMapping("/{fileId}/download")
    public ResponseEntity<byte[]> download(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("fileId") Integer fileId
    ) {
        String personId = String.valueOf(principal.getPerson().getPersonId());
        Files record = filesService.getOne(new LambdaQueryWrapper<Files>()
                .eq(Files::getFileId, fileId)
                .eq(Files::getPersonId, personId)
                .last("LIMIT 1"));
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文件不存在");
        }
        if (!StringUtils.hasText(record.getFileUrl())) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "文件路径缺失");
        }

        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = baseDir.resolve(record.getFileUrl()).normalize();
        if (!target.startsWith(baseDir.resolve(personId).normalize())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限");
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
}

