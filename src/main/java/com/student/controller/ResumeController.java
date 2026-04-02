package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.Files;
import com.student.entity.GetJobInfo;
import com.student.entity.Person;
import com.student.entity.StuInfo;
import com.student.security.AclPermission;
import com.student.security.AclTarget;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import com.student.tools.SimpleXlsxWorkbookWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resume")
public class ResumeController {

    private final FilesService filesService;
    private final PersonService personService;
    private final StuInfoService stuInfoService;
    private final GetJobInfoService getJobInfoService;
    private final AclService aclService;

    @Value("${app.files.upload-dir:uploads}")
    private String uploadDir;

    public ResumeController(
            FilesService filesService,
            PersonService personService,
            StuInfoService stuInfoService,
            GetJobInfoService getJobInfoService,
            AclService aclService
    ) {
        this.filesService = filesService;
        this.personService = personService;
        this.stuInfoService = stuInfoService;
        this.getJobInfoService = getJobInfoService;
        this.aclService = aclService;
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

    @GetMapping("/admin/users/{personId}")
    public List<ResumeFileResponse> listUserResumes(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("personId") Integer personId
    ) {
        aclService.requirePermission(principal, AclTarget.STUDENT_ARCHIVE, AclPermission.READ, "无权限查看学生简历文件");
        requireExistingPerson(personId);
        return filesService.list(new LambdaQueryWrapper<Files>()
                        .eq(Files::getPersonId, personId)
                        .orderByDesc(Files::getFileId))
                .stream()
                .map(ResumeFileResponse::from)
                .toList();
    }

    @GetMapping
    public List<ResumeFileResponse> listMyResumes(@AuthenticationPrincipal PersonPrincipal principal) {
        aclService.requirePermission(principal, AclTarget.RESUME, AclPermission.READ, "无权限查看简历文件");
        Integer personId = principal.getPerson().getPersonId();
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
        aclService.requirePermission(principal, AclTarget.RESUME, AclPermission.CREATE, "无权限上传简历文件");
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择文件");
        }

        Integer personId = principal.getPerson().getPersonId();
        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "resume" : file.getOriginalFilename());
        if (originalName.contains("..")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "文件名不合法");
        }

        String contentType = file.getContentType();
        String fileKind = StringUtils.hasText(kind) ? kind : (contentType != null ? contentType : "application/octet-stream");

        String storedName = UUID.randomUUID() + "_" + originalName.replaceAll("[\\\\/]+", "_");
        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path userDir = baseDir.resolve(String.valueOf(personId));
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
        aclService.requirePermission(principal, AclTarget.RESUME, AclPermission.READ, "无权限下载简历文件");
        Integer personId = principal.getPerson().getPersonId();
        Files record = requireOwnedFile(personId, fileId);
        Path target = resolveOwnedFilePath(personId, record);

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

    @GetMapping("/admin/users/{personId}/{fileId}/download")
    public ResponseEntity<byte[]> downloadUserResume(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("personId") Integer personId,
            @PathVariable("fileId") Integer fileId
    ) {
        aclService.requirePermission(principal, AclTarget.STUDENT_ARCHIVE, AclPermission.READ, "无权限下载学生简历文件");
        requireExistingPerson(personId);
        Files record = requireUserFile(personId, fileId);
        return buildFileResponse(personId, record, false);
    }

    @GetMapping("/{fileId}/preview")
    public ResponseEntity<byte[]> preview(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("fileId") Integer fileId
    ) {
        aclService.requirePermission(principal, AclTarget.RESUME, AclPermission.READ, "无权限预览简历文件");
        Integer personId = principal.getPerson().getPersonId();
        Files record = requireOwnedFile(personId, fileId);
        Path target = resolveOwnedFilePath(personId, record);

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

    @GetMapping("/admin/users/{personId}/{fileId}/preview")
    public ResponseEntity<byte[]> previewUserResume(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("personId") Integer personId,
            @PathVariable("fileId") Integer fileId
    ) {
        aclService.requirePermission(principal, AclTarget.STUDENT_ARCHIVE, AclPermission.READ, "无权限预览学生简历文件");
        requireExistingPerson(personId);
        Files record = requireUserFile(personId, fileId);
        return buildFileResponse(personId, record, true);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportProfileWorkbook(@AuthenticationPrincipal PersonPrincipal principal) {
        aclService.requirePermission(principal, AclTarget.RESUME, AclPermission.READ, "无权限导出简历资料");
        Integer personId = principal.getPerson().getPersonId();
        Person person = personService.getById(personId);
        StuInfo stuInfo = stuInfoService.getById(personId);
        GetJobInfo info = getJobInfoService.getOne(new LambdaQueryWrapper<GetJobInfo>()
                .eq(GetJobInfo::getPersonId, personId)
                .last("LIMIT 1"));

        List<Files> resumes = filesService.list(new LambdaQueryWrapper<Files>()
                .eq(Files::getPersonId, personId)
                .orderByDesc(Files::getFileId));

        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("字段", "值"));
        rows.add(List.of("导出时间", String.valueOf(LocalDateTime.now())));
        rows.add(List.of("用户ID", safe(personId)));
        rows.add(List.of("用户名", safe(person == null ? null : person.getUsername())));
        rows.add(List.of("邮箱", safe(person == null ? null : person.getMail())));
        rows.add(List.of("姓名", safe(pick(info == null ? null : info.getName(), stuInfo == null ? null : stuInfo.getName()))));
        rows.add(List.of("性别", safe(pick(info == null ? null : info.getSex(), stuInfo == null ? null : stuInfo.getSex()))));
        rows.add(List.of("学号", safe(stuInfo == null ? null : stuInfo.getNo())));
        rows.add(List.of("班级", safe(stuInfo == null ? null : stuInfo.getClassName())));
        rows.add(List.of("年级", safe(stuInfo == null ? null : stuInfo.getGrade())));
        rows.add(List.of("学院", safe(stuInfo == null ? null : stuInfo.getCol())));
        rows.add(List.of("指导教师", safe(stuInfo == null ? null : stuInfo.getTeacher())));
        rows.add(List.of("联系电话", safe(info == null ? null : info.getPhone())));
        rows.add(List.of("联系地址", safe(info == null ? null : info.getAddress())));
        rows.add(List.of("邮编", safe(info == null ? null : info.getAddrNum())));
        rows.add(List.of("学历", safe(info == null ? null : info.getEducation())));
        rows.add(List.of("工作类型", safe(info == null ? null : info.getType())));
        rows.add(List.of("期望岗位", safe(info == null ? null : info.getWorkPosition())));
        rows.add(List.of("期望城市", safe(info == null ? null : info.getWorkCity())));
        rows.add(List.of("期望薪资", safe(info == null ? null : info.getWage())));
        rows.add(List.of("个人优势", safe(info == null ? null : info.getStrong())));
        rows.add(List.of("工作经历", safe(info == null ? null : info.getExperience())));
        rows.add(List.of("个人介绍", safe(info == null ? null : info.getIntroduction())));
        rows.add(List.of("其他说明", safe(info == null ? null : info.getOther())));
        rows.add(List.of("已上传简历数", String.valueOf(resumes.size())));
        rows.add(List.of("最近上传简历", resumes.isEmpty() ? "" : safe(resumes.get(0).getFileName())));

        byte[] bytes = SimpleXlsxWorkbookWriter.write("个人履历", rows);
        String filename = URLEncoder.encode("个人履历_" + personId + ".xlsx", StandardCharsets.UTF_8).replaceAll("\\+", "%20");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename);
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }

    private static String safe(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String pick(String first, String second) {
        return StringUtils.hasText(first) ? first : second;
    }

    private Files requireOwnedFile(Integer personId, Integer fileId) {
        return requireUserFile(personId, fileId);
    }

    private Files requireUserFile(Integer personId, Integer fileId) {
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
        return record;
    }

    private Path resolveOwnedFilePath(Integer personId, Files record) {
        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = baseDir.resolve(record.getFileUrl()).normalize();
        if (!target.startsWith(baseDir.resolve(String.valueOf(personId)).normalize())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限");
        }
        return target;
    }

    private ResponseEntity<byte[]> buildFileResponse(Integer personId, Files record, boolean inline) {
        Path target = resolveOwnedFilePath(personId, record);

        byte[] bytes;
        try {
            bytes = java.nio.file.Files.readAllBytes(target);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文件不存在或无法读取");
        }

        String filename = record.getFileName() == null ? "resume" : record.getFileName();
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replaceAll("\\+", "%20");

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (inline) {
            try {
                String detected = java.nio.file.Files.probeContentType(target);
                if (StringUtils.hasText(detected)) {
                    mediaType = MediaType.parseMediaType(detected);
                }
            } catch (Exception ignored) {
            }
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(inline ? mediaType : MediaType.APPLICATION_OCTET_STREAM);
        headers.set(
                HttpHeaders.CONTENT_DISPOSITION,
                (inline ? "inline" : "attachment") + "; filename*=UTF-8''" + encoded
        );
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }

    private void requireExistingPerson(Integer personId) {
        if (personService.getById(personId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        }
    }
}
