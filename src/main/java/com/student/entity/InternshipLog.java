package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("InternshipLog")
public class InternshipLog {

    @TableId(value = "LogID", type = IdType.AUTO)
    private Integer logId;

    @TableField("StudentID")
    private Integer studentId;

    @TableField("UnitID")
    private Integer unitId;

    @TableField("LogDate")
    private LocalDate logDate;

    @TableField("Title")
    private String title;

    @TableField("Content")
    private String content;

    @TableField("WorkHours")
    private Integer workHours;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;
}
