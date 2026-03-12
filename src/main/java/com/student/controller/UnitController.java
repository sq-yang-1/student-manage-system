package com.student.controller;

import com.student.entity.Unit;
import com.student.security.PersonPrincipal;
import com.student.service.OperationAuditService;
import com.student.service.UnitService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/v1/units")
public class UnitController {

    private final UnitService unitService;
    private final OperationAuditService operationAuditService;

    public UnitController(UnitService unitService, OperationAuditService operationAuditService) {
        this.unitService = unitService;
        this.operationAuditService = operationAuditService;
    }

    public record UnitResponse(
            Integer unitId,
            String unitName,
            String unitType,
            String city,
            String province,
            String contactPerson,
            String phone
    ) {
        public static UnitResponse from(Unit u) {
            return new UnitResponse(
                    u.getUnitId(),
                    u.getUnitName(),
                    u.getUnitType(),
                    u.getCity(),
                    u.getProvince(),
                    u.getContactPerson(),
                    u.getPhone()
            );
        }
    }

    @GetMapping
    public List<UnitResponse> listUnits(
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        List<Unit> all = unitService.list().stream()
                .sorted(Comparator.comparing(Unit::getUnitId, Comparator.nullsLast(Integer::compareTo)).reversed())
                .toList();
        List<Unit> paged = paginate(all, page, size);
        writePageHeaders(response, all.size(), page, size);
        return paged.stream().map(UnitResponse::from).toList();
    }

    @GetMapping("/{unitId}")
    public Unit getUnitDetail(@PathVariable("unitId") Integer unitId) {
        Unit unit = unitService.getById(unitId);
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "单位不存在");
        }
        return unit;
    }

    @DeleteMapping("/{unitId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUnit(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId
    ) {
        Unit unit = unitService.getById(unitId);
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "单位不存在");
        }
        unitService.removeById(unitId);
        operationAuditService.record(
                principal.getPerson().getPersonId(),
                principal.getPerson().getStyle(),
                "DELETE_UNIT",
                "Unit",
                unitId,
                "管理员删除单位"
        );
    }

    private <T> List<T> paginate(List<T> source, Integer page, Integer size) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        int safePage = page == null ? 1 : Math.max(1, page);
        int safeSize = size == null ? 20 : Math.max(1, Math.min(size, 500));
        int from = (safePage - 1) * safeSize;
        if (from >= source.size()) {
            return List.of();
        }
        int to = Math.min(source.size(), from + safeSize);
        return source.subList(from, to);
    }

    private void writePageHeaders(HttpServletResponse response, int total, Integer page, Integer size) {
        if (response == null) {
            return;
        }
        int safePage = page == null ? 1 : Math.max(1, page);
        int safeSize = size == null ? 20 : Math.max(1, Math.min(size, 500));
        int from = (safePage - 1) * safeSize;
        boolean hasNext = from + safeSize < total;
        response.setHeader("X-Total-Count", String.valueOf(total));
        response.setHeader("X-Page", String.valueOf(safePage));
        response.setHeader("X-Size", String.valueOf(safeSize));
        response.setHeader("X-Has-Next", String.valueOf(hasNext));
    }
}
