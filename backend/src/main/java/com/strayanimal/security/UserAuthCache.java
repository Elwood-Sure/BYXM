package com.strayanimal.security;

import com.strayanimal.entity.User;
import com.strayanimal.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 鉴权用用户状态缓存：JWT 过滤器回查用户状态/角色，避免每请求打库。
 * 仅缓存 60s；禁用/改密/改角色后必须 evict。
 */
@Component
@RequiredArgsConstructor
public class UserAuthCache {

    private final UserMapper userMapper;
    private final StringRedisTemplate redisTemplate;

    private static final String KEY_PREFIX = "auth:user:";
    private static final String NONE = "__NONE__";
    private static final long TTL_SECONDS = 60;

    public User get(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            String cached = redisTemplate.opsForValue().get(KEY_PREFIX + userId);
            if (NONE.equals(cached)) {
                return null;
            }
        } catch (Exception ignored) {
            // Redis 不可用时降级直查库
        }
        User user = userMapper.selectById(userId);
        try {
            if (user == null) {
                redisTemplate.opsForValue().set(KEY_PREFIX + userId, NONE, TTL_SECONDS, TimeUnit.SECONDS);
            } else {
                redisTemplate.opsForValue().set(KEY_PREFIX + userId, String.valueOf(user.getId()), TTL_SECONDS, TimeUnit.SECONDS);
            }
        } catch (Exception ignored) {
        }
        return user;
    }

    public void evict(Long userId) {
        if (userId == null) {
            return;
        }
        try {
            redisTemplate.delete(KEY_PREFIX + userId);
        } catch (Exception ignored) {
        }
    }
}
