package com.ruoyi.mall.cache;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.mall.vo.ProductBaseVO;
import com.ruoyi.mall.vo.ProductVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 商品详情缓存逻辑过期异步刷新、单飞与物理 TTL 抖动单测。
 */
class MallProductCacheExpireTest extends AbstractMallProductCacheTest
{
    private static final String BASE_PREFIX = "mall:product:base:";

    @Test
    @DisplayName("逻辑过期但物理仍在：立即返回旧值，同步执行器下刷新 logicExpire 为未来时间")
    void logicExpireReturnsStaleAndTriggersAsyncRefresh()
    {
        setUpCache();
        installLockStub();
        putProduct(1L, "OldName", "10.00", 5);
        assertNotNull(cache.get(1L));
        String key = BASE_PREFIX + 1;

        expireLogic(key);
        putProduct(1L, "NewName", "10.00", 5);

        ProductVO vo = cache.get(1L);
        // 立即返回旧值，零阻塞
        assertNotNull(vo);
        assertEquals("OldName", vo.getProductName());

        ProductCacheWrapper refreshed = JSON.parseObject(redisStore.get(key), ProductCacheWrapper.class);
        assertFalse(refreshed.isNil());
        assertEquals("NewName", refreshed.getData().getProductName());
        assertTrue(refreshed.getLogicExpire() > System.currentTimeMillis());
        assertEquals(1L, metrics.snapshot().get("refreshSuccess"));
    }

    @Test
    @DisplayName("单飞：多个连续读逻辑过期 key 只提交一次刷新")
    void singleFlightOnlySubmitsOneRefresh()
    {
        List<Runnable> pending = new ArrayList<>();
        Executor queuedExecutor = pending::add;
        setUpCache(queuedExecutor, null);
        installLockStub();
        putProduct(2L, "OldName", "10.00", 5);
        assertNotNull(cache.get(2L));
        String key = BASE_PREFIX + 2;

        expireLogic(key);
        putProduct(2L, "NewName", "10.00", 5);

        for (int i = 0; i < 5; i++)
        {
            ProductVO vo = cache.get(2L);
            assertNotNull(vo);
            assertEquals("OldName", vo.getProductName());
        }
        assertEquals(1, pending.size());
        assertEquals(4L, metrics.snapshot().get("singleFlightSkipped"));

        pending.get(0).run();
        assertEquals(1L, metrics.snapshot().get("refreshSuccess"));
        ProductCacheWrapper refreshed = JSON.parseObject(redisStore.get(key), ProductCacheWrapper.class);
        assertEquals("NewName", refreshed.getData().getProductName());
        assertTrue(refreshed.getLogicExpire() > System.currentTimeMillis());
    }

    @Test
    @DisplayName("刷新失败保留旧值：DB 删除后刷新异常，旧值仍在缓存中不删物理 key")
    void refreshFailureKeepsStaleValue()
    {
        setUpCache();
        installLockStub();
        putProduct(3L, "KeepMe", "10.00", 5);
        assertNotNull(cache.get(3L));
        String key = BASE_PREFIX + 3;

        expireLogic(key);
        productDb.remove(3L);
        // 内存 Mapper 替身查不到数据时返回空列表，显式模拟刷新回源异常以触发 refreshFailed 分支
        doThrow(new RuntimeException("db unavailable during refresh")).when(productMapper).selectByIds(anyCollection());

        ProductVO vo = cache.get(3L);
        assertNotNull(vo);
        assertEquals("KeepMe", vo.getProductName());
        assertTrue(redisStore.containsKey(key));
        ProductCacheWrapper cached = JSON.parseObject(redisStore.get(key), ProductCacheWrapper.class);
        assertFalse(cached.isNil());
        assertEquals("KeepMe", cached.getData().getProductName());
        assertEquals(1L, metrics.snapshot().get("refreshFailed"));
    }

    @Test
    @DisplayName("物理 TTL 随机抖动范围：[logicExpireSeconds+physicalBufferSeconds, +ttlJitterSeconds]")
    void physicalTtlJitterRange()
    {
        setUpCache();
        installLockStub();
        props.setTtlJitterSeconds(300);
        long min = props.getLogicExpireSeconds() + props.getPhysicalBufferSeconds();
        long max = min + props.getTtlJitterSeconds();

        for (long id = 41L; id <= 50L; id++)
        {
            putProduct(id, "P" + id, "10.00", 1);
            ProductBaseVO vo = cache.getBase(id);
            assertNotNull(vo);
        }

        ArgumentCaptor<Long> ttlCaptor = ArgumentCaptor.forClass(Long.class);
        for (long id = 41L; id <= 50L; id++)
        {
            verify(valueOps, times(1)).set(eq(BASE_PREFIX + id), anyString(), ttlCaptor.capture(), eq(TimeUnit.SECONDS));
        }
        for (Long ttl : ttlCaptor.getAllValues())
        {
            assertTrue(ttl >= min && ttl <= max, "TTL 超出范围: " + ttl);
        }
    }

    private void expireLogic(String key)
    {
        ProductCacheWrapper wrapper = JSON.parseObject(redisStore.get(key), ProductCacheWrapper.class);
        assertNotNull(wrapper);
        wrapper.setLogicExpire(System.currentTimeMillis() - 1000L);
        redisStore.put(key, JSON.toJSONString(wrapper));
    }

    /** 补齐底座 stub 与 Spring RedisTemplate 签名不匹配的锁脚本与 keys 替身 */
    @SuppressWarnings("unchecked")
    private void installLockStub()
    {
        doAnswer(inv -> {
            String pattern = inv.getArgument(0);
            String prefix = pattern.replace("*", "");
            Set<String> out = new LinkedHashSet<>();
            for (String k : redisStore.keySet()) if (k.startsWith(prefix)) out.add(k);
            return out;
        }).when(redis).keys(anyString());
        when(redis.execute(eq(MallProductCache.LOCK_SCRIPT), anyList(), anyString(), anyString())).thenAnswer(inv -> {
            String key = inv.<List<String>>getArgument(1).get(0);
            String token = inv.getArgument(2);
            return redisStore.putIfAbsent(key, token) == null ? "OK" : null;
        });
        when(redis.execute(eq(MallProductCache.UNLOCK_SCRIPT), anyList(), anyString())).thenAnswer(inv -> {
            String key = inv.<List<String>>getArgument(1).get(0);
            String token = inv.getArgument(2);
            if (token.equals(redisStore.get(key)))
            {
                redisStore.remove(key);
                return 1L;
            }
            return 0L;
        });
    }
}
