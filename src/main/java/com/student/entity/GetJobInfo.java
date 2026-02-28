package com.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("GetJobInfo")
public class GetJobInfo {

    @TableId(value = "GetJobInfoID", type = IdType.AUTO)
    private Integer getJobInfoId;

    @TableField("PersonID")
    private Integer personId;

    @TableField("Name")
    private String name;

    @TableField("Sex")
    private String sex;

    @TableField("Email")
    private String email;

    @TableField("Phone")
    private String phone;

    @TableField("Address")
    private String address;

    @TableField("AddrNum")
    private String addrNum;

    @TableField("Education")
    private String education;

    @TableField("Strong")
    private String strong;

    @TableField("Experience")
    private String experience;

    @TableField("Introduction")
    private String introduction;

    @TableField("Type")
    private String type;

    @TableField("WorkPosition")
    private String workPosition;

    @TableField("WorkCity")
    private String workCity;

    @TableField("Wage")
    private String wage;

    @TableField("Other")
    private String other;

    public Integer getGetJobInfoId() {
        return getJobInfoId;
    }

    public void setGetJobInfoId(Integer getJobInfoId) {
        this.getJobInfoId = getJobInfoId;
    }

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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getAddrNum() {
        return addrNum;
    }

    public void setAddrNum(String addrNum) {
        this.addrNum = addrNum;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    public String getStrong() {
        return strong;
    }

    public void setStrong(String strong) {
        this.strong = strong;
    }

    public String getExperience() {
        return experience;
    }

    public void setExperience(String experience) {
        this.experience = experience;
    }

    public String getIntroduction() {
        return introduction;
    }

    public void setIntroduction(String introduction) {
        this.introduction = introduction;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getWorkPosition() {
        return workPosition;
    }

    public void setWorkPosition(String workPosition) {
        this.workPosition = workPosition;
    }

    public String getWorkCity() {
        return workCity;
    }

    public void setWorkCity(String workCity) {
        this.workCity = workCity;
    }

    public String getWage() {
        return wage;
    }

    public void setWage(String wage) {
        this.wage = wage;
    }

    public String getOther() {
        return other;
    }

    public void setOther(String other) {
        this.other = other;
    }
}

