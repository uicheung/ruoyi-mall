package com.ruoyi.mall.config;

import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.mall.common.MallConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 会员登录态服务：签发/校验/续期独立 member token。
 * 以 "mall:" 前缀 + Redis key 前缀与管理端 sys_user 令牌隔离，30min 滑动续期。
 */
@Service
public class MallMemberTokenService {

    /** 30 分钟（秒） */
    private static final long EXPIRE_SECONDS = 30L * 60L;

    @Autowired
    private RedisCache redisCache;

    /** 签发 token（格式 mall:<uuid>），写入 Redis */
    public String createToken(long memberId) {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String token = MallConstants.KEY_PREFIX + uuid;
        redisCache.setCacheObject(tokenKey(token), memberId, (int) EXPIRE_SECONDS, TimeUnit.SECONDS);
        return token;
    }

    /** 校验 token，返回 memberId；无效返回 null */
    public Long verify(String token) {
        if (token == null || !token.startsWith(MallConstants.KEY_PREFIX)) {
            return null;
        }
        Object v = redisCache.getCacheObject(tokenKey(token));
        if (v == null) return null;
        // 滑动续期
        redisCache.expire(tokenKey(token), EXPIRE_SECONDS, TimeUnit.SECONDS);
        return Long.valueOf(v.toString());
    }

    /** 退出登录：删除 token */
    public void remove(String token) {
        if (token != null && token.startsWith(MallConstants.KEY_PREFIX)) {
            redisCache.deleteObject(tokenKey(token));
        }
    }

    private String tokenKey(String token) {
        return MallConstants.MEMBER_TOKEN_KEY_PREFIX + token.substring(MallConstants.KEY_PREFIX.length());
    }
}
