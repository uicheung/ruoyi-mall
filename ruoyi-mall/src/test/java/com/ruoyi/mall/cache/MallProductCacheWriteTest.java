package com.ruoyi.mall.cache;

import com.ruoyi.mall.domain.MallProduct;
import com.ruoyi.mall.vo.ProductVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/**
 * 商品缓存写失效/预热行为单测：延迟双删、库存投影隔离、类目列表失效、预热与端到端一致性。
 */
class MallProductCacheWriteTest extends AbstractMallProductCacheTest
{
    private static final String BASE_PREFIX = "mall:product:base:";
    private static final String STOCK_PREFIX = "mall:product:stock:";
    private static final String LIST_PREFIX = "mall:product:onSale:";

    /** 捕获 schedule 调用并可立即执行延迟任务的调度器替身 */
    private class CapturingScheduler extends ThreadPoolTaskScheduler
    {
        private final List<Runnable> tasks = new ArrayList<>();
        private final List<Instant> startTimes = new ArrayList<>();
        private boolean executeImmediately;

        @Override
        public ScheduledFuture<?> schedule(Runnable task, Instant startTime)
        {
            delayedTasks.incrementAndGet();
            tasks.add(task);
            startTimes.add(startTime);
            if (executeImmediately)
            {
                task.run();
            }
            return null;
        }

        void runAll()
        {
            for (Runnable task : tasks)
            {
                task.run();
            }
        }

        void clear()
        {
            tasks.clear();
            startTimes.clear();
        }
    }

    private CapturingScheduler scheduler;

    @BeforeEach
    void setUp()
    {
        scheduler = new CapturingScheduler();
        setUpCache(null, scheduler);
        // 底座仅 stub 了 execute(script, keys, Object[]) 重载，补齐可变参数调用的内存锁语义
        when(redis.execute(any(DefaultRedisScript.class), anyList(), any(Object.class), any(Object.class)))
                .thenAnswer(inv -> {
                    DefaultRedisScript<?> script = inv.getArgument(0);
                    String key = inv.<List<String>>getArgument(1).get(0);
                    String requestId = String.valueOf((Object) inv.getArgument(2));
                    if (script == MallProductCache.LOCK_SCRIPT)
                    {
                        return redisStore.putIfAbsent(key, requestId) == null ? "OK" : null;
                    }
                    return null;
                });
        when(redis.execute(any(DefaultRedisScript.class), anyList(), any(Object.class)))
                .thenAnswer(inv -> {
                    DefaultRedisScript<?> script = inv.getArgument(0);
                    String key = inv.<List<String>>getArgument(1).get(0);
                    String requestId = String.valueOf((Object) inv.getArgument(2));
                    if (script == MallProductCache.UNLOCK_SCRIPT && requestId.equals(redisStore.get(key)))
                    {
                        redisStore.remove(key);
                        return 1L;
                    }
                    return 0L;
                });
        // 底座 keys 替身返回 List，与 StringRedisTemplate.keys 的 Set 返回类型不符，补齐
        doAnswer(inv -> {
            String pattern = inv.getArgument(0);
            String prefix = pattern.endsWith("*") ? pattern.substring(0, pattern.length() - 1) : pattern;
            Set<String> out = new LinkedHashSet<>();
            for (String k : redisStore.keySet())
            {
                if (k.startsWith(prefix)) out.add(k);
            }
            return out;
        }).when(redis).keys(anyString());
        putProduct(101L, "iPhone", "5999.00", 20);
        putProduct(102L, "iPad", "3999.00", 10);
    }

    @Test
    @DisplayName("evictProduct：先删 base 与 onSale 列表 key，并通过 delayScheduler 在 doubleDeleteDelayMs 后再次删除")
    void evictProductDeletesBaseAndListsThenDelayedDoubleDelete()
    {
        // 先填充 base、stock、列表 key
        assertNotNull(cache.get(101L));
        cache.listOnSaleIds(null);
        cache.listOnSaleIds(1L);
        String baseKey = BASE_PREFIX + "101";
        String allListKey = LIST_PREFIX + "ALL";
        String catListKey = LIST_PREFIX + "1";
        assertTrue(redisStore.containsKey(baseKey));
        assertTrue(redisStore.containsKey(allListKey));
        assertTrue(redisStore.containsKey(catListKey));

        long before = System.currentTimeMillis();
        cache.evictProduct(101L);
        long after = System.currentTimeMillis();

        assertFalse(redisStore.containsKey(baseKey), "首次删除应清掉 base");
        assertFalse(redisStore.containsKey(allListKey), "首次删除应清掉 ALL 列表 key");
        assertFalse(redisStore.containsKey(catListKey), "首次删除应清掉分类列表 key");
        assertEquals(1, delayedTasks.get(), "应提交一次延迟双删任务");
        assertEquals(1, scheduler.tasks.size());

        Instant scheduledAt = scheduler.startTimes.get(0);
        long delay = scheduledAt.toEpochMilli() - before;
        assertTrue(delay >= props.getDoubleDeleteDelayMs() - (after - before) - 50L,
                "延迟时间应基于 doubleDeleteDelayMs=" + props.getDoubleDeleteDelayMs() + "，实际=" + delay);
        assertTrue(delay <= props.getDoubleDeleteDelayMs() + 50L, "延迟时间不应明显超过 doubleDeleteDelayMs");

        // 模拟首次删除后又被旧请求回填 base 与列表 key
        redisStore.put(baseKey, "stale-base");
        redisStore.put(allListKey, "stale-all");

        scheduler.runAll();

        assertFalse(redisStore.containsKey(baseKey), "延迟双删应再次删除 base");
        assertFalse(redisStore.containsKey(allListKey), "延迟双删应再次删除列表 key");
    }

    @Test
    @DisplayName("evictProduct：立即执行自定义调度器捕获的延迟任务时，第二次删除确实执行")
    void evictProductDelayedTaskExecutesOnCapture()
    {
        scheduler.executeImmediately = true;
        String baseKey = BASE_PREFIX + "101";
        String allListKey = LIST_PREFIX + "ALL";
        redisStore.put(baseKey, "old-base");
        redisStore.put(allListKey, "old-all");

        cache.evictProduct(101L);

        assertEquals(1, delayedTasks.get());
        assertFalse(redisStore.containsKey(baseKey), "捕获时立即执行延迟任务，第二次删除应已生效");
        assertFalse(redisStore.containsKey(allListKey));
    }

    @Test
    @DisplayName("evictStock：只删 stock 投影，不删 base 详情缓存")
    void evictStockOnlyDeletesStockProjection()
    {
        assertNotNull(cache.get(101L));
        String baseKey = BASE_PREFIX + "101";
        String stockKey = STOCK_PREFIX + "101";
        assertTrue(redisStore.containsKey(baseKey));
        assertTrue(redisStore.containsKey(stockKey));

        cache.evictStock(101L);

        assertFalse(redisStore.containsKey(stockKey), "应删除库存投影 key");
        assertTrue(redisStore.containsKey(baseKey), "扣库存不应导致详情基础缓存失效");
        assertEquals(0, delayedTasks.get(), "库存变更不触发延迟双删");

        ProductVO vo = cache.get(101L);
        assertNotNull(vo);
        assertEquals("iPhone", vo.getProductName());
        assertEquals(20, vo.getQuantity());
    }

    @Test
    @DisplayName("evictStocks：批量删库存投影，不碰 base")
    void evictStocksBatchDeletesOnlyStockKeys()
    {
        assertNotNull(cache.get(101L));
        assertNotNull(cache.get(102L));
        String base101 = BASE_PREFIX + "101";
        String base102 = BASE_PREFIX + "102";
        String stock101 = STOCK_PREFIX + "101";
        String stock102 = STOCK_PREFIX + "102";
        assertTrue(redisStore.containsKey(stock101));
        assertTrue(redisStore.containsKey(stock102));

        cache.evictStocks(Arrays.asList(101L, 102L, 102L, null));

        assertFalse(redisStore.containsKey(stock101));
        assertFalse(redisStore.containsKey(stock102));
        assertTrue(redisStore.containsKey(base101), "批量库存失效不应触碰 base");
        assertTrue(redisStore.containsKey(base102));
        assertEquals(0, delayedTasks.get());
    }

    @Test
    @DisplayName("evictCategory：删除对应分类列表 key 与 ALL key")
    void evictCategoryDeletesCategoryListAndAllList()
    {
        cache.listOnSaleIds(1L);
        cache.listOnSaleIds(2L);
        cache.listOnSaleIds(null);
        String cat1 = LIST_PREFIX + "1";
        String cat2 = LIST_PREFIX + "2";
        String all = LIST_PREFIX + "ALL";
        assertTrue(redisStore.containsKey(cat1));
        assertTrue(redisStore.containsKey(cat2));
        assertTrue(redisStore.containsKey(all));

        cache.evictCategory(1L);

        assertFalse(redisStore.containsKey(cat1), "应删除指定分类列表 key");
        assertFalse(redisStore.containsKey(all), "应删除 ALL 列表 key");
        assertTrue(redisStore.containsKey(cat2), "其他分类列表 key 不受影响");
        assertEquals(0, delayedTasks.get());
    }

    @Test
    @DisplayName("warmUp：预热后 base 与 stock 均有值，且后续 get 不查 DB")
    void warmUpFillsBaseAndStockAndGetDoesNotQueryDb()
    {
        cache.warmUp(Arrays.asList(101L, 102L));

        assertTrue(redisStore.containsKey(BASE_PREFIX + "101"), "warmUp 应写入 base 缓存");
        assertTrue(redisStore.containsKey(BASE_PREFIX + "102"));
        assertTrue(productDbQueries.get() > 0, "warmUp 应从 DB 加载商品基础信息");

        // warmUp 负责基础信息，库存投影在首次 getBatch 时回填
        cache.getBatch(Arrays.asList(101L, 102L));
        assertTrue(redisStore.containsKey(STOCK_PREFIX + "101"), "stock 投影应已填充");
        assertTrue(redisStore.containsKey(STOCK_PREFIX + "102"));

        // 清空计数后再验证 get 完全命中缓存
        productDbQueries.set(0);
        stockDbQueries.set(0);

        ProductVO first = cache.get(101L);
        ProductVO second = cache.get(102L);
        assertNotNull(first);
        assertNotNull(second);
        assertEquals("iPhone", first.getProductName());
        assertEquals(new BigDecimal("5999.00"), first.getPrice());
        assertEquals(20, first.getQuantity());
        assertEquals("iPad", second.getProductName());
        assertEquals(10, second.getQuantity());
        assertEquals(0, productDbQueries.get(), "预热后 get 不应查商品 DB");
        assertEquals(0, stockDbQueries.get(), "预热后 get 不应查库存 DB");
    }

    @Test
    @DisplayName("端到端一致性：get 填充 → 改商品名/价格 → evictProduct → get 返回新值；改库存 → evictStock → get 返回新库存")
    void endToEndConsistencyAcrossProductAndStockEviction()
    {
        ProductVO initial = cache.get(101L);
        assertNotNull(initial);
        assertEquals("iPhone", initial.getProductName());
        assertEquals(new BigDecimal("5999.00"), initial.getPrice());
        assertEquals(20, initial.getQuantity());

        // 修改商品基础数据
        MallProduct updated = productDb.get(101L);
        updated.setProductName("iPhone Pro");
        updated.setPrice(new BigDecimal("7999.00"));

        cache.evictProduct(101L);
        // 延迟任务尚未执行时，下一次 get 也应回源拿到新值
        ProductVO afterProductUpdate = cache.get(101L);
        assertNotNull(afterProductUpdate);
        assertEquals("iPhone Pro", afterProductUpdate.getProductName());
        assertEquals(new BigDecimal("7999.00"), afterProductUpdate.getPrice());
        assertEquals(20, afterProductUpdate.getQuantity());

        // 修改权威库存账，仅调用 evictStock
        stockDb.put(101L, 7);
        cache.evictStock(101L);

        ProductVO afterStockUpdate = cache.get(101L);
        assertNotNull(afterStockUpdate);
        assertEquals("iPhone Pro", afterStockUpdate.getProductName(), "库存变更不应影响已缓存的商品信息");
        assertEquals(new BigDecimal("7999.00"), afterStockUpdate.getPrice());
        assertEquals(7, afterStockUpdate.getQuantity(), "应返回新库存");
    }

    @Test
    @DisplayName("evictProduct(null) 与 evictStocks(空集合) 为安全空操作")
    void evictWithNullOrEmptyIsNoOp()
    {
        assertNotNull(cache.get(101L));
        int size = redisStore.size();

        cache.evictProduct(null);
        cache.evictStock(null);
        cache.evictStocks(Collections.emptyList());
        cache.evictStocks(null);

        assertEquals(size, redisStore.size());
        assertEquals(0, delayedTasks.get());
    }
}
