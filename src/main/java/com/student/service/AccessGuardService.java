package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.Person;
import com.student.entity.PersonStyle;
import com.student.entity.ResumeDelivery;
import com.student.entity.Unit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccessGuardService {

    private final UnitService unitService;
    private final PersonService personService;

    public AccessGuardService(UnitService unitService, PersonService personService) {
        this.unitService = unitService;
        this.personService = personService;
    }

    public Unit requireUnit(Integer unitId, String notFoundMessage) {
        Unit unit = unitService.getById(unitId);
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, notFoundMessage);
        }
        return unit;
    }

    public void requireStudentRole(Integer style, String forbiddenMessage) {
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, forbiddenMessage);
        }
    }

    public void requireCompanyOrAdmin(Integer style, String forbiddenMessage) {
        if (style == null || (style != PersonStyle.COMPANY && style != PersonStyle.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, forbiddenMessage);
        }
    }

    public Person requireStudentPerson(Integer personId, String badRequestMessage) {
        Person student = personService.getById(personId);
        if (student == null || student.getStyle() == null || student.getStyle() != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, badRequestMessage);
        }
        return student;
    }

    public void requireAdminOrUnitOwner(Integer style, Integer personId, Unit unit, String forbiddenMessage) {
        boolean isAdmin = style != null && style == PersonStyle.ADMIN;
        boolean isUnitOwner = style != null
                && style == PersonStyle.COMPANY
                && unit.getOwnerPersonId() != null
                && unit.getOwnerPersonId().equals(personId);
        if (!isAdmin && !isUnitOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, forbiddenMessage);
        }
    }

    public Unit requireOwnedUnit(Integer personId, String badRequestMessage) {
        Unit unit = unitService.getOne(new LambdaQueryWrapper<Unit>()
                .eq(Unit::getOwnerPersonId, personId)
                .last("LIMIT 1"));
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, badRequestMessage);
        }
        return unit;
    }

    public void requireUnitOwner(Integer style, Integer personId, Unit unit, String forbiddenMessage) {
        boolean isUnitOwner = style != null
                && style == PersonStyle.COMPANY
                && unit.getOwnerPersonId() != null
                && unit.getOwnerPersonId().equals(personId);
        if (!isUnitOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, forbiddenMessage);
        }
    }

    public void requireDeliveryAccess(Integer style, Integer personId, ResumeDelivery delivery, Unit unit, String forbiddenMessage) {
        boolean isOwnerStudent = delivery.getStudentId() != null && delivery.getStudentId().equals(personId);
        boolean isAdmin = style != null && style == PersonStyle.ADMIN;
        boolean isUnitOwner = style != null
                && style == PersonStyle.COMPANY
                && unit.getOwnerPersonId() != null
                && unit.getOwnerPersonId().equals(personId);
        if (!isOwnerStudent && !isAdmin && !isUnitOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, forbiddenMessage);
        }
    }
}
