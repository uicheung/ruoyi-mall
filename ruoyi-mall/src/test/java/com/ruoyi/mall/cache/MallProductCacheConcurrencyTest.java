package com.ruoyi.mall.cache;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.mall.vo.ProductBaseVO;
import com.ruoyi.mall.vo.ProductVO;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;

/**
 * 商品缓存并发与分布式锁测试。
 */
class MallProductCacheConcurrencyTest extends AbstractMallProductCacheTest
{
    private static final String BASE_KEY = "mall:product:base:1";
    private static final String LOCK_KEY = "mall:product:lock:1";

    /** 覆盖底座脚本替身，兼容 SETNX 的可变参数调用形式。 */
    private void installScriptStub()
    {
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
    }

    @Test
    void concurrentMissSingleFlightLoadsFromDbOnce() throws Exception
    {
        setUpCache();
        installScriptStub();
        props.setLockWaitMs(2000);
        putProduct(1L, "并发商品", "9.90", 10);

        int threads = 20;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try
        {
            List<Future<ProductVO>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++)
            {
                futures.add(pool.submit(() -> {
                    start.await();
                    return cache.get(1L);
                }));
            }
            start.countDown();
            for (Future<ProductVO> future : futures)
            {
                ProductVO vo = future.get(5, TimeUnit.SECONDS);
                assertNotNull(vo);
                assertEquals("并发商品", vo.getProductName());
                assertEquals(10, vo.getQuantity());
            }
        }
        finally
        {
            pool.shutdownNow();
        }
        assertEquals(1, productDbQueries.get(), "本地分桶锁 + 分布式锁应保证仅一次 DB 回源");
        assertEquals(1, stockDbQueries.get());
    }

    @Test
    void distributedLockHeldByOtherInstanceFallsBackToDbWithoutOverwritingCache()
    {
        setUpCache();
        installScriptStub();
        props.setLockWaitMs(80);
        putProduct(1L, "直查商品", "19.90", 7);
        redisStore.put(LOCK_KEY, "other-request");

        ProductVO vo = cache.get(1L);

        assertNotNull(vo);
        assertEquals("直查商品", vo.getProductName());
        assertEquals(7, vo.getQuantity());
        assertEquals(1, productDbQueries.get());
        assertTrue(((Number) metrics.snapshot().get("lockTimeout")).longValue() >= 1L);
        assertEquals("other-request", redisStore.get(LOCK_KEY), "不应释放他人的分布式锁");
        assertFalse(redisStore.containsKey(BASE_KEY), "降级直查不应覆盖缓存");
    }

    @Test
    void luaUnlockDoesNotDeleteOtherRequestIdLock()
    {
        List<Runnable> refreshTasks = Collections.synchronizedList(new ArrayList<>());
        setUpCache(refreshTasks::add, null);
        installScriptStub();
        putProduct(1L, "逻辑过期商品", "29.90", 3);

        ProductVO stale = cache.get(1L);
        assertNotNull(stale);
        ProductCacheWrapper expired = ProductCacheWrapper.of(
                ProductBaseVO.from(stale), System.currentTimeMillis() - 1000L);
        redisStore.put(BASE_KEY, JSON.toJSONString(expired));

        // 读取逻辑过期值触发异步单飞刷新，刷新任务被暂存以模拟并发交错
        ProductVO hit = cache.get(1L);
        assertNotNull(hit);
        assertEquals("逻辑过期商品", hit.getProductName());
        assertEquals(1, refreshTasks.size());
        assertNotNull(redisStore.get(LOCK_KEY), "刷新前应持有分布式锁");

        // 刷新执行期间锁被其他 requestId 持有
        String otherRequestId = "other-instance-request";
        redisStore.put(LOCK_KEY, otherRequestId);
        refreshTasks.get(0).run();

        assertEquals(otherRequestId, redisStore.get(LOCK_KEY), "Lua 解锁不应误删他人的锁");
        assertEquals(2, productDbQueries.get(), "首次回源 + 异步刷新各一次");
        assertEquals(1L, ((Number) metrics.snapshot().get("refreshSuccess")).longValue());
        ProductCacheWrapper refreshed = JSON.parseObject(redisStore.get(BASE_KEY), ProductCacheWrapper.class);
        assertTrue(refreshed.getLogicExpire() > System.currentTimeMillis(), "刷新后逻辑过期时间应更新");

        // 直接验证 UNLOCK_SCRIPT 的 requestId 校验语义
        Object wrongUnlock = redis.execute(MallProductCache.UNLOCK_SCRIPT,
                Collections.singletonList(LOCK_KEY), "wrong-request-id");
        assertEquals(0L, ((Number) wrongUnlock).longValue());
        assertEquals(otherRequestId, redisStore.get(LOCK_KEY));
        Object rightUnlock = redis.execute(MallProductCache.UNLOCK_SCRIPT,
                Collections.singletonList(LOCK_KEY), otherRequestId);
        assertEquals(1L, ((Number) rightUnlock).longValue());
        assertFalse(redisStore.containsKey(LOCK_KEY));
    }
}
