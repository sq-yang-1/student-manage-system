package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("RecommendationSnapshot")
public class RecommendationSnapshot {

    @TableId(value = "SnapshotID", type = IdType.AUTO)
    private Integer snapshotId;

    @TableField("StudentID")
    private Integer studentId;

    @TableField("JobID")
    private Integer jobId;

    @TableField("ContentScore")
    private Double contentScore;

    @TableField("CollaborativeScore")
    private Double collaborativeScore;

    @TableField("OfflineScore")
    private Double offlineScore;

    @TableField("OnlineScore")
    private Double onlineScore;

    @TableField("FinalScore")
    private Double finalScore;

    @TableField("ReasonSummary")
    private String reasonSummary;

    @TableField("UpdatedAt")
    private LocalDateTime updatedAt;
}
