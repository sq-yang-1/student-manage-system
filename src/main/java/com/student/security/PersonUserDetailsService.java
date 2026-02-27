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

    public PersonUserDetailsService(PersonService personService) {
        this.personService = personService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Person person = personService.getOne(
                new LambdaQueryWrapper<Person>().eq(Person::getName, username).last("LIMIT 1")
        );
        if (person == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        return new PersonPrincipal(person);
    }
}

