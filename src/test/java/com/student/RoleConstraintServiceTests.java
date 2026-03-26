package com.student;

import com.student.entity.PersonStyle;
import com.student.service.RoleConstraintService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoleConstraintServiceTests {

    private final RoleConstraintService service = new RoleConstraintService();

    @Test
    void should_reject_student_with_extra_role() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.normalizeAndValidate(PersonStyle.STUDENT, List.of(PersonStyle.TEACHER)));
        assertEquals("400 BAD_REQUEST \"角色组合不合法：学生角色必须独占\"", ex.getMessage());
    }

    @Test
    void should_reject_company_with_admin_role() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.normalizeAndValidate(PersonStyle.COMPANY, List.of(PersonStyle.ADMIN)));
        assertEquals("400 BAD_REQUEST \"角色组合不合法：企业角色必须独占\"", ex.getMessage());
    }

    @Test
    void should_allow_admin_and_teacher_combination() {
        Set<Integer> roles = service.normalizeAndValidate(PersonStyle.ADMIN, List.of(PersonStyle.TEACHER));
        assertEquals(Set.of(PersonStyle.ADMIN, PersonStyle.TEACHER), roles);
    }
}
