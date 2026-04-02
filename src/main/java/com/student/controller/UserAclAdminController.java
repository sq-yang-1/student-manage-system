package com.student.controller;

import com.student.entity.AccessControlEntry;
import com.student.entity.Person;
import com.student.security.AclPermission;
import com.student.security.AclTarget;
import com.student.security.PersonPrincipal;
import com.student.service.AclService;
import com.student.service.OperationAuditService;
import com.student.service.PersonRoleAssignmentService;
import com.student.service.PersonService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/users")
public class UserAclAdminController {

    private final PersonService personService;
    private final PersonRoleAssignmentService roleAssignmentService;
    private final AclService aclService;
    private final OperationAuditService operationAuditService;

    public UserAclAdminController(
            PersonService personService,
            PersonRoleAssignmentService roleAssignmentService,
            AclService aclService,
            OperationAuditService operationAuditService
    ) {
        this.personService = personService;
        this.roleAssignmentService = roleAssignmentService;
        this.aclService = aclService;
        this.operationAuditService = operationAuditService;
    }

    public record UserAclEntryResponse(
            String targetCode,
            String targetLabel,
            Integer defaultState,
            Integer effectiveState,
            Integer overrideState,
            Boolean overrideEnabled
    ) {
    }

    public record UserAclResponse(
            Integer personId,
            String username,
            Integer style,
            Integer activeRole,
            List<Integer> roles,
            List<UserAclEntryResponse> entries
    ) {
    }

    public record UpdateUserAclEntryRequest(
            @NotBlank(message = "目标编码不能为空") String targetCode,
            Integer aclState,
            @NotNull(message = "是否启用覆盖不能为空") Boolean overrideEnabled
    ) {
    }

    public record UpdateUserAclRequest(
            List<@Valid UpdateUserAclEntryRequest> entries
    ) {
    }

    @GetMapping("/{personId}/acl")
    public UserAclResponse getUserAcl(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("personId") Integer personId
    ) {
        aclService.requirePermission(principal, AclTarget.USER_ADMIN, AclPermission.READ, "无权限查看用户 ACL");
        return buildAclResponse(requirePerson(personId));
    }

    @PatchMapping("/{personId}/acl")
    public UserAclResponse updateUserAcl(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("personId") Integer personId,
            @Valid @RequestBody UpdateUserAclRequest req
    ) {
        aclService.requirePermission(principal, AclTarget.USER_ADMIN, AclPermission.UPDATE, "无权限修改用户 ACL");
        Person target = requirePerson(personId);

        Map<String, Integer> overrides = new HashMap<>();
        Set<String> seenTargets = new HashSet<>();
        List<UpdateUserAclEntryRequest> entries = req.entries() == null ? List.of() : req.entries();
        for (UpdateUserAclEntryRequest entry : entries) {
            String targetCode = entry.targetCode() == null ? null : entry.targetCode().trim();
            if (!AclTarget.isSupported(targetCode)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不支持的 ACL 目标：" + entry.targetCode());
            }
            if (!seenTargets.add(targetCode)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ACL 目标重复：" + targetCode);
            }
            if (Boolean.TRUE.equals(entry.overrideEnabled())) {
                int state = sanitizeAclState(entry.aclState());
                overrides.put(targetCode, state);
            }
        }

        aclService.replaceOverrides(personId, overrides);
        operationAuditService.record(
                principal.getPerson().getPersonId(),
                principal.getPerson().getStyle(),
                "UPDATE_USER_ACL",
                "Person",
                personId,
                "更新用户 ACL 覆盖"
        );
        return buildAclResponse(target);
    }

    private UserAclResponse buildAclResponse(Person person) {
        Integer personId = person.getPersonId();
        Integer activeRole = roleAssignmentService.resolveActiveRole(personId, person.getStyle(), null);
        List<Integer> roles = List.copyOf(roleAssignmentService.listRoleCodes(personId, person.getStyle()));
        Map<String, Integer> defaultPermissions = aclService.defaultPermissionsForRole(activeRole);
        Map<String, Integer> effectivePermissions = aclService.resolvePermissions(personId, activeRole);
        Map<String, AccessControlEntry> entries = aclService.listEntries(personId);

        List<UserAclEntryResponse> rows = aclService.supportedTargets().stream()
                .map(targetCode -> {
                    AccessControlEntry override = entries.get(targetCode);
                    boolean overrideEnabled = override != null && override.getAclAdminUserState() != null && override.getAclAdminUserState() == 0;
                    Integer overrideState = overrideEnabled ? override.getAclState() : null;
                    return new UserAclEntryResponse(
                            targetCode,
                            AclTarget.labelOf(targetCode),
                            defaultPermissions.getOrDefault(targetCode, 0),
                            effectivePermissions.getOrDefault(targetCode, 0),
                            overrideState,
                            overrideEnabled
                    );
                })
                .toList();

        return new UserAclResponse(
                personId,
                person.getUsername(),
                person.getStyle(),
                activeRole,
                roles,
                rows
        );
    }

    private Person requirePerson(Integer personId) {
        Person person = personService.getById(personId);
        if (person == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        return person;
    }

    private int sanitizeAclState(Integer aclState) {
        if (aclState == null || aclState < 0 || aclState > AclPermission.ALL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ACL 权限位必须在 0~15 之间");
        }
        return aclState;
    }
}
