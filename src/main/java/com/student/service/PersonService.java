package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.Person;
import com.student.mapper.PersonMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PersonService extends ServiceImpl<PersonMapper, Person> {

    public boolean existsByName(String name) {
        return this.exists(new LambdaQueryWrapper<Person>().eq(Person::getName, name));
    }

    // 在PersonService.java中添加
    public List<Person> listByStyle(Integer style) {
        return this.list(new LambdaQueryWrapper<Person>().eq(Person::getStyle, style));
    }

}

