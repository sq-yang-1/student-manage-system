package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("JobBehavior")
public class JobBehavior {

    @TableId(value = "BehaviorID", type = IdType.AUTO)
    private Integer behaviorId;

    @TableField("StudentID")
    private Integer studentId;

    @TableField("JobID")
    private Integer jobId;

    @TableField("UnitID")
    private Integer unitId;

    @TableField("BehaviorType")
    private String behaviorType;

    @TableField("Source")
    private String source;

    @TableField("SourceRank")
    private Integer sourceRank;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;
}
