package com.ruoyi.mall.cache;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.domain.MallProduct;
import com.ruoyi.mall.domain.MallStock;
import com.ruoyi.mall.mapper.MallProductMapper;
import com.ruoyi.mall.mapper.MallStockMapper;
import com.ruoyi.mall.vo.ProductBaseVO;
import com.ruoyi.mall.vo.ProductVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 商品详情缓存门面（首页 / 列表 / 详情 / 购物车 / 订单展示共用）。
 *
 * <p>分层：商品基础信息（{@code mall:product:base:{id}}）长效缓存 + 逻辑过期异步单飞刷新；
 * 库存投影（{@code mall:product:stock:{id}}）短 TTL + 写后即删，仅作展示，权威账仍在 mall_stock。
 * 下单价格/上架快照不走本门面，保持 DB 权威。</p>
 *
 * <p>防护：空值防穿透、本地分桶锁 + Redis SETNX 双层 single-flight 防击穿、
 * 随机 TTL 防雪崩、Redis 故障降级直查 DB + 本地信号量保护 DB。</p>
 *
 * <p>序列化：统一 StringRedisTemplate + 纯 JSON（指定 Class 反序列化，不做 autoType），
 * 规避 RedisConfig 的 FastJson2 @type 白名单约束。</p>
 */
public class MallProductCache
{
    private static final Logger log = LoggerFactory.getLogger(MallProductCache.class);

    private static final String BASE_PREFIX = MallConstants.KEY_PREFIX + "product:base:";
    private static final String STOCK_PREFIX = MallConstants.KEY_PREFIX + "product:stock:";
    private static final String LOCK_PREFIX = MallConstants.KEY_PREFIX + "product:lock:";
    private static final String LIST_PREFIX = MallConstants.KEY_PREFIX + "product:onSale:";
    private static final String ALL_LIST_KEY = LIST_PREFIX + "ALL";
    private static final String LOG_TAG = "[mall-product-cache]";

    private static final int LOCAL_LOCK_STRIPES = 64;

    static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    static final DefaultRedisScript<String> LOCK_SCRIPT = new DefaultRedisScript<>(
            "return redis.call('set', KEYS[1], ARGV[1], 'NX', 'PX', ARGV[2])",
            String.class);

    private final StringRedisTemplate redis;
    private final MallProductMapper productMapper;
    private final MallStockMapper stockMapper;
    private final MallProductCacheProperties props;
    private final MallProductCacheMetrics metrics;
    private final Executor refreshExecutor;
    private final ThreadPoolTaskScheduler delayScheduler;

    /** 进程内分桶锁，降低同 JVM 并发回源竞争 */
    private final ReentrantLock[] localLocks = new ReentrantLock[LOCAL_LOCK_STRIPES];
    /** 逻辑过期异步刷新单飞标记（同一 JVM 同一 id 只提交一次） */
    private final Set<Long> refreshing = ConcurrentHashMap.newKeySet();
    /** 本地回源信号量：Redis 不可用时保护 DB */
    private final Semaphore dbSemaphore;

    /** 连续 Redis 失败计数与降级截止时间戳 */
    private final AtomicInteger consecutiveFailures = new AtomicInteger();
    private volatile long degradeUntil = 0L;

    public MallProductCache(StringRedisTemplate redis,
                            MallProductMapper productMapper,
                            MallStockMapper stockMapper,
                            MallProductCacheProperties props,
                            MallProductCacheMetrics metrics,
                            Executor refreshExecutor,
                            ThreadPoolTaskScheduler delayScheduler)
    {
        this.redis = redis;
        this.productMapper = productMapper;
        this.stockMapper = stockMapper;
        this.props = props;
        this.metrics = metrics;
        this.refreshExecutor = refreshExecutor;
        this.delayScheduler = delayScheduler;
        this.dbSemaphore = new Semaphore(Math.max(1, props.getDbSemaphorePermits()));
        for (int i = 0; i < LOCAL_LOCK_STRIPES; i++) localLocks[i] = new ReentrantLock();
    }

    // ==================== 公开读 API ====================

    /** 单条详情（商品基础信息 + 库存投影），不存在返回 null */
    public ProductVO get(Long productId)
    {
        Map<Long, ProductVO> map = getBatch(Collections.singletonList(productId));
        return map.get(productId);
    }

    /** 只要基础信息（不含库存），不存在返回 null */
    public ProductBaseVO getBase(Long productId)
    {
        Map<Long, ProductBaseVO> map = getBaseBatch(Collections.singletonList(productId));
        return map.get(productId);
    }

    /**
     * 批量获取商品详情：一次 multiGet base，一次 multiGet stock；
     * miss 时单次批量 SQL 回源，彻底消除 N+1。
     */
    public Map<Long, ProductVO> getBatch(Collection<Long> productIds)
    {
        Map<Long, ProductVO> result = new LinkedHashMap<>();
        if (productIds == null || productIds.isEmpty()) return result;
        Set<Long> ids = dedup(productIds);
        Map<Long, ProductBaseVO> bases = getBaseBatch(ids);
        Map<Long, Integer> stocks = getStockBatch(ids);
        for (Long id : ids)
        {
            ProductBaseVO base = bases.get(id);
            if (base == null) continue;
            ProductVO vo = new ProductVO();
            vo.setProductId(base.getProductId());
            vo.setCategoryId(base.getCategoryId());
            vo.setProductName(base.getProductName());
            vo.setSubTitle(base.getSubTitle());
            vo.setPrice(base.getPrice());
            vo.setImage(base.getImage());
            vo.setDescription(base.getDescription());
            vo.setStatus(base.getStatus());
            vo.setCreateTime(base.getCreateTime());
            Integer q = stocks.get(id);
            vo.setQuantity(q == null ? 0 : q);
            result.put(id, vo);
        }
        return result;
    }

    /** 批量获取商品基础信息（逻辑过期 + 空值 + 双层锁） */
    public Map<Long, ProductBaseVO> getBaseBatch(Collection<Long> productIds)
    {
        Map<Long, ProductBaseVO> result = new LinkedHashMap<>();
        if (productIds == null || productIds.isEmpty()) return result;
        Set<Long> ids = dedup(productIds);
        if (isDegraded())
        {
            return loadBaseFromDb(ids, true);
        }
        try
        {
            Map<Long, ProductCacheWrapper> cached = multiGetBase(ids);
            List<Long> misses = new ArrayList<>();
            for (Long id : ids)
            {
                ProductCacheWrapper w = cached.get(id);
                if (w == null)
                {
                    metrics.miss();
                    misses.add(id);
                    continue;
                }
                if (w.isNil())
                {
                    metrics.nullHit();
                    continue;
                }
                if (now() < w.getLogicExpire())
                {
                    metrics.hit();
                    result.put(id, w.getData());
                }
                else
                {
                    metrics.logicExpireHit();
                    // 逻辑过期但物理仍在：异步单飞刷新，立即返回旧值
                    triggerAsyncRefresh(id);
                    result.put(id, w.getData());
                }
            }
            if (!misses.isEmpty())
            {
                result.putAll(loadBaseWithLock(misses));
            }
            onRedisSuccess();
            return result;
        }
        catch (RuntimeException e)
        {
            onRedisFailure(e, "getBaseBatch");
            metrics.dbFallback();
            return loadBaseFromDb(ids, true);
        }
    }

    /** 上架商品 id 列表（缓存 id 集合，5min + 抖动） */
    public List<Long> listOnSaleIds(Long categoryId)
    {
        String key = categoryId == null ? ALL_LIST_KEY : LIST_PREFIX + categoryId;
        if (isDegraded())
        {
            return productMapper.selectOnSaleIdsByCategory(categoryId);
        }
        try
        {
            String raw = redis.opsForValue().get(key);
            if (raw != null)
            {
                metrics.hit();
                return JSON.parseArray(raw, Long.class);
            }
            metrics.miss();
            List<Long> ids = productMapper.selectOnSaleIdsByCategory(categoryId);
            long ttl = props.getListTtlSeconds() + ThreadLocalRandom.current().nextInt(30);
            redis.opsForValue().set(key, JSON.toJSONString(ids), ttl, TimeUnit.SECONDS);
            onRedisSuccess();
            return ids;
        }
        catch (RuntimeException e)
        {
            onRedisFailure(e, "listOnSaleIds");
            metrics.dbFallback();
            return productMapper.selectOnSaleIdsByCategory(categoryId);
        }
    }

    // ==================== 写失效 API ====================

    /** 商品新增/编辑/上下架：先删 base 与列表 key，再延迟双删 */
    public void evictProduct(Long productId)
    {
        if (productId == null) return;
        try
        {
            redis.delete(Collections.singletonList(baseKey(productId)));
            evictAllLists();
            onRedisSuccess();
        }
        catch (RuntimeException e)
        {
            metrics.cacheDeleteFailed();
            onRedisFailure(e, "evictProduct");
        }
        if (delayScheduler != null)
        {
            delayScheduler.schedule(() -> {
                try
                {
                    redis.delete(Collections.singletonList(baseKey(productId)));
                    evictAllLists();
                    onRedisSuccess();
                }
                catch (RuntimeException e)
                {
                    metrics.cacheDeleteFailed();
                    onRedisFailure(e, "delayedDoubleDelete");
                }
            }, java.time.Instant.now().plusMillis(props.getDoubleDeleteDelayMs()));
        }
    }

    /** 库存变更：只删库存投影，不碰商品基础信息 */
    public void evictStock(Long productId)
    {
        if (productId == null) return;
        try
        {
            redis.delete(Collections.singletonList(stockKey(productId)));
            onRedisSuccess();
        }
        catch (RuntimeException e)
        {
            metrics.cacheDeleteFailed();
            onRedisFailure(e, "evictStock");
        }
    }

    /** 批量库存变更 */
    public void evictStocks(Collection<Long> productIds)
    {
        if (productIds == null || productIds.isEmpty()) return;
        List<String> keys = new ArrayList<>();
        for (Long id : dedup(productIds)) keys.add(stockKey(id));
        try
        {
            redis.delete(keys);
            onRedisSuccess();
        }
        catch (RuntimeException e)
        {
            metrics.cacheDeleteFailed();
            onRedisFailure(e, "evictStocks");
        }
    }

    /** 类目/列表失效 */
    public void evictCategory(Long categoryId)
    {
        try
        {
            if (categoryId != null) redis.delete(LIST_PREFIX + categoryId);
            redis.delete(ALL_LIST_KEY);
            onRedisSuccess();
        }
        catch (RuntimeException e)
        {
            metrics.cacheDeleteFailed();
            onRedisFailure(e, "evictCategory");
        }
    }

    /** 主动预热 */
    public void warmUp(Collection<Long> productIds)
    {
        if (productIds == null || productIds.isEmpty()) return;
        Map<Long, ProductBaseVO> bases = loadBaseFromDb(dedup(productIds), false);
        for (Map.Entry<Long, ProductBaseVO> e : bases.entrySet())
        {
            try
            {
                writeBaseCache(e.getKey(), e.getValue());
            }
            catch (RuntimeException ex)
            {
                onRedisFailure(ex, "warmUp");
                return;
            }
        }
        onRedisSuccess();
    }

    // ==================== 库存批量投影 ====================

    private Map<Long, Integer> getStockBatch(Set<Long> ids)
    {
        Map<Long, Integer> result = new HashMap<>();
        if (isDegraded())
        {
            return loadStockFromDb(ids, true);
        }
        try
        {
            List<String> keys = new ArrayList<>(ids.size());
            Map<String, Long> keyToId = new HashMap<>();
            for (Long id : ids)
            {
                String k = stockKey(id);
                keys.add(k);
                keyToId.put(k, id);
            }
            List<String> values = redis.opsForValue().multiGet(keys);
            List<Long> misses = new ArrayList<>();
            for (int i = 0; i < keys.size(); i++)
            {
                String v = values == null ? null : values.get(i);
                Long id = keyToId.get(keys.get(i));
                if (v == null)
                {
                    misses.add(id);
                }
                else
                {
                    try
                    {
                        result.put(id, Integer.parseInt(v));
                    }
                    catch (NumberFormatException ignored)
                    {
                        misses.add(id);
                    }
                }
            }
            if (!misses.isEmpty())
            {
                result.putAll(loadStockFromDb(dedup(misses), false));
            }
            onRedisSuccess();
            return result;
        }
        catch (RuntimeException e)
        {
            onRedisFailure(e, "getStockBatch");
            metrics.dbFallback();
            return loadStockFromDb(ids, true);
        }
    }

    private Map<Long, Integer> loadStockFromDb(Set<Long> ids, boolean fallback)
    {
        Map<Long, Integer> result = new HashMap<>();
        if (ids.isEmpty()) return result;
        boolean acquired = false;
        try
        {
            acquireDbPermit(fallback);
            acquired = true;
            List<MallStock> rows = stockMapper.selectStockByProductIds(ids);
            if (rows != null)
            {
                for (MallStock s : rows)
                {
                    result.put(s.getProductId(), s.getQuantity() == null ? 0 : s.getQuantity());
                }
            }
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
        catch (IllegalStateException e)
        {
            metrics.dbFallback();
            log.warn("{} db fallback limited: {}", LOG_TAG, e.getMessage());
        }
        finally
        {
            if (acquired) dbSemaphore.release();
        }
        if (!isDegraded())
        {
            long ttl = props.getStockTtlSeconds() + ThreadLocalRandom.current().nextInt(Math.max(1, props.getStockTtlJitterSeconds()));
            for (Map.Entry<Long, Integer> e : result.entrySet())
            {
                try
                {
                    redis.opsForValue().set(stockKey(e.getKey()), String.valueOf(e.getValue()), ttl, TimeUnit.SECONDS);
                }
                catch (RuntimeException ignored)
                {
                    break; // 写缓存失败不影响本次返回
                }
            }
        }
        return result;
    }

    // ==================== 基础信息回源与锁 ====================

    private Map<Long, ProductCacheWrapper> multiGetBase(Set<Long> ids)
    {
        Map<Long, ProductCacheWrapper> result = new HashMap<>();
        List<String> keys = new ArrayList<>(ids.size());
        Map<String, Long> keyToId = new HashMap<>();
        for (Long id : ids)
        {
            String k = baseKey(id);
            keys.add(k);
            keyToId.put(k, id);
        }
        List<String> values = redis.opsForValue().multiGet(keys);
        if (values == null) return result;
        for (int i = 0; i < keys.size(); i++)
        {
            String raw = values.get(i);
            if (raw == null) continue;
            try
            {
                result.put(keyToId.get(keys.get(i)), JSON.parseObject(raw, ProductCacheWrapper.class));
            }
            catch (RuntimeException e)
            {
                log.warn("{} parse base cache failed, key={}", LOG_TAG, keys.get(i), e);
            }
        }
        return result;
    }

    private Map<Long, ProductBaseVO> loadBaseWithLock(List<Long> misses)
    {
        Map<Long, ProductBaseVO> result = new LinkedHashMap<>();
        for (Long id : misses)
        {
            if (id == null) continue;
            ReentrantLock lock = localLocks[Math.floorMod(id.hashCode(), LOCAL_LOCK_STRIPES)];
            boolean localAcquired = lock.tryLock();
            try
            {
                // 拿到本地锁后再尝试分布式锁；未拿到本地锁的直接短等重读
                String requestId = UUID.randomUUID().toString();
                boolean distributed = localAcquired && tryDistributedLock(id, requestId);
                if (distributed)
                {
                    try
                    {
                        Map<Long, ProductBaseVO> loaded = loadBaseFromDb(Collections.singleton(id), false);
                        ProductBaseVO vo = loaded.get(id);
                        writeBaseCache(id, vo);
                        if (vo != null) result.put(id, vo);
                        continue;
                    }
                    finally
                    {
                        unlockDistributed(id, requestId);
                    }
                }
                else if (localAcquired)
                {
                    metrics.singleFlightSkipped();
                }
                // 等待别人回填后重读，超时则降级直查 DB
                ProductBaseVO waited = waitAndReread(id);
                if (waited != null)
                {
                    // null 表示空值已确认，也要跳过 DB
                    result.put(id, waited);
                }
                else if (hasNilCache(id))
                {
                    continue;
                }
                else
                {
                    metrics.lockTimeout();
                    Map<Long, ProductBaseVO> direct = loadBaseFromDb(Collections.singleton(id), true);
                    if (direct.get(id) != null) result.put(id, direct.get(id));
                }
            }
            finally
            {
                if (localAcquired) lock.unlock();
            }
        }
        return result;
    }

    private ProductBaseVO waitAndReread(Long id)
    {
        long deadline = now() + props.getLockWaitMs();
        do
        {
            try
            {
                String raw = redis.opsForValue().get(baseKey(id));
                if (raw != null)
                {
                    ProductCacheWrapper w = JSON.parseObject(raw, ProductCacheWrapper.class);
                    if (w.isNil()) return null;
                    if (now() < w.getLogicExpire()) return w.getData();
                }
                Thread.sleep(20L);
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                break;
            }
            catch (RuntimeException e)
            {
                onRedisFailure(e, "waitAndReread");
                break;
            }
        } while (now() < deadline);
        return null;
    }

    private boolean hasNilCache(Long id)
    {
        try
        {
            String raw = redis.opsForValue().get(baseKey(id));
            return raw != null && JSON.parseObject(raw, ProductCacheWrapper.class).isNil();
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }

    private void triggerAsyncRefresh(Long id)
    {
        if (!refreshing.add(id))
        {
            metrics.singleFlightSkipped();
            return;
        }
        String requestId = UUID.randomUUID().toString();
        try
        {
            if (!tryDistributedLock(id, requestId))
            {
                refreshing.remove(id);
                metrics.singleFlightSkipped();
                return;
            }
        }
        catch (RuntimeException e)
        {
            refreshing.remove(id);
            onRedisFailure(e, "triggerAsyncRefresh");
            return;
        }
        try
        {
            refreshExecutor.execute(() -> {
                try
                {
                    ProductBaseVO fresh = loadBaseFromDb(Collections.singleton(id), false).get(id);
                    writeBaseCache(id, fresh);
                    metrics.refreshSuccess();
                }
                catch (RuntimeException e)
                {
                    metrics.refreshFailed();
                    log.warn("{} async refresh failed, productId={}", LOG_TAG, id, e);
                }
                finally
                {
                    refreshing.remove(id);
                    unlockDistributed(id, requestId);
                }
            });
        }
        catch (RuntimeException e)
        {
            refreshing.remove(id);
            unlockDistributed(id, requestId);
            metrics.refreshFailed();
            log.warn("{} submit refresh task failed, productId={}", LOG_TAG, id, e);
        }
    }

    private Map<Long, ProductBaseVO> loadBaseFromDb(Collection<Long> ids, boolean fallback)
    {
        Map<Long, ProductBaseVO> result = new LinkedHashMap<>();
        Set<Long> dedup = dedup(ids);
        if (dedup.isEmpty()) return result;
        List<Long> chunk = new ArrayList<>(dedup);
        for (int start = 0; start < chunk.size(); start += props.getBatchLimit())
        {
            List<Long> sub = chunk.subList(start, Math.min(start + props.getBatchLimit(), chunk.size()));
            boolean acquired = false;
            try
            {
                acquireDbPermit(fallback);
                acquired = true;
                List<MallProduct> rows = productMapper.selectByIds(sub);
                if (rows != null)
                {
                    for (MallProduct p : rows)
                    {
                        ProductVO vo = new ProductVO();
                        vo.setProductId(p.getProductId());
                        vo.setCategoryId(p.getCategoryId());
                        vo.setProductName(p.getProductName());
                        vo.setSubTitle(p.getSubTitle());
                        vo.setPrice(p.getPrice());
                        vo.setImage(p.getImage());
                        vo.setDescription(p.getDescription());
                        vo.setStatus(p.getStatus());
                        vo.setCreateTime(p.getCreateTime());
                        result.put(p.getProductId(), ProductBaseVO.from(vo));
                    }
                }
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                break;
            }
            catch (IllegalStateException e)
            {
                metrics.dbFallback();
                log.warn("{} db fallback limited: {}", LOG_TAG, e.getMessage());
                break;
            }
            finally
            {
                if (acquired) dbSemaphore.release();
            }
        }
        return result;
    }

    private void writeBaseCache(Long id, ProductBaseVO data)
    {
        long logicExpire = now() + props.getLogicExpireSeconds() * 1000L;
        ProductCacheWrapper wrapper = data == null ? ProductCacheWrapper.nil() : ProductCacheWrapper.of(data, logicExpire);
        long ttl = data == null
                ? props.getNilTtlSeconds() + ThreadLocalRandom.current().nextInt(Math.max(1, props.getNilTtlJitterSeconds()))
                : props.getLogicExpireSeconds() + props.getPhysicalBufferSeconds()
                  + ThreadLocalRandom.current().nextInt(Math.max(1, props.getTtlJitterSeconds()));
        redis.opsForValue().set(baseKey(id), JSON.toJSONString(wrapper), ttl, TimeUnit.SECONDS);
    }

    // ==================== 分布式锁（SETNX + Lua 校验释放） ====================

    private boolean tryDistributedLock(Long id, String requestId)
    {
        String result = redis.execute(LOCK_SCRIPT, Collections.singletonList(lockKey(id)),
                requestId, String.valueOf(props.getLockTimeoutMs()));
        return "OK".equals(result);
    }

    private void unlockDistributed(Long id, String requestId)
    {
        try
        {
            redis.execute(UNLOCK_SCRIPT, Collections.singletonList(lockKey(id)), requestId);
        }
        catch (RuntimeException e)
        {
            metrics.cacheDeleteFailed();
            log.warn("{} unlock failed, productId={}", LOG_TAG, id, e);
        }
    }

    // ==================== 降级与指标 ====================

    private boolean isDegraded()
    {
        return now() < degradeUntil;
    }

    private void onRedisSuccess()
    {
        consecutiveFailures.set(0);
    }

    private void onRedisFailure(RuntimeException e, String op)
    {
        int n = consecutiveFailures.incrementAndGet();
        if (n >= props.getDegradeThreshold() && !isDegraded())
        {
            degradeUntil = now() + props.getDegradeCooldownMs();
            log.warn("{} redis unavailable in {}, enter degrade for {}ms", LOG_TAG, op, props.getDegradeCooldownMs(), e);
        }
        else
        {
            log.warn("{} redis error in {}", LOG_TAG, op, e);
        }
    }

    private void acquireDbPermit(boolean fallback) throws InterruptedException
    {
        if (fallback)
        {
            if (!dbSemaphore.tryAcquire(200, TimeUnit.MILLISECONDS))
            {
                throw new IllegalStateException("db fallback concurrency limit reached");
            }
        }
        else
        {
            dbSemaphore.acquire();
        }
    }

    private void evictAllLists()
    {
        try
        {
            Collection<String> keys = redis.keys(LIST_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) redis.delete(keys);
        }
        catch (RuntimeException e)
        {
            metrics.cacheDeleteFailed();
            onRedisFailure(e, "evictAllLists");
        }
    }

    private static Set<Long> dedup(Collection<Long> ids)
    {
        Set<Long> out = new LinkedHashSet<>();
        if (ids != null) for (Long id : ids) if (id != null && id > 0) out.add(id);
        return out;
    }

    private static String baseKey(Long id) { return BASE_PREFIX + id; }
    private static String stockKey(Long id) { return STOCK_PREFIX + id; }
    private static String lockKey(Long id) { return LOCK_PREFIX + id; }
    private static long now() { return System.currentTimeMillis(); }
}
