package com.strayanimal.annotation;

import com.strayanimal.security.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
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
     * 切点不绑定注解参数：Spring AOP 在 `@within || @annotation` 组合切点下，
     * 按 @within 匹配时绑定的注解参数为 null，曾导致 classRole.value() NPE。
     * 因此改为在通知内通过反射解析注解。
     */
    @Around("@within(com.strayanimal.annotation.RequireRole) || @annotation(com.strayanimal.annotation.RequireRole)")
    public Object checkRole(ProceedingJoinPoint pjp) throws Throwable {
        String currentRole = SecurityUtil.getCurrentRole();

        if (currentRole == null) {
            log.warn("权限校验失败: 未登录用户尝试访问受保护方法 {}", pjp.getSignature().toShortString());
            throw new AccessDeniedException("请先登录");
        }

        String[] requiredRoles = resolveRequiredRoles(pjp);
        if (requiredRoles.length == 0) {
            return pjp.proceed();
        }

        if (!Arrays.asList(requiredRoles).contains(currentRole)) {
            log.warn("权限校验失败: 当前角色={}, 需要角色={}, 方法={}",
                currentRole, Arrays.toString(requiredRoles), pjp.getSignature().toShortString());
            throw new AccessDeniedException("权限不足，需要角色: " + Arrays.toString(requiredRoles));
        }

        log.debug("权限校验通过: 角色={}, 方法={}", currentRole, pjp.getSignature().toShortString());
        return pjp.proceed();
    }

    /**
     * 方法级 @RequireRole 优先于类级；反射均未找到时返回空数组（仅要求已登录）。
     */
    private String[] resolveRequiredRoles(ProceedingJoinPoint pjp) {
        Class<?> targetClass = pjp.getTarget().getClass();
        Method method = AopUtils.getMostSpecificMethod(
            ((MethodSignature) pjp.getSignature()).getMethod(), targetClass);

        RequireRole methodRole = AnnotatedElementUtils.findMergedAnnotation(method, RequireRole.class);
        if (methodRole != null) {
            return methodRole.value();
        }

        RequireRole classRole = AnnotatedElementUtils.findMergedAnnotation(targetClass, RequireRole.class);
        if (classRole != null) {
            return classRole.value();
        }

        return new String[0];
    }
}
