package com.student.security;

import com.student.entity.Person;
import com.student.service.PersonRoleAssignmentService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class PersonPrincipalFactory {

    private final PersonRoleAssignmentService roleAssignmentService;

    public PersonPrincipalFactory(PersonRoleAssignmentService roleAssignmentService) {
        this.roleAssignmentService = roleAssignmentService;
    }

    public PersonPrincipal create(Person source, Integer requestedActiveRole) {
        Set<Integer> roleCodes = roleAssignmentService.listRoleCodes(source.getPersonId(), source.getStyle());
        int activeRole = roleAssignmentService.resolveActiveRole(source.getPersonId(), source.getStyle(), requestedActiveRole);

        Person view = new Person();
        view.setPersonId(source.getPersonId());
        view.setUsername(source.getUsername());
        view.setPassword(source.getPassword());
        view.setMail(source.getMail());
        view.setStyle(activeRole);
        return new PersonPrincipal(view, List.copyOf(roleCodes), activeRole);
    }
}
