package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("AccessControlEntry")
public class AccessControlEntry {

    @TableId(value = "EntryID", type = IdType.AUTO)
    private Integer entryId;

    @TableField("PersonID")
    private Integer personId;

    @TableField("TargetCode")
    private String targetCode;

    @TableField("AclState")
    private Integer aclState;

    @TableField("AclAdminUserState")
    private Integer aclAdminUserState;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;
}
