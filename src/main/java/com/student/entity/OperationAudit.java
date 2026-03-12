package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("OperationAudit")
public class OperationAudit {

    @TableId(value = "AuditID", type = IdType.AUTO)
    private Integer auditId;

    @TableField("OperatorPersonID")
    private Integer operatorPersonId;

    @TableField("OperatorStyle")
    private Integer operatorStyle;

    @TableField("Action")
    private String action;

    @TableField("TargetType")
    private String targetType;

    @TableField("TargetID")
    private Integer targetId;

    @TableField("Detail")
    private String detail;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;
}
