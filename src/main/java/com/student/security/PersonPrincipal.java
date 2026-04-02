package com.student.security;

import com.student.entity.Person;
import com.student.entity.PersonStyle;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;

public class PersonPrincipal implements UserDetails {

    private final Person person;
    private final List<Integer> assignedRoles;
    private final Integer activeRole;

    public PersonPrincipal(Person person) {
        this(person, List.of(person.getStyle()), person.getStyle());
    }

    public PersonPrincipal(Person person, List<Integer> assignedRoles, Integer activeRole) {
        this.person = Objects.requireNonNull(person, "person must not be null");
        this.assignedRoles = List.copyOf(PersonStyle.normalizeRoles(assignedRoles, person.getStyle()));
        this.activeRole = activeRole == null ? person.getStyle() : activeRole;
    }

    public Person getPerson() {
        return person;
    }

    public List<Integer> getAssignedRoles() {
        return assignedRoles;
    }

    public Integer getActiveRole() {
        return activeRole;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<String> authorities = new LinkedHashSet<>();
        Integer effectiveRole = PersonStyle.isValid(activeRole) ? activeRole : person.getStyle();
        authorities.add(PersonStyle.authorityOf(effectiveRole));
        if (effectiveRole != null && effectiveRole == PersonStyle.STUDENT) {
            authorities.add("ROLE_USER");
        }
        if (authorities.isEmpty() && !assignedRoles.isEmpty()) {
            authorities.add(PersonStyle.authorityOf(assignedRoles.get(0)));
        }
        if (authorities.isEmpty()) {
            authorities.add(PersonStyle.authorityOf(person.getStyle()));
        }
        return authorities.stream().map(SimpleGrantedAuthority::new).toList();
    }

    @Override
    public String getPassword() {
        return person.getPassword();
    }

    @Override
    public String getUsername() {
        return person.getUsername();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
