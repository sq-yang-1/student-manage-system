package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.OperationAudit;
import com.student.entity.Person;
import com.student.service.OperationAuditService;
import com.student.service.PersonService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/audits")
@PreAuthorize("hasRole('ADMIN')")
public class OperationAuditAdminController {

    private final OperationAuditService operationAuditService;
    private final PersonService personService;

    public OperationAuditAdminController(OperationAuditService operationAuditService, PersonService personService) {
        this.operationAuditService = operationAuditService;
        this.personService = personService;
    }

    public record OperationAuditResponse(
            Integer auditId,
            Integer operatorPersonId,
            String operatorName,
            Integer operatorStyle,
            String action,
            String targetType,
            Integer targetId,
            String detail,
            String requestUri,
            String clientIp,
            String traceId,
            LocalDateTime createdAt
    ) {
        public static OperationAuditResponse from(OperationAudit audit, String operatorName) {
            return new OperationAuditResponse(
                    audit.getAuditId(),
                    audit.getOperatorPersonId(),
                    operatorName,
                    audit.getOperatorStyle(),
                    audit.getAction(),
                    audit.getTargetType(),
                    audit.getTargetId(),
                    audit.getDetail(),
                    audit.getRequestUri(),
                    audit.getClientIp(),
                    audit.getTraceId(),
                    audit.getCreatedAt()
            );
        }
    }

    public record AuditPageResponse(
            List<OperationAuditResponse> records,
            Long total,
            Integer page,
            Integer size,
            Boolean hasNext
    ) {
    }

    @GetMapping
    public AuditPageResponse list(
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "operatorId", required = false) Integer operatorId,
            @RequestParam(value = "targetType", required = false) String targetType,
            @RequestParam(value = "dateFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(value = "dateTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size
    ) {
        int safePage = page == null ? 1 : Math.max(1, page);
        int safeSize = size == null ? 20 : Math.max(1, Math.min(size, 200));

        LambdaQueryWrapper<OperationAudit> wrapper = new LambdaQueryWrapper<OperationAudit>()
                .orderByDesc(OperationAudit::getCreatedAt)
                .orderByDesc(OperationAudit::getAuditId);
        if (hasText(action)) {
            wrapper.eq(OperationAudit::getAction, action.trim());
        }
        if (operatorId != null && operatorId > 0) {
            wrapper.eq(OperationAudit::getOperatorPersonId, operatorId);
        }
        if (hasText(targetType)) {
            wrapper.eq(OperationAudit::getTargetType, targetType.trim());
        }
        if (dateFrom != null) {
            wrapper.ge(OperationAudit::getCreatedAt, dateFrom.atStartOfDay());
        }
        if (dateTo != null) {
            wrapper.lt(OperationAudit::getCreatedAt, dateTo.plusDays(1).atStartOfDay());
        }

        List<OperationAudit> all = operationAuditService.list(wrapper);
        long total = all.size();
        int from = (safePage - 1) * safeSize;
        List<OperationAudit> paged;
        if (from >= all.size()) {
            paged = List.of();
        } else {
            int to = Math.min(all.size(), from + safeSize);
            paged = all.subList(from, to);
        }
        boolean hasNext = from + safeSize < all.size();

        Set<Integer> operatorIds = paged.stream()
                .map(OperationAudit::getOperatorPersonId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());
        Map<Integer, String> nameMap;
        if (operatorIds.isEmpty()) {
            nameMap = Map.of();
        } else {
            nameMap = personService.listByIds(operatorIds).stream()
                    .collect(Collectors.toMap(Person::getPersonId, Person::getUsername, (a, b) -> a));
        }

        List<OperationAuditResponse> records = paged.stream()
                .map(a -> OperationAuditResponse.from(a, nameMap.get(a.getOperatorPersonId())))
                .toList();
        return new AuditPageResponse(records, total, safePage, safeSize, hasNext);
    }

    private boolean hasText(String text) {
        return text != null && !text.trim().isEmpty();
    }
}
