package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("JobPost")
public class JobPost {

    @TableId(value = "JobID", type = IdType.AUTO)
    private Integer jobId;

    @TableField("UnitID")
    private Integer unitId;

    @TableField("Title")
    private String title;

    @TableField("JobType")
    private String jobType;

    @TableField("City")
    private String city;

    @TableField("Education")
    private String education;

    @TableField("SalaryMin")
    private Integer salaryMin;

    @TableField("SalaryMax")
    private Integer salaryMax;

    @TableField("Description")
    private String description;

    @TableField("Status")
    private Integer status;

    @TableField("ValidFrom")
    private LocalDateTime validFrom;

    @TableField("ValidUntil")
    private LocalDateTime validUntil;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;
}
