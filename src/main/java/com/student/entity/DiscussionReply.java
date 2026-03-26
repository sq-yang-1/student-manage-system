package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("DiscussionReply")
public class DiscussionReply {

    @TableId(value = "ReplyID", type = IdType.AUTO)
    private Integer replyId;

    @TableField("TopicID")
    private Integer topicId;

    @TableField("AuthorPersonID")
    private Integer authorPersonId;

    @TableField("AuthorStyle")
    private Integer authorStyle;

    @TableField("Content")
    private String content;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;
}
