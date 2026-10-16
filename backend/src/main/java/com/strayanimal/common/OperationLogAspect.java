package com.strayanimal.common;

import com.strayanimal.entity.OperationLog;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

/**
 * 操作日志切面
 * 通过 @LogOperation 注解标记需要记录日志的方法，自动写入操作日志表
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final OperationLogService operationLogService;

    @AfterReturning("@annotation(com.strayanimal.common.LogOperation)")
    public void logOperation(JoinPoint joinPoint) {
        doLog(joinPoint, true, null);
    }

    @AfterThrowing(value = "@annotation(com.strayanimal.common.LogOperation)", throwing = "ex")
    public void logOperationFailure(JoinPoint joinPoint, Throwable ex) {
        doLog(joinPoint, false, ex);
    }

    private void doLog(JoinPoint joinPoint, boolean success, Throwable ex) {
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            LogOperation logOperation = method.getAnnotation(LogOperation.class);

            Long userId = SecurityUtil.getCurrentUserId();
            String username = SecurityUtil.getCurrentUsername();

            // 从方法参数中提取目标 ID（@PathVariable Long id / userId）
            Long targetId = extractTargetId(signature, joinPoint);

            OperationLog entity = new OperationLog();
            entity.setUserId(userId);
            entity.setUsername(username);
            entity.setAction(logOperation.action());
            entity.setTargetType(logOperation.targetType());
            entity.setTargetId(targetId);
            entity.setDetail((success ? "[操作] " : "[失败] ") + logOperation.action()
                    + " | 目标: " + logOperation.targetType()
                    + (targetId != null ? "#" + targetId : "")
                    + (ex != null ? " | 异常: " + ex.getMessage() : ""));
            entity.setIpAddress(getClientIp());
            entity.setCreateTime(LocalDateTime.now());

            operationLogService.save(entity);
            log.info("操作日志已记录: userId={}, action={}, targetType={}, targetId={}, success={}",
                    userId, logOperation.action(), logOperation.targetType(), targetId, success);
        } catch (Exception e) {
            log.error("操作日志记录失败: ", e);
        }
    }

    /**
     * 获取客户端 IP。优先取 X-Forwarded-For（Nginx 反代场景），否则取实际远端地址。
     */
    private String getClientIp() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (StringUtils.hasText(forwarded)) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 从方法参数中提取目标业务记录 ID（支持 @PathVariable Long id / Long userId）
     */
    private Long extractTargetId(MethodSignature signature, JoinPoint joinPoint) {
        String[] paramNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();
        if (paramNames == null || args == null) {
            return null;
        }
        for (int i = 0; i < paramNames.length && i < args.length; i++) {
            String name = paramNames[i];
            Object arg = args[i];
            if (("id".equals(name) || "userId".equals(name)) && arg instanceof Long) {
                return (Long) arg;
            }
        }
        return null;
    }
}
