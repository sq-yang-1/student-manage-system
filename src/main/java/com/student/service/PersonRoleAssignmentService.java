package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.PersonRoleAssignment;
import com.student.entity.PersonStyle;
import com.student.mapper.PersonRoleAssignmentMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class PersonRoleAssignmentService extends ServiceImpl<PersonRoleAssignmentMapper, PersonRoleAssignment> {

    private final RoleConstraintService roleConstraintService;

    public PersonRoleAssignmentService(RoleConstraintService roleConstraintService) {
        this.roleConstraintService = roleConstraintService;
    }

    public List<PersonRoleAssignment> listAssignments(Integer personId) {
        if (personId == null) {
            return List.of();
        }
        return this.list(new LambdaQueryWrapper<PersonRoleAssignment>()
                        .eq(PersonRoleAssignment::getPersonId, personId)
                        .orderByDesc(PersonRoleAssignment::getPriority)
                        .orderByAsc(PersonRoleAssignment::getRoleCode))
                .stream()
                .sorted(Comparator.comparing(PersonRoleAssignment::getPriority, Comparator.nullsLast(Integer::compareTo)).reversed())
                .toList();
    }

    public Set<Integer> listRoleCodes(Integer personId, Integer fallbackStyle) {
        Set<Integer> roles = new LinkedHashSet<>();
        for (PersonRoleAssignment assignment : listAssignments(personId)) {
            if (PersonStyle.isValid(assignment.getRoleCode())) {
                roles.add(assignment.getRoleCode());
            }
        }
        return roleConstraintService.validateResolvedRoles(roles, fallbackStyle);
    }

    public int resolveActiveRole(Integer personId, Integer fallbackStyle, Integer requestedRole) {
        Set<Integer> roles = listRoleCodes(personId, fallbackStyle);
        if (requestedRole != null && roles.contains(requestedRole)) {
            return requestedRole;
        }
        return listAssignments(personId).stream()
                .filter(item -> PersonStyle.isValid(item.getRoleCode()))
                .max(Comparator.comparing(PersonRoleAssignment::getPriority, Comparator.nullsLast(Integer::compareTo)))
                .map(PersonRoleAssignment::getRoleCode)
                .orElse(PersonStyle.normalizeRoles(List.of(), fallbackStyle).iterator().next());
    }

    public void replaceAssignments(Integer personId, Integer primaryRole, List<Integer> extraRoles) {
        this.remove(new LambdaQueryWrapper<PersonRoleAssignment>().eq(PersonRoleAssignment::getPersonId, personId));

        Set<Integer> merged = normalizeRequestedRoles(primaryRole, extraRoles);

        List<PersonRoleAssignment> assignments = new ArrayList<>();
        for (Integer roleCode : merged) {
            PersonRoleAssignment assignment = new PersonRoleAssignment();
            assignment.setPersonId(personId);
            assignment.setRoleCode(roleCode);
            assignment.setPriority(defaultPriority(roleCode));
            assignment.setIsPrimaryRole(roleCode != null && roleCode.equals(primaryRole) ? 1 : 0);
            assignment.setCreatedAt(LocalDateTime.now());
            assignment.setUpdatedAt(LocalDateTime.now());
            assignments.add(assignment);
        }
        if (!assignments.isEmpty()) {
            this.saveBatch(assignments);
        }
    }

    public Set<Integer> normalizeRequestedRoles(Integer primaryRole, List<Integer> extraRoles) {
        return roleConstraintService.normalizeAndValidate(primaryRole, extraRoles);
    }

    public int defaultPriority(Integer roleCode) {
        if (roleCode == null) {
            return 1;
        }
        return switch (roleCode) {
            case PersonStyle.ADMIN -> 100;
            case PersonStyle.TEACHER -> 80;
            case PersonStyle.COMPANY -> 60;
            case PersonStyle.STUDENT -> 40;
            default -> 1;
        };
    }
}
