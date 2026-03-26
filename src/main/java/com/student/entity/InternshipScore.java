package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("InternshipScore")
public class InternshipScore {

    @TableId(value = "ScoreID", type = IdType.AUTO)
    private Integer scoreId;

    @TableField("StudentID")
    private Integer studentId;

    @TableField("UnitID")
    private Integer unitId;

    @TableField("AttendanceScore")
    private Integer attendanceScore;

    @TableField("SkillScore")
    private Integer skillScore;

    @TableField("AttitudeScore")
    private Integer attitudeScore;

    @TableField("ReportScore")
    private Integer reportScore;

    @TableField("FinalScore")
    private Double finalScore;

    @TableField("Comment")
    private String comment;

    @TableField("EvaluatorPersonID")
    private Integer evaluatorPersonId;

    @TableField("EvaluatorStyle")
    private Integer evaluatorStyle;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;
}
