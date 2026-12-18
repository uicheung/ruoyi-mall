package com.ruoyi.mall.config;

import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.common.PayMockProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 应用启动时初始化模拟支付开关：Redis 无 mall:pay:mock:switch 时写入配置的默认值。
 */
@Component
public class MallPaySwitchInitializer {

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private PayMockProperties properties;

    @PostConstruct
    public void init() {
        Object existing = redisCache.getCacheObject(MallConstants.PAY_SWITCH_KEY);
        if (existing == null) {
            String def = properties.getPay().getMockDefault();
            redisCache.setCacheObject(MallConstants.PAY_SWITCH_KEY,
                    def == null ? MallConstants.PAY_SUCCESS : def);
        }
    }
}
