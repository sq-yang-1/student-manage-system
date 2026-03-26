package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.GetJobInfo;
import com.student.mapper.GetJobInfoMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class GetJobInfoService extends ServiceImpl<GetJobInfoMapper, GetJobInfo> {

    public GetJobInfo ensureStudentProfile(Integer personId, String name, String email, String sex) {
        GetJobInfo info = this.getOne(new LambdaQueryWrapper<GetJobInfo>()
                .eq(GetJobInfo::getPersonId, personId)
                .last("LIMIT 1"));
        if (info == null) {
            info = new GetJobInfo();
            info.setPersonId(personId);
        }

        if (!StringUtils.hasText(info.getName())) {
            info.setName(name);
        }
        if (!StringUtils.hasText(info.getEmail())) {
            info.setEmail(email);
        }
        if (!StringUtils.hasText(info.getSex())) {
            info.setSex(sex);
        }

        if (info.getGetJobInfoId() == null) {
            this.save(info);
        } else {
            this.updateById(info);
        }
        return info;
    }
}
