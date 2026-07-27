package cn.byp.trigger.service;

import cn.byp.infrastructure.redis.IRedisService;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * 轻量服务端会话。身份由不可猜测令牌解析，业务接口不再信任前端传入的 userId。
 */
@Service
public class AuthSessionService {

    private static final String KEY_PREFIX = "groupdeal:auth:session:";
    private static final long EXPIRE_MILLIS = 7L * 24 * 60 * 60 * 1000;

    @Resource
    private IRedisService redisService;

    public String create(String userId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        redisService.setValue(KEY_PREFIX + token, userId, EXPIRE_MILLIS);
        return token;
    }

    public String resolve(String token) {
        if (StringUtils.isBlank(token)) {
            return null;
        }
        Object userId = redisService.getValue(KEY_PREFIX + token);
        return userId == null ? null : String.valueOf(userId);
    }

    public boolean matches(String token, String userId) {
        String authenticated = resolve(token);
        return StringUtils.isNotBlank(authenticated) && authenticated.equals(userId);
    }
}
