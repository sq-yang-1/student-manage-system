package com.student.service;

import com.student.entity.PersonStyle;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class RoleConstraintService {

    public Set<Integer> normalizeAndValidate(Integer primaryRole, List<Integer> extraRoles) {
        Set<Integer> merged = new LinkedHashSet<>();
        merged.addAll(PersonStyle.normalizeRoles(primaryRole == null ? List.of() : List.of(primaryRole), primaryRole));
        if (extraRoles != null) {
            merged.addAll(PersonStyle.normalizeRoles(extraRoles, primaryRole));
        }
        ensureValid(merged, "角色组合不合法");
        return merged;
    }

    public Set<Integer> validateResolvedRoles(Set<Integer> roles, Integer fallbackStyle) {
        Set<Integer> normalized = PersonStyle.normalizeRoles(roles, fallbackStyle);
        ensureValid(normalized, "当前账号角色配置冲突，请联系管理员处理");
        return normalized;
    }

    private void ensureValid(Set<Integer> roles, String prefix) {
        if (roles.contains(PersonStyle.STUDENT) && roles.size() > 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, prefix + "：学生角色必须独占");
        }
        if (roles.contains(PersonStyle.COMPANY) && roles.size() > 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, prefix + "：企业角色必须独占");
        }
    }
}
