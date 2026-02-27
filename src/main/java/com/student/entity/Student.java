package com.student.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.IdType;
import lombok.Data;

@Data
public class Student {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
}

