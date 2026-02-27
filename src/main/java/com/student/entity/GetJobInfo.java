package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("GetJobInfo")
public class GetJobInfo {

    @TableId(value = "GetJobInfoID", type = IdType.AUTO)
    private Integer getJobInfoId;

    @TableField("PersonID")
    private Integer personId;

    @TableField("Name")
    private String name;

    @TableField("Sex")
    private String sex;

    @TableField("Email")
    private String email;

    @TableField("Phone")
    private String phone;

    @TableField("Address")
    private String address;

    @TableField("AddrNum")
    private String addrNum;

    @TableField("Education")
    private String education;

    @TableField("Strong")
    private String strong;

    @TableField("Experience")
    private String experience;

    @TableField("Introduction")
    private String introduction;

    @TableField("Type")
    private String type;

    @TableField("WorkPosition")
    private String workPosition;

    @TableField("WorkCity")
    private String workCity;

    @TableField("Wage")
    private String wage;

    @TableField("Other")
    private String other;
}

