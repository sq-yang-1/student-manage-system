package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.Unit;
import com.student.mapper.UnitMapper;
import org.springframework.stereotype.Service;

@Service
public class UnitService extends ServiceImpl<UnitMapper, Unit> {
    public boolean existsByUnitName(String unitName) {
        return this.exists(new LambdaQueryWrapper<Unit>().eq(Unit::getUnitName, unitName));
    }
}

