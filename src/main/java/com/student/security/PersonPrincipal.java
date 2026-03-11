package com.student.security;

import com.student.entity.Person;
import com.student.entity.PersonStyle;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

public class PersonPrincipal implements UserDetails {

    private final Person person;

    public PersonPrincipal(Person person) {
        this.person = Objects.requireNonNull(person, "person must not be null");
    }

    public Person getPerson() {
        return person;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Integer style = person.getStyle();
        // Style: 1学生, 2管理员, 3企业
        if (style != null && style == PersonStyle.ADMIN) {
            return List.of(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
        if (style != null && style == PersonStyle.COMPANY) {
            return List.of(new SimpleGrantedAuthority("ROLE_COMPANY"));
        }
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public String getPassword() {
        return person.getPassword();
    }

    @Override
    public String getUsername() {
        return person.getName();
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
