package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("Interview")
public class Interview {

    @TableId(value = "InterviewID", type = IdType.AUTO)
    private Integer interviewId;

    @TableField("DeliveryID")
    private Integer deliveryId;

    @TableField("UnitID")
    private Integer unitId;

    @TableField("StudentID")
    private Integer studentId;

    @TableField("InterviewTime")
    private LocalDateTime interviewTime;

    @TableField("Location")
    private String location;

    @TableField("Note")
    private String note;

    @TableField("Status")
    private Integer status;

    @TableField("StudentAckAt")
    private LocalDateTime studentAckAt;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;
}
