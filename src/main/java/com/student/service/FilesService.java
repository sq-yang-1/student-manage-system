package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.Files;
import com.student.mapper.FilesMapper;
import org.springframework.stereotype.Service;

@Service
public class FilesService extends ServiceImpl<FilesMapper, Files> {
}

