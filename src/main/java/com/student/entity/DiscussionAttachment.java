package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("DiscussionAttachment")
public class DiscussionAttachment {

    @TableId(value = "AttachmentID", type = IdType.AUTO)
    private Integer attachmentId;

    @TableField("TopicID")
    private Integer topicId;

    @TableField("ReplyID")
    private Integer replyId;

    @TableField("UploaderPersonID")
    private Integer uploaderPersonId;

    @TableField("FileName")
    private String fileName;

    @TableField("FileUrl")
    private String fileUrl;

    @TableField("FileKind")
    private String fileKind;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;
}
