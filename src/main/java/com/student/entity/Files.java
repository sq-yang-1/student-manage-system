package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("Files")
public class Files {

    @TableId(value = "FileID", type = IdType.AUTO)
    private Integer fileId;

    @TableField("FileName")
    private String fileName;

    @TableField("FileUrl")
    private String fileUrl;

    @TableField("FileKind")
    private String fileKind;

    @TableField("PersonID")
    private String personId;
}

