package com.student.controller;

import com.student.entity.Unit;
import com.student.security.PersonPrincipal;
import com.student.service.OperationAuditService;
import com.student.service.UnitService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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
    public List<UnitResponse> listUnits() {
        return unitService.list().stream().map(UnitResponse::from).toList();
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

}
