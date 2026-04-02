package com.student.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.Person;
import com.student.service.PersonService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class PersonUserDetailsService implements UserDetailsService {

    private final PersonService personService;
    private final PersonPrincipalFactory principalFactory;

    public PersonUserDetailsService(PersonService personService, PersonPrincipalFactory principalFactory) {
        this.personService = personService;
        this.principalFactory = principalFactory;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Person person = personService.getOne(
                new LambdaQueryWrapper<Person>().eq(Person::getUsername, username).last("LIMIT 1")
        );
        if (person == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        return principalFactory.create(person, person.getStyle());
    }
}
