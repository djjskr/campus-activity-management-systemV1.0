package com.example.campusactivity.aspect;

import com.example.campusactivity.entity.OperationLog;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import com.example.campusactivity.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;

/**
 * 记录敏感操作的执行人、请求、结果和耗时。业务方法失败时仍通过独立事务写入失败日志。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final OperationLogService operationLogService;

    @Around("@annotation(operation)")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog operation) throws Throwable {
        long start = System.nanoTime();
        String result = "SUCCESS";
        String error = null;
        try {
            return joinPoint.proceed();
        } catch (Throwable throwable) {
            result = "FAIL";
            error = throwable.getMessage();
            throw throwable;
        } finally {
            try {
                LoginUser current = SecurityUtils.currentUser();
                OperationLog entity = new OperationLog();
                entity.setOperatorId(current == null ? null : current.id());
                entity.setOperatorName(current == null ? extractUsername(joinPoint.getArgs()) : current.username());
                entity.setRole(current == null ? null : current.role());
                entity.setModule(operation.module());
                entity.setAction(operation.action());
                entity.setResult(result);
                entity.setErrorMessage(truncate(error, 500));
                entity.setDurationMs((System.nanoTime() - start) / 1_000_000L);
                fillRequest(entity);
                operationLogService.record(entity);
            } catch (Exception ex) {
                log.warn("记录操作日志失败: {}", ex.getMessage());
            }
        }
    }

    private void fillRequest(OperationLog entity) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return;
        }
        HttpServletRequest request = attributes.getRequest();
        entity.setRequestMethod(request.getMethod());
        entity.setRequestUri(request.getRequestURI());
        String forwarded = request.getHeader("X-Forwarded-For");
        entity.setIp(StringUtils.hasText(forwarded)
                ? forwarded.split(",")[0].trim()
                : request.getRemoteAddr());
    }

    private String extractUsername(Object[] args) {
        if (args == null) {
            return "匿名";
        }
        for (Object arg : args) {
            if (arg == null) {
                continue;
            }
            try {
                Method usernameMethod = arg.getClass().getMethod("username");
                Object username = usernameMethod.invoke(arg);
                if (username != null) {
                    return String.valueOf(username);
                }
            } catch (ReflectiveOperationException ignored) {
                // 参数不提供 username 时继续寻找。
            }
        }
        return "匿名";
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
