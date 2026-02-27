package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.Person;
import com.student.mapper.PersonMapper;
import org.springframework.stereotype.Service;

@Service
public class PersonService extends ServiceImpl<PersonMapper, Person> {
}

