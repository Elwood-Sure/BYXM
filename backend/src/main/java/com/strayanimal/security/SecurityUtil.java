package com.strayanimal.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * 安全上下文工具类
 */
public class SecurityUtil {

    private SecurityUtil() {
    }

    /**
     * 获取当前登录用户 ID
     */
    public static Long getCurrentUserId() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
            .filter(Authentication::isAuthenticated)
            .map(auth -> {
                Object principal = auth.getPrincipal();
                if (principal instanceof Long) {
                    return (Long) principal;
                }
                return null;
            })
            .orElse(null);
    }

    /**
     * 获取当前登录用户名
     */
    public static String getCurrentUsername() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
            .filter(Authentication::isAuthenticated)
            .map(auth -> {
                Object details = auth.getDetails();
                if (details instanceof String) {
                    return (String) details;
                }
                return auth.getName();
            })
            .orElse(null);
    }

    /**
     * 获取当前用户角色
     */
    public static String getCurrentRole() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
            .filter(Authentication::isAuthenticated)
            .flatMap(auth -> auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst())
            .map(role -> role.replace("ROLE_", ""))
            .orElse(null);
    }
}