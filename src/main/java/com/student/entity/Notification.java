package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("Notification")
public class Notification {

    @TableId(value = "NotificationID", type = IdType.AUTO)
    private Integer notificationId;

    @TableField("PersonID")
    private Integer personId;

    @TableField("Type")
    private String type;

    @TableField("Title")
    private String title;

    @TableField("Content")
    private String content;

    @TableField("IsRead")
    private Integer isRead;

    @TableField("RefType")
    private String refType;

    @TableField("RefID")
    private Integer refId;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("ReadAt")
    private LocalDateTime readAt;
}
