package com.strayanimal.security;

import com.strayanimal.common.RedisService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * JWT 令牌失效管理器（基于 Redis）。
 * <p>
 * 令牌失效管理策略：
 * <ul>
 *   <li>生成 token 时写入唯一标识 jti，登录成功后登记到 Redis（jti -> 用户ID）。</li>
 *   <li>登出时将 jti 加入黑名单，黑名单内的 token 将被认证过滤器拒绝。</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class JwtTokenManager {

    /** 有效 token 登记前缀 */
    private static final String TOKEN_PREFIX = "auth:token:";

    /** 登出黑名单前缀 */
    private static final String BLACKLIST_PREFIX = "auth:blacklist:";

    private final RedisService redisService;
    private final JwtUtil jwtUtil;

    /**
     * 登录成功后登记 token（供后续查询有效身份）。jti 作为 key 的一部分。
     */
    public void register(String token) {
        String jti = extractJti(token);
        if (jti == null) {
            return;
        }
        long ttlSeconds = getRemainingTtl(token);
        if (ttlSeconds > 0) {
            redisService.set(TOKEN_PREFIX + jti, jwtUtil.getUserIdFromToken(token).toString(), ttlSeconds);
        }
    }

    /**
     * 登出：将 token 加入黑名单，使其立刻失效。
     */
    public void blacklist(String token) {
        String jti = extractJti(token);
        if (jti == null) {
            return;
        }
        long ttlSeconds = getRemainingTtl(token);
        if (ttlSeconds > 0) {
            redisService.set(BLACKLIST_PREFIX + jti, "1", ttlSeconds);
        }
        // 删除原登记，避免冗余
        redisService.delete(TOKEN_PREFIX + jti);
    }

    /**
     * 判断 token 是否已在黑名单中。
     */
    public boolean isBlacklisted(String token) {
        String jti = extractJti(token);
        if (jti == null) {
            return false;
        }
        return redisService.hasKey(BLACKLIST_PREFIX + jti);
    }

    /**
     * 判断 token 是否已登记为有效 token（未在有效期内登记视为无效）。
     */
    public boolean isRegistered(String token) {
        String jti = extractJti(token);
        if (jti == null) {
            return false;
        }
        return redisService.hasKey(TOKEN_PREFIX + jti);
    }

    /**
     * 从 token 中提取 jti（由 JwtUtil.generateToken 写入 UUID）。
     */
    private String extractJti(String token) {
        try {
            Claims claims = jwtUtil.parseToken(token);
            return claims.getId();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 计算 token 剩余有效期（秒）。
     */
    private long getRemainingTtl(String token) {
        try {
            Claims claims = jwtUtil.parseToken(token);
            return TimeUnit.MILLISECONDS.toSeconds(Math.max(0,
                    claims.getExpiration().getTime() - System.currentTimeMillis()));
        } catch (Exception e) {
            return 0;
        }
    }
}