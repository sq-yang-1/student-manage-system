package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.OperationAudit;
import com.student.mapper.OperationAuditMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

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
        appendRequestContext(audit);
        audit.setCreatedAt(LocalDateTime.now());
        this.save(audit);
    }

    private void appendRequestContext(OperationAudit audit) {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return;
        }
        HttpServletRequest request = attrs.getRequest();
        if (request == null) {
            return;
        }
        audit.setRequestUri(request.getRequestURI());
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.trim().isEmpty()) {
            String firstIp = forwardedFor.split(",")[0].trim();
            audit.setClientIp(firstIp);
        } else {
            audit.setClientIp(request.getRemoteAddr());
        }
        Object traceIdAttr = request.getAttribute("traceId");
        String traceId = traceIdAttr == null ? request.getHeader("X-Trace-Id") : String.valueOf(traceIdAttr);
        audit.setTraceId(traceId);
    }
}
