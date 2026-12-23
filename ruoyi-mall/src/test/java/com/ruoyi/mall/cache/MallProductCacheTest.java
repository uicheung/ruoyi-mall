package com.ruoyi.mall.cache;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.mall.vo.ProductBaseVO;
import com.ruoyi.mall.vo.ProductVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 商品详情缓存核心行为单测：分层缓存、批量回源、空值防穿透与写失效。
 */
class MallProductCacheTest extends AbstractMallProductCacheTest
{
    private static final String BASE_PREFIX = "mall:product:base:";
    private static final String STOCK_PREFIX = "mall:product:stock:";
    private static final String ALL_LIST_KEY = "mall:product:onSale:ALL";

    @Test
    @DisplayName("首次 get 回源 DB 并写 base+stock 缓存，第二次 get 全命中")
    void getWritesBaseAndStockCache()
    {
        setUpCache();
        installLockStub();
        putProduct(1L, "iPhone", "5999.00", 42);

        ProductVO first = cache.get(1L);
        assertNotNull(first);
        assertEquals("iPhone", first.getProductName());
        assertEquals(42, first.getQuantity());
        assertEquals(1, productDbQueries.get());
        assertEquals(1, stockDbQueries.get());
        assertTrue(redisStore.containsKey(BASE_PREFIX + 1));
        assertEquals("42", redisStore.get(STOCK_PREFIX + 1));
        ProductCacheWrapper wrapper = JSON.parseObject(redisStore.get(BASE_PREFIX + 1), ProductCacheWrapper.class);
        assertFalse(wrapper.isNil());
        assertEquals("iPhone", wrapper.getData().getProductName());
        assertTrue(wrapper.getLogicExpire() > System.currentTimeMillis());

        ProductVO second = cache.get(1L);
        assertNotNull(second);
        assertEquals("iPhone", second.getProductName());
        assertEquals(42, second.getQuantity());
        assertEquals(1, productDbQueries.get());
        assertEquals(1, stockDbQueries.get());
    }

    @Test
    @DisplayName("base 命中但 stock 过期/缺失：只回源库存，不回源商品基础信息")
    void baseHitStockMissOnlyLoadsStock()
    {
        setUpCache();
        installLockStub();
        putProduct(2L, "Mate", "4999.00", 88);
        cache.get(2L);
        assertEquals(1, productDbQueries.get());
        assertEquals(1, stockDbQueries.get());

        // 模拟库存投影 TTL 到期
        redisStore.remove(STOCK_PREFIX + 2);

        ProductVO vo = cache.get(2L);
        assertNotNull(vo);
        assertEquals("Mate", vo.getProductName());
        assertEquals(88, vo.getQuantity());
        assertEquals(1, productDbQueries.get());
        assertEquals(2, stockDbQueries.get());
        assertEquals("88", redisStore.get(STOCK_PREFIX + 2));
    }

    @Test
    @DisplayName("getBatch 批量获取 3 个商品：单次批量 SQL，无 N+1")
    void getBatchAvoidsNPlusOne()
    {
        setUpCache();
        installLockStub();
        putProduct(11L, "P11", "10.00", 11);
        putProduct(12L, "P12", "20.00", 12);
        putProduct(13L, "P13", "30.00", 13);
        List<Long> ids = Arrays.asList(11L, 12L, 13L);

        // 预热 base（单次批量 SQL），不写 stock 投影，用于验证后续批量库存回源
        cache.warmUp(ids);
        int baseBefore = productDbQueries.get();
        int stockBefore = stockDbQueries.get();

        Map<Long, ProductVO> result = cache.getBatch(ids);
        assertEquals(3, result.size());
        assertEquals("P11", result.get(11L).getProductName());
        assertEquals(11, result.get(11L).getQuantity());
        assertEquals("P12", result.get(12L).getProductName());
        assertEquals(12, result.get(12L).getQuantity());
        assertEquals("P13", result.get(13L).getProductName());
        assertEquals(13, result.get(13L).getQuantity());
        assertTrue(productDbQueries.get() - baseBefore <= 1);
        assertTrue(stockDbQueries.get() - stockBefore <= 1);
        assertEquals(1, stockDbQueries.get() - stockBefore);
    }

    @Test
    @DisplayName("空值防穿透：nil 缓存生效，写后 evictProduct 可读到新商品")
    void nilCachePreventsPenetration()
    {
        setUpCache();
        installLockStub();
        assertNull(cache.getBase(999L));
        assertEquals(1, productDbQueries.get());
        ProductCacheWrapper nil = JSON.parseObject(redisStore.get(BASE_PREFIX + 999), ProductCacheWrapper.class);
        assertTrue(nil.isNil());
        assertNull(nil.getData());

        assertNull(cache.getBase(999L));
        assertEquals(1, productDbQueries.get());

        putProduct(999L, "NewArrival", "99.00", 9);
        cache.evictProduct(999L);
        assertFalse(redisStore.containsKey(BASE_PREFIX + 999));

        ProductBaseVO fresh = cache.getBase(999L);
        assertNotNull(fresh);
        assertEquals("NewArrival", fresh.getProductName());
        assertEquals(2, productDbQueries.get());
    }

    @Test
    @DisplayName("listOnSaleIds 缓存 id 列表，写后 evictProduct 清空列表缓存")
    void listOnSaleIdsCachedAndEvicted()
    {
        setUpCache();
        installLockStub();
        putProduct(21L, "A", "1.00", 1);
        putProduct(22L, "B", "2.00", 2);

        List<Long> first = cache.listOnSaleIds(null);
        assertEquals(Arrays.asList(21L, 22L), first);
        assertEquals(1, productDbQueries.get());
        assertTrue(redisStore.containsKey(ALL_LIST_KEY));

        assertEquals(Arrays.asList(21L, 22L), cache.listOnSaleIds(null));
        assertEquals(1, productDbQueries.get());

        putProduct(23L, "C", "3.00", 3);
        cache.evictProduct(23L);
        assertFalse(redisStore.containsKey(ALL_LIST_KEY));

        List<Long> third = cache.listOnSaleIds(null);
        assertEquals(Arrays.asList(21L, 22L, 23L), third);
        assertEquals(2, productDbQueries.get());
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
