package com.strayanimal.annotation;

import com.strayanimal.security.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * 权限校验切面
 */
@Slf4j
@Aspect
@Component
public class RequireRoleAspect {

    /**
     * 支持类级别与方法级别的 @RequireRole 校验。
     * 方法级注解优先于类级注解。
     */
    @Around("@within(requireRole) || @annotation(requireRole)")
    public Object checkRole(ProceedingJoinPoint pjp, RequireRole requireRole) throws Throwable {
        String currentRole = SecurityUtil.getCurrentRole();

        if (currentRole == null) {
            log.warn("权限校验失败: 未登录用户尝试访问受保护方法");
            throw new AccessDeniedException("请先登录");
        }

        String[] requiredRoles = resolveRequiredRoles(pjp, requireRole);
        boolean hasPermission = Arrays.asList(requiredRoles).contains(currentRole);

        if (!hasPermission) {
            log.warn("权限校验失败: 当前角色={}, 需要角色={}", currentRole, Arrays.toString(requiredRoles));
            throw new AccessDeniedException("权限不足，需要角色: " + Arrays.toString(requiredRoles));
        }

        log.debug("权限校验通过: 角色={}", currentRole);
        return pjp.proceed();
    }

    /**
     * 优先读取方法级 @RequireRole，无则回退到类级。
     */
    private String[] resolveRequiredRoles(ProceedingJoinPoint pjp, RequireRole classRole) {
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        Method method = signature.getMethod();
        RequireRole methodRole = method.getAnnotation(RequireRole.class);
        return methodRole != null ? methodRole.value() : classRole.value();
    }
}