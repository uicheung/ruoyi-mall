package com.ruoyi.mall.cache;

/**
 * 商品详情缓存参数，由 MallProductionConfig 组装后注入。
 */
public class MallProductCacheProperties
{
    /** 逻辑过期时间：30min */
    private long logicExpireSeconds = 1800;
    /** 物理 TTL 缓冲：3h */
    private long physicalBufferSeconds = 10800;
    /** 随机抖动范围：0~300s */
    private int ttlJitterSeconds = 300;
    /** 库存投影 TTL：10s */
    private long stockTtlSeconds = 10;
    private int stockTtlJitterSeconds = 3;
    /** 空值缓存 TTL：60s */
    private long nilTtlSeconds = 60;
    private int nilTtlJitterSeconds = 10;
    /** 列表 id 集合 TTL：5min */
    private long listTtlSeconds = 300;
    /** 分布式锁持有超时：4s */
    private long lockTimeoutMs = 4000;
    /** 等锁最长时间：400ms */
    private long lockWaitMs = 400;
    /** 延迟双删延时：400ms */
    private long doubleDeleteDelayMs = 400;
    /** 连续失败次数触发降级 */
    private int degradeThreshold = 5;
    /** 降级冷却时间：30s */
    private long degradeCooldownMs = 30000;
    /** 本地回源信号量许可数 */
    private int dbSemaphorePermits = 50;
    /** 单次批量回源上限 */
    private int batchLimit = 500;

    public long getLogicExpireSeconds()
    {
        return logicExpireSeconds;
    }

    public void setLogicExpireSeconds(long logicExpireSeconds)
    {
        this.logicExpireSeconds = logicExpireSeconds;
    }

    public long getPhysicalBufferSeconds()
    {
        return physicalBufferSeconds;
    }

    public void setPhysicalBufferSeconds(long physicalBufferSeconds)
    {
        this.physicalBufferSeconds = physicalBufferSeconds;
    }

    public int getTtlJitterSeconds()
    {
        return ttlJitterSeconds;
    }

    public void setTtlJitterSeconds(int ttlJitterSeconds)
    {
        this.ttlJitterSeconds = ttlJitterSeconds;
    }

    public long getStockTtlSeconds()
    {
        return stockTtlSeconds;
    }

    public void setStockTtlSeconds(long stockTtlSeconds)
    {
        this.stockTtlSeconds = stockTtlSeconds;
    }

    public int getStockTtlJitterSeconds()
    {
        return stockTtlJitterSeconds;
    }

    public void setStockTtlJitterSeconds(int stockTtlJitterSeconds)
    {
        this.stockTtlJitterSeconds = stockTtlJitterSeconds;
    }

    public long getNilTtlSeconds()
    {
        return nilTtlSeconds;
    }

    public void setNilTtlSeconds(long nilTtlSeconds)
    {
        this.nilTtlSeconds = nilTtlSeconds;
    }

    public int getNilTtlJitterSeconds()
    {
        return nilTtlJitterSeconds;
    }

    public void setNilTtlJitterSeconds(int nilTtlJitterSeconds)
    {
        this.nilTtlJitterSeconds = nilTtlJitterSeconds;
    }

    public long getListTtlSeconds()
    {
        return listTtlSeconds;
    }

    public void setListTtlSeconds(long listTtlSeconds)
    {
        this.listTtlSeconds = listTtlSeconds;
    }

    public long getLockTimeoutMs()
    {
        return lockTimeoutMs;
    }

    public void setLockTimeoutMs(long lockTimeoutMs)
    {
        this.lockTimeoutMs = lockTimeoutMs;
    }

    public long getLockWaitMs()
    {
        return lockWaitMs;
    }

    public void setLockWaitMs(long lockWaitMs)
    {
        this.lockWaitMs = lockWaitMs;
    }

    public long getDoubleDeleteDelayMs()
    {
        return doubleDeleteDelayMs;
    }

    public void setDoubleDeleteDelayMs(long doubleDeleteDelayMs)
    {
        this.doubleDeleteDelayMs = doubleDeleteDelayMs;
    }

    public int getDegradeThreshold()
    {
        return degradeThreshold;
    }

    public void setDegradeThreshold(int degradeThreshold)
    {
        this.degradeThreshold = degradeThreshold;
    }

    public long getDegradeCooldownMs()
    {
        return degradeCooldownMs;
    }

    public void setDegradeCooldownMs(long degradeCooldownMs)
    {
        this.degradeCooldownMs = degradeCooldownMs;
    }

    public int getDbSemaphorePermits()
    {
        return dbSemaphorePermits;
    }

    public void setDbSemaphorePermits(int dbSemaphorePermits)
    {
        this.dbSemaphorePermits = dbSemaphorePermits;
    }

    public int getBatchLimit()
    {
        return batchLimit;
    }

    public void setBatchLimit(int batchLimit)
    {
        this.batchLimit = batchLimit;
    }
}
