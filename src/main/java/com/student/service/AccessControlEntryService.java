package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.AccessControlEntry;
import com.student.mapper.AccessControlEntryMapper;
import org.springframework.stereotype.Service;

@Service
public class AccessControlEntryService extends ServiceImpl<AccessControlEntryMapper, AccessControlEntry> {
}
