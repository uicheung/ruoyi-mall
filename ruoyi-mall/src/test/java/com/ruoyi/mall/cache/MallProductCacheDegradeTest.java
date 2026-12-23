package com.ruoyi.mall.cache;

import com.ruoyi.mall.vo.ProductVO;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * 商品缓存 Redis 故障降级、DB 信号量保护与删除容错测试。
 */
class MallProductCacheDegradeTest extends AbstractMallProductCacheTest
{
    @Test
    void redisFailureReachesDegradeThresholdAndSkipsRedisDuringCooldown()
    {
        setUpCache();
        props.setDegradeThreshold(3);
        props.setDegradeCooldownMs(60000);
        putProduct(1L, "降级商品", "39.90", 12);

        RedisConnectionFailureException down = new RedisConnectionFailureException("down");
        doThrow(down).when(valueOps).get(anyString());
        doThrow(down).when(valueOps).multiGet(anyList());

        int threshold = props.getDegradeThreshold();
        for (int i = 0; i < threshold; i++)
        {
            assertEquals(Collections.singletonList(1L), cache.listOnSaleIds(null));
        }
        verify(valueOps, times(threshold)).get(anyString());
        assertTrue(((Number) metrics.snapshot().get("dbFallback")).longValue() >= threshold);

        int getCalls = MockingDetailsHelper.countInvocations(valueOps, "get");
        int multiGetCalls = MockingDetailsHelper.countInvocations(valueOps, "multiGet");
        for (int i = 0; i < 3; i++)
        {
            ProductVO vo = cache.get(1L);
            assertNotNull(vo);
            assertEquals("降级商品", vo.getProductName());
            assertEquals(12, vo.getQuantity());
        }
        assertEquals(getCalls, MockingDetailsHelper.countInvocations(valueOps, "get"),
                "冷却期内不应再访问 valueOps.get");
        assertEquals(multiGetCalls, MockingDetailsHelper.countInvocations(valueOps, "multiGet"),
                "冷却期内不应再访问 valueOps.multiGet");
    }

    @Test
    void degradedDbSemaphoreLimitsConcurrentFallbackQueries() throws Exception
    {
        setUpCache();
        props.setDegradeThreshold(1);
        props.setDegradeCooldownMs(60000);
        props.setDbSemaphorePermits(1);
        resetDbSemaphore();
        putProduct(1L, "一号商品", "10.00", 5);
        putProduct(2L, "二号商品", "20.00", 6);

        RedisConnectionFailureException down = new RedisConnectionFailureException("down");
        doThrow(down).when(valueOps).get(anyString());
        doThrow(down).when(valueOps).multiGet(anyList());
        assertNotNull(cache.get(1L), "首次失败后应进入降级态");
        doAnswer(inv -> {
            List<String> keys = inv.getArgument(0);
            List<String> out = new ArrayList<>(keys.size());
            for (String k : keys) out.add(redisStore.get(k));
            return out;
        }).when(valueOps).multiGet(anyList());

        CountDownLatch dbEntered = new CountDownLatch(1);
        CountDownLatch releaseDb = new CountDownLatch(1);
        doAnswer(inv -> {
            dbEntered.countDown();
            releaseDb.await(2, TimeUnit.SECONDS);
            return Collections.emptyList();
        }).when(productMapper).selectByIds(anyCollection());

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try
        {
            Future<ProductVO> holder = pool.submit(() -> cache.get(1L));
            assertTrue(dbEntered.await(2, TimeUnit.SECONDS), "占用 DB 的线程应已进入查询");

            long begin = System.currentTimeMillis();
            Future<ProductVO> limited = pool.submit(() -> cache.get(2L));
            ProductVO result = limited.get(2, TimeUnit.SECONDS);
            long elapsed = System.currentTimeMillis() - begin;

            assertNull(result, "信号量耗尽时应快速失败返回空，而不阻塞等待 DB");
            assertTrue(elapsed < 600L, "应快速失败，实际耗时 " + elapsed + "ms");
            assertEquals(1, productDbQueries.get(), "仅占住 DB 的线程执行了回源查询");
            assertTrue(((Number) metrics.snapshot().get("dbFallback")).longValue() >= 2L);
            releaseDb.countDown();
            holder.get(2, TimeUnit.SECONDS);
        }
        finally
        {
            releaseDb.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void evictFailuresAreToleratedAndCounted()
    {
        setUpCache();
        RedisConnectionFailureException down = new RedisConnectionFailureException("down");
        doThrow(down).when(redis).delete(anyString());
        doThrow(down).when(redis).delete(anyCollection());

        assertDoesNotThrow(() -> {
            cache.evictStock(1L);
            cache.evictProduct(1L);
        });

        Map<String, Object> snapshot = metrics.snapshot();
        assertTrue(((Number) snapshot.get("cacheDeleteFailed")).longValue() >= 2L,
                "evictStock 与 evictProduct 删除失败均应计数");
    }

    /** 信号量在构造时创建，按测试参数重建。 */
    private void resetDbSemaphore() throws Exception
    {
        Field field = MallProductCache.class.getDeclaredField("dbSemaphore");
        field.setAccessible(true);
        field.set(cache, new Semaphore(props.getDbSemaphorePermits()));
    }

    /** 用于按方法名统计 Mockito 调用次数。 */
    private static final class MockingDetailsHelper
    {
        private static int countInvocations(Object mock, String methodName)
        {
            int count = 0;
            for (org.mockito.invocation.Invocation inv : org.mockito.Mockito.mockingDetails(mock).getInvocations())
            {
                if (methodName.equals(inv.getMethod().getName())) count++;
            }
            return count;
        }
    }
}
