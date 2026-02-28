package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("StuInfo")
public class StuInfo {

    /**
     * 用户ID（通常与 Person.PersonID 对应）
     */
    @TableId(value = "PersonID", type = IdType.INPUT)
    private Integer personId;

    @TableField("Name")
    private String name;

    @TableField("Sex")
    private String sex;

    /**
     * 学号
     */
    @TableField("No")
    private String no;

    /**
     * 班级（字段名为 Class，避免 Java 关键字冲突）
     */
    @TableField("Class")
    private String className;

    @TableField("Grade")
    private String grade;

    /**
     * 学院
     */
    @TableField("Col")
    private String col;

    @TableField("Teacher")
    private String teacher;

    public Integer getPersonId() {
        return personId;
    }

    public void setPersonId(Integer personId) {
        this.personId = personId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }

    public String getNo() {
        return no;
    }

    public void setNo(String no) {
        this.no = no;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getCol() {
        return col;
    }

    public void setCol(String col) {
        this.col = col;
    }

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher;
    }
}

