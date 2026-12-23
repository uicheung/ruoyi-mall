package com.ruoyi.mall.cache;

import com.ruoyi.mall.domain.MallProduct;
import com.ruoyi.mall.domain.MallStock;
import com.ruoyi.mall.mapper.MallProductMapper;
import com.ruoyi.mall.mapper.MallStockMapper;
import org.mockito.Mockito;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 商品缓存单测公共底座：内存 Redis 替身 + 内存 DB Mapper 替身，无需真实 Redis。
 */
abstract class AbstractMallProductCacheTest
{
    protected final Map<String, String> redisStore = new ConcurrentHashMap<>();
    protected final Map<Long, MallProduct> productDb = new ConcurrentHashMap<>();
    protected final Map<Long, Integer> stockDb = new ConcurrentHashMap<>();
    protected final AtomicInteger productDbQueries = new AtomicInteger();
    protected final AtomicInteger stockDbQueries = new AtomicInteger();
    protected final AtomicInteger delayedTasks = new AtomicInteger();

    protected StringRedisTemplate redis;
    protected ValueOperations<String, String> valueOps;
    protected MallProductMapper productMapper;
    protected MallStockMapper stockMapper;
    protected MallProductCacheProperties props;
    protected MallProductCacheMetrics metrics;
    protected MallProductCache cache;

    @SuppressWarnings("unchecked")
    protected void setUpCache(Executor refreshExecutor, ThreadPoolTaskScheduler delayScheduler)
    {
        redisStore.clear();
        productDb.clear();
        stockDb.clear();
        productDbQueries.set(0);
        stockDbQueries.set(0);
        delayedTasks.set(0);

        redis = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenAnswer(inv -> redisStore.get(inv.getArgument(0)));
        when(valueOps.multiGet(anyList())).thenAnswer(inv -> {
            List<String> keys = inv.getArgument(0);
            List<String> out = new ArrayList<>(keys.size());
            for (String k : keys) out.add(redisStore.get(k));
            return out;
        });
        doAnswer(inv -> {
            redisStore.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(valueOps).set(anyString(), anyString());
        doAnswer(inv -> {
            redisStore.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(valueOps).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
        doAnswer(inv -> {
            redisStore.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(valueOps).set(anyString(), anyString(), any(Duration.class));
        when(redis.delete(anyString())).thenAnswer(inv -> redisStore.remove(inv.getArgument(0)) != null);
        when(redis.delete(anyCollection())).thenAnswer(inv -> {
            Collection<String> keys = inv.getArgument(0);
            int n = 0;
            for (String k : keys) if (redisStore.remove(k) != null) n++;
            return (long) n;
        });
        when(redis.keys(anyString())).thenAnswer(inv -> {
            String pattern = inv.getArgument(0);
            String prefix = pattern.endsWith("*") ? pattern.substring(0, pattern.length() - 1) : pattern;
            java.util.Set<String> out = new java.util.LinkedHashSet<>();
            for (String k : redisStore.keySet()) if (k.startsWith(prefix)) out.add(k);
            return out;
        });
        // 统一管理 SET NX PX 锁脚本与 Lua 校验解锁脚本（varargs 用 getArguments() 取值）
        doAnswer(inv -> {
            DefaultRedisScript<?> script = inv.getArgument(0);
            List<String> keys = inv.getArgument(1);
            Object[] all = inv.getArguments();
            String key = keys.get(0);
            if (script == MallProductCache.LOCK_SCRIPT)
            {
                return redisStore.putIfAbsent(key, String.valueOf(all[2])) == null ? "OK" : null;
            }
            if (script == MallProductCache.UNLOCK_SCRIPT)
            {
                String requestId = String.valueOf(all[2]);
                if (requestId.equals(redisStore.get(key)))
                {
                    redisStore.remove(key);
                    return 1L;
                }
                return 0L;
            }
            return null;
        }).when(redis).execute(any(DefaultRedisScript.class), anyList(), any(Object[].class));

        productMapper = mock(MallProductMapper.class);
        when(productMapper.selectByIds(anyCollection())).thenAnswer(inv -> {
            productDbQueries.incrementAndGet();
            Collection<Long> ids = inv.getArgument(0);
            List<MallProduct> out = new ArrayList<>();
            for (Long id : ids) if (productDb.containsKey(id)) out.add(productDb.get(id));
            return out;
        });
        when(productMapper.selectOnSaleIdsByCategory(any())).thenAnswer(inv -> {
            productDbQueries.incrementAndGet();
            Long categoryId = inv.getArgument(0);
            List<Long> out = new ArrayList<>();
            for (MallProduct p : productDb.values())
                if ("0".equals(p.getStatus()) && (categoryId == null || categoryId.equals(p.getCategoryId())))
                    out.add(p.getProductId());
            Collections.sort(out);
            return out;
        });

        stockMapper = mock(MallStockMapper.class);
        when(stockMapper.selectStockByProductIds(anyCollection())).thenAnswer(inv -> {
            stockDbQueries.incrementAndGet();
            Collection<Long> ids = inv.getArgument(0);
            List<MallStock> out = new ArrayList<>();
            for (Long id : ids)
            {
                if (stockDb.containsKey(id))
                {
                    MallStock s = new MallStock();
                    s.setProductId(id);
                    s.setQuantity(stockDb.get(id));
                    out.add(s);
                }
            }
            return out;
        });

        props = new MallProductCacheProperties();
        props.setTtlJitterSeconds(0);
        props.setStockTtlJitterSeconds(0);
        props.setNilTtlJitterSeconds(0);
        props.setLockWaitMs(200);
        metrics = new MallProductCacheMetrics();

        Executor executor = refreshExecutor != null ? refreshExecutor : Runnable::run;
        ThreadPoolTaskScheduler scheduler = delayScheduler != null ? delayScheduler : new ThreadPoolTaskScheduler()
        {
            @Override
            public java.util.concurrent.ScheduledFuture<?> schedule(Runnable task, java.time.Instant startTime)
            {
                delayedTasks.incrementAndGet();
                return null;
            }
        };
        cache = new MallProductCache(redis, productMapper, stockMapper, props, metrics, executor, scheduler);
    }

    protected void setUpCache()
    {
        setUpCache(null, null);
    }

    protected void putProduct(long id, String name, String price, int stock)
    {
        MallProduct p = new MallProduct();
        p.setProductId(id);
        p.setCategoryId(1L);
        p.setProductName(name);
        p.setPrice(new BigDecimal(price));
        p.setImage("/img/" + id + ".png");
        p.setStatus("0");
        productDb.put(id, p);
        stockDb.put(id, stock);
    }
}
