package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ResumeDelivery")
public class ResumeDelivery {

    @TableId(value = "DeliveryID", type = IdType.AUTO)
    private Integer deliveryId;

    @TableField("StudentID")
    private Integer studentId;

    @TableField("UnitID")
    private Integer unitId;

    @TableField("FileID")
    private Integer fileId;

    @TableField("Note")
    private String note;

    /**
     * 0=投递中,1=已查看,2=面试中,3=已录用,4=已淘汰,5=已撤回
     */
    @TableField("Status")
    private Integer status;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;
}
