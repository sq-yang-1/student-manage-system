package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("DiscussionTopic")
public class DiscussionTopic {

    @TableId(value = "TopicID", type = IdType.AUTO)
    private Integer topicId;

    @TableField("AuthorPersonID")
    private Integer authorPersonId;

    @TableField("AuthorStyle")
    private Integer authorStyle;

    @TableField("Title")
    private String title;

    @TableField("Content")
    private String content;

    @TableField("Status")
    private String status;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;

    @TableField("ResolvedAt")
    private LocalDateTime resolvedAt;
}
