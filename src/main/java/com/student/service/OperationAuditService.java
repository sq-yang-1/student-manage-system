package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.OperationAudit;
import com.student.mapper.OperationAuditMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class OperationAuditService extends ServiceImpl<OperationAuditMapper, OperationAudit> {

    public void record(
            Integer operatorPersonId,
            Integer operatorStyle,
            String action,
            String targetType,
            Integer targetId,
            String detail
    ) {
        OperationAudit audit = new OperationAudit();
        audit.setOperatorPersonId(operatorPersonId);
        audit.setOperatorStyle(operatorStyle);
        audit.setAction(action);
        audit.setTargetType(targetType);
        audit.setTargetId(targetId);
        audit.setDetail(detail);
        audit.setCreatedAt(LocalDateTime.now());
        this.save(audit);
    }
}
