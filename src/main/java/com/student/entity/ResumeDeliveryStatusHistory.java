package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ResumeDeliveryStatusHistory")
public class ResumeDeliveryStatusHistory {

    @TableId(value = "HistoryID", type = IdType.AUTO)
    private Integer historyId;

    @TableField("DeliveryID")
    private Integer deliveryId;

    @TableField("FromStatus")
    private Integer fromStatus;

    @TableField("ToStatus")
    private Integer toStatus;

    @TableField("OperatorPersonID")
    private Integer operatorPersonId;

    @TableField("OperatorStyle")
    private Integer operatorStyle;

    @TableField("Remark")
    private String remark;

    @TableField("CreatedAt")
    private LocalDateTime createdAt;
}
