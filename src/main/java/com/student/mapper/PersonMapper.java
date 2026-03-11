package com.student.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.student.entity.Person;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PersonMapper extends BaseMapper<Person> {
    
    @Select("SELECT COUNT(*) FROM Person")
    long countAll();
    
    @Select("SELECT PersonID, Name, Mail, Style FROM Person ORDER BY PersonID LIMIT #{offset}, #{limit}")
    List<Person> selectPage(@Param("offset") int offset, @Param("limit") int limit);
}

