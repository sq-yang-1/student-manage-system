package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.Person;
import com.student.mapper.PersonMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PersonService extends ServiceImpl<PersonMapper, Person> {

    public boolean existsByName(String name) {
        return this.exists(new LambdaQueryWrapper<Person>().eq(Person::getName, name));
    }

    // 在PersonService.java中添加
    public List<Person> listByStyle(Integer style) {
        return this.list(new LambdaQueryWrapper<Person>().eq(Person::getStyle, style));
    }
    
    // 添加分页查询方法
    public Map<String, Object> pageUsers(int page, int size) {
        int offset = (page - 1) * size;
        
        // 获取总数
        long total = this.getBaseMapper().countAll();
        
        // 分页查询
        List<Person> users = this.getBaseMapper().selectPage(offset, size);
        
        // 计算总页数
        int totalPages = (int) Math.ceil((double) total / size);
        
        Map<String, Object> result = new HashMap<>();
        result.put("users", users);
        result.put("total", total);
        result.put("totalPages", totalPages);
        result.put("currentPage", page);
        result.put("pageSize", size);
        
        return result;
    }
}

