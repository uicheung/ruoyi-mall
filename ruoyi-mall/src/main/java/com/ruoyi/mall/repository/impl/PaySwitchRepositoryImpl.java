package com.ruoyi.mall.repository.impl;

import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.repository.PaySwitchRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

/**
 * 模拟支付开关生产实现：Redis String mall:pay:mock:switch。
 */
@Repository
public class PaySwitchRepositoryImpl implements PaySwitchRepository
{
    @Autowired
    private RedisCache redisCache;

    @Override
    public String getGlobal()
    {
        Object v = redisCache.getCacheObject(MallConstants.PAY_SWITCH_KEY);
        return v == null ? MallConstants.PAY_SUCCESS : v.toString();
    }

    @Override
    public void setGlobal(String mode)
    {
        redisCache.setCacheObject(MallConstants.PAY_SWITCH_KEY, mode);
    }
}
