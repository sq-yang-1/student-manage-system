package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("Person")
public class Person {

    @TableId(value = "PersonID", type = IdType.AUTO)
    private Integer personId;

    @TableField("Name")
    private String name;

    @TableField("Password")
    private String password;

    @TableField("Mail")
    private String mail;

    /**
     * 用户类型：1普通用户，2管理员
     */
    @TableField("Style")
    private Integer style;
}

