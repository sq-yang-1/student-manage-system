package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.AccessControlEntry;
import com.student.entity.PersonStyle;
import com.student.security.AclPermission;
import com.student.security.AclTarget;
import com.student.security.PersonPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AclService {

    private final PersonRoleAssignmentService roleAssignmentService;
    private final AccessControlEntryService accessControlEntryService;

    public AclService(
            PersonRoleAssignmentService roleAssignmentService,
            AccessControlEntryService accessControlEntryService
    ) {
        this.roleAssignmentService = roleAssignmentService;
        this.accessControlEntryService = accessControlEntryService;
    }

    public Map<String, Integer> resolvePermissions(Integer personId, Integer fallbackStyle) {
        Map<String, Integer> result = new LinkedHashMap<>();
        Integer activeRole = PersonStyle.isValid(fallbackStyle)
                ? fallbackStyle
                : roleAssignmentService.resolveActiveRole(personId, fallbackStyle, null);
        for (Map.Entry<String, Integer> entry : defaultPermissionsForRole(activeRole).entrySet()) {
            result.put(entry.getKey(), entry.getValue());
        }

        for (AccessControlEntry entry : listEntries(personId).values()) {
            if (entry.getTargetCode() == null) {
                continue;
            }
            if (entry.getAclAdminUserState() != null && entry.getAclAdminUserState() == 0) {
                result.put(entry.getTargetCode(), entry.getAclState() == null ? 0 : entry.getAclState());
            }
        }

        return result;
    }

    public boolean hasPermission(Integer personId, Integer fallbackStyle, String targetCode, int permission) {
        Integer state = resolvePermissions(personId, fallbackStyle).get(targetCode);
        return state != null && AclPermission.has(state, permission);
    }

    public void requirePermission(PersonPrincipal principal, String targetCode, int permission, String message) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        if (!hasPermission(personId, style, targetCode, permission)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
        }
    }

    public List<String> supportedTargets() {
        return AclTarget.orderedTargets();
    }

    public Map<String, Integer> defaultPermissionsForRole(Integer roleCode) {
        Map<String, Integer> permissions = rawDefaultPermissions(roleCode);
        Map<String, Integer> ordered = new LinkedHashMap<>();
        for (String targetCode : supportedTargets()) {
            ordered.put(targetCode, permissions.getOrDefault(targetCode, 0));
        }
        return ordered;
    }

    public Map<String, AccessControlEntry> listEntries(Integer personId) {
        Map<String, AccessControlEntry> entries = new LinkedHashMap<>();
        if (personId == null) {
            return entries;
        }
        accessControlEntryService.list(new LambdaQueryWrapper<AccessControlEntry>()
                        .eq(AccessControlEntry::getPersonId, personId))
                .forEach(entry -> {
                    if (entry.getTargetCode() != null) {
                        entries.put(entry.getTargetCode(), entry);
                    }
                });
        return entries;
    }

    public void replaceOverrides(Integer personId, Map<String, Integer> overrideStates) {
        if (personId == null) {
            return;
        }
        accessControlEntryService.remove(new LambdaQueryWrapper<AccessControlEntry>()
                .eq(AccessControlEntry::getPersonId, personId));

        if (overrideStates == null || overrideStates.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        List<AccessControlEntry> entries = overrideStates.entrySet().stream()
                .filter(entry -> AclTarget.isSupported(entry.getKey()))
                .map(entry -> {
                    AccessControlEntry record = new AccessControlEntry();
                    record.setPersonId(personId);
                    record.setTargetCode(entry.getKey());
                    record.setAclState(entry.getValue() == null ? 0 : entry.getValue());
                    record.setAclAdminUserState(0);
                    record.setCreatedAt(now);
                    record.setUpdatedAt(now);
                    return record;
                })
                .toList();
        if (!entries.isEmpty()) {
            accessControlEntryService.saveBatch(entries);
        }
    }

    private Map<String, Integer> rawDefaultPermissions(Integer roleCode) {
        Map<String, Integer> permissions = new HashMap<>();
        if (roleCode == null) {
            return permissions;
        }
        switch (roleCode) {
            case PersonStyle.ADMIN -> {
                permissions.put(AclTarget.USER_ADMIN, AclPermission.ALL);
                permissions.put(AclTarget.STUDENT_ARCHIVE, AclPermission.ALL);
                permissions.put(AclTarget.DISCUSSION, AclPermission.ALL);
                permissions.put(AclTarget.RESUME, AclPermission.ALL);
                permissions.put(AclTarget.DELIVERY, AclPermission.ALL);
                permissions.put(AclTarget.RECOMMENDATION, AclPermission.ALL);
                permissions.put(AclTarget.INTERNSHIP_SCORE, AclPermission.ALL);
                permissions.put(AclTarget.INTERNSHIP_LOG, AclPermission.READ | AclPermission.UPDATE | AclPermission.DELETE);
            }
            case PersonStyle.TEACHER -> {
                permissions.put(AclTarget.STUDENT_ARCHIVE, AclPermission.READ | AclPermission.UPDATE);
                permissions.put(AclTarget.DISCUSSION, AclPermission.READ | AclPermission.CREATE | AclPermission.UPDATE);
                permissions.put(AclTarget.INTERNSHIP_SCORE, AclPermission.READ | AclPermission.CREATE | AclPermission.UPDATE);
                permissions.put(AclTarget.INTERNSHIP_LOG, AclPermission.READ | AclPermission.UPDATE | AclPermission.DELETE);
            }
            case PersonStyle.COMPANY -> {
                permissions.put(AclTarget.DISCUSSION, AclPermission.READ);
                permissions.put(AclTarget.DELIVERY, AclPermission.READ | AclPermission.UPDATE);
                permissions.put(AclTarget.INTERNSHIP_SCORE, AclPermission.READ | AclPermission.CREATE | AclPermission.UPDATE | AclPermission.DELETE);
                permissions.put(AclTarget.INTERNSHIP_LOG, AclPermission.READ);
            }
            case PersonStyle.STUDENT -> {
                permissions.put(AclTarget.DISCUSSION, AclPermission.READ | AclPermission.CREATE | AclPermission.UPDATE | AclPermission.DELETE);
                permissions.put(AclTarget.RESUME, AclPermission.READ | AclPermission.CREATE | AclPermission.UPDATE | AclPermission.DELETE);
                permissions.put(AclTarget.DELIVERY, AclPermission.READ | AclPermission.CREATE | AclPermission.UPDATE | AclPermission.DELETE);
                permissions.put(AclTarget.RECOMMENDATION, AclPermission.READ);
                permissions.put(AclTarget.INTERNSHIP_LOG, AclPermission.ALL);
            }
            default -> {
            }
        }
        return permissions;
    }
}
