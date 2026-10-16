package com.strayanimal.security;

import com.strayanimal.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

/**
 * JWT 认证过滤器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final JwtTokenManager jwtTokenManager;
    private final ObjectMapper objectMapper;
    private final UserAuthCache userAuthCache;

    private static final String[] PUBLIC_PATHS = {
            "/api/public/",
            "/api/auth/",
            "/api/animals",
            "/v3/api-docs",
            "/doc.html",
            "/webjars/"
    };

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestURI = request.getRequestURI();
        boolean publicPath = isPublicPath(requestURI);

        String token = extractToken(request);
        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!jwtUtil.validateToken(token)) {
            if (publicPath) {
                // 公开路径：忽略无效 token，按匿名继续放行
                filterChain.doFilter(request, response);
            } else {
                responseUnauthorized(response, "token已过期或无效，请重新登录");
            }
            return;
        }

        // Redis 黑名单检查：已登出（token 失效管理）的令牌即使签名有效也拒绝
        boolean blacklisted = false;
        try {
            blacklisted = jwtTokenManager.isBlacklisted(token);
        } catch (Exception e) {
            log.warn("Redis 黑名单查询异常，按未登出处理: {}", e.getMessage());
        }
        if (blacklisted) {
            if (publicPath) {
                filterChain.doFilter(request, response);
            } else {
                responseUnauthorized(response, "当前令牌已注销，请重新登录");
            }
            return;
        }

        try {
            Long userId = jwtUtil.getUserIdFromToken(token);
            io.jsonwebtoken.Claims claims = jwtUtil.parseToken(token);
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);

            // 回查用户：禁用/删除/降权后旧 token 立即失效（相对 24h 过期）
            com.strayanimal.entity.User dbUser = userAuthCache.get(userId);
            if (dbUser == null || !"正常".equals(dbUser.getStatus())) {
                if (publicPath) {
                    filterChain.doFilter(request, response);
                } else {
                    responseUnauthorized(response, "账号不可用，请重新登录");
                }
                return;
            }
            // 角色以库为准，防止降权后旧 token 仍带高角色
            role = dbUser.getRole();
            username = dbUser.getUsername();
            userId = dbUser.getId();

            SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userId, null, Collections.singleton(authority));
            authentication.setDetails(username);

            SecurityContextHolder.getContext().setAuthentication(authentication);
            log.debug("JWT 认证成功: userId={}, username={}, role={}", userId, username, role);
        } catch (Exception e) {
            log.error("JWT 认证失败: ", e);
            if (publicPath) {
                filterChain.doFilter(request, response);
            } else {
                responseUnauthorized(response, "token解析失败");
            }
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isPublicPath(String requestURI) {
        for (String publicPath : PUBLIC_PATHS) {
            if (requestURI.startsWith(publicPath)) {
                return true;
            }
        }
        return false;
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    private void responseUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(401, message)));
    }
}