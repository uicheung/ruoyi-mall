package com.ruoyi.mall.cache;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 商品详情缓存线程安全计数器。
 */
public class MallProductCacheMetrics
{
    private final AtomicLong hit = new AtomicLong();
    private final AtomicLong miss = new AtomicLong();
    private final AtomicLong nullHit = new AtomicLong();
    private final AtomicLong logicExpireHit = new AtomicLong();
    private final AtomicLong lockTimeout = new AtomicLong();
    private final AtomicLong dbFallback = new AtomicLong();
    private final AtomicLong cacheDeleteFailed = new AtomicLong();
    private final AtomicLong refreshSuccess = new AtomicLong();
    private final AtomicLong refreshFailed = new AtomicLong();
    private final AtomicLong singleFlightSkipped = new AtomicLong();

    public void hit()
    {
        hit.incrementAndGet();
    }

    public void miss()
    {
        miss.incrementAndGet();
    }

    public void nullHit()
    {
        nullHit.incrementAndGet();
    }

    public void logicExpireHit()
    {
        logicExpireHit.incrementAndGet();
    }

    public void lockTimeout()
    {
        lockTimeout.incrementAndGet();
    }

    public void dbFallback()
    {
        dbFallback.incrementAndGet();
    }

    public void cacheDeleteFailed()
    {
        cacheDeleteFailed.incrementAndGet();
    }

    public void refreshSuccess()
    {
        refreshSuccess.incrementAndGet();
    }

    public void refreshFailed()
    {
        refreshFailed.incrementAndGet();
    }

    public void singleFlightSkipped()
    {
        singleFlightSkipped.incrementAndGet();
    }

    public Map<String, Object> snapshot()
    {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        long hitCount = hit.get();
        long missCount = miss.get();
        long total = hitCount + missCount;
        result.put("hit", hitCount);
        result.put("miss", missCount);
        result.put("nullHit", nullHit.get());
        result.put("logicExpireHit", logicExpireHit.get());
        result.put("lockTimeout", lockTimeout.get());
        result.put("dbFallback", dbFallback.get());
        result.put("cacheDeleteFailed", cacheDeleteFailed.get());
        result.put("refreshSuccess", refreshSuccess.get());
        result.put("refreshFailed", refreshFailed.get());
        result.put("singleFlightSkipped", singleFlightSkipped.get());
        result.put("hitRate", total == 0 ? 0.0 : (double) hitCount / total);
        return result;
    }
}
