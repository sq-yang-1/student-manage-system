package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("PersonRoleAssignment")
public class PersonRoleAssignment {

    @TableId(value = "AssignmentID", type = IdType.AUTO)
    private Integer assignmentId;

    @TableField("PersonID")
    private Integer personId;

    @TableField("RoleCode")
    private Integer roleCode;

    @TableField("Priority")
    private Integer priority;

    @TableField("IsPrimaryRole")
    private Integer isPrimaryRole;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;
}
