package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.StuInfo;
import com.student.mapper.StuInfoMapper;
import org.springframework.stereotype.Service;

@Service
public class StuInfoService extends ServiceImpl<StuInfoMapper, StuInfo> {
}

