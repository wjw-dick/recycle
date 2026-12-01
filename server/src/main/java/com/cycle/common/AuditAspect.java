package com.cycle.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Arrays;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    @AfterReturning(pointcut = "@annotation(audit)", returning = "result")
    public void afterReturning(JoinPoint joinPoint, Audit audit, Object result) {
        LoginUser user = AuthContext.get();
        if (user == null) {
            return;
        }
        try {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
            String args = objectMapper.writeValueAsString(Arrays.stream(joinPoint.getArgs())
                    .filter(a -> !(a instanceof jakarta.servlet.http.HttpServletRequest)
                            && !(a instanceof jakarta.servlet.http.HttpServletResponse))
                    .toList());
            args = args.replaceAll("(?i)\"password\"\\s*:\\s*\"[^\"]*\"", "\"password\":\"***\"");
            if (args.length() > 900) {
                args = args.substring(0, 900);
            }
            String detail = request.getMethod() + " " + request.getRequestURI() + " " + args;
            String ip = request.getRemoteAddr();
            if ("PLATFORM".equals(user.getUserType())) {
                jdbcTemplate.update("insert into platform_audit(operator, module, action, detail, ip, created_at) values(?,?,?,?,?,?)",
                        user.getUsername(), audit.module(), audit.action(), detail, ip, LocalDateTime.now());
            } else {
                jdbcTemplate.update("insert into t_audit(tenant_id, operator, module, action, detail, ip, created_at) values(?,?,?,?,?,?,?)",
                        user.getTenantId(), user.getUsername(), audit.module(), audit.action(), detail, ip, LocalDateTime.now());
            }
        } catch (Exception e) {
            log.warn("审计日志写入失败: {}", e.getMessage());
        }
    }
}
