package com.ruoyi.mall.config;

import com.ruoyi.mall.aftersale.MallAftersaleService;
import com.ruoyi.mall.cache.MallProductCache;
import com.ruoyi.mall.cache.MallProductCacheMetrics;
import com.ruoyi.mall.cache.MallProductCacheProperties;
import com.ruoyi.mall.cart.MallCartService;
import com.ruoyi.mall.mapper.MallProductMapper;
import com.ruoyi.mall.mapper.MallStockMapper;
import com.ruoyi.mall.inventory.MallStockService;
import com.ruoyi.mall.member.MallMemberService;
import com.ruoyi.mall.order.AutoReceiveJob;
import com.ruoyi.mall.order.MallOrderService;
import com.ruoyi.mall.repository.AddressRepository;
import com.ruoyi.mall.repository.CartRepository;
import com.ruoyi.mall.repository.AftersaleRepository;
import com.ruoyi.mall.repository.MemberRepository;
import com.ruoyi.mall.repository.OrderRepository;
import com.ruoyi.mall.repository.PaySwitchRepository;
import com.ruoyi.mall.repository.StockRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.function.LongSupplier;

/**
 * 生产装配：用真实仓储（MyBatis/Redis）构造业务 Service bean。
 * 不改动内存版 Service 的业务逻辑，仅通过「接口构造」注入生产实现。
 */
@Configuration
public class MallProductionConfig
{
    private final LongSupplier clock = () -> System.currentTimeMillis() / 1000L;

    @Bean
    public MallStockService mallStockService(StockRepository stockRepository)
    {
        return new MallStockService(stockRepository);
    }

    @Bean
    public MallOrderService mallOrderService(OrderRepository orderRepository,
                                             StockRepository stockRepository,
                                             PaySwitchRepository paySwitchRepository,
                                             MallStockService mallStockService,
                                             AddressRepository addressRepository)
    {
        MallOrderService service = new MallOrderService(orderRepository, stockRepository, paySwitchRepository, clock, mallStockService);
        service.setAddressRepository(addressRepository);
        return service;
    }

    /** 地址规则实现：显式注册，bean 名区分于 service.MallAddressService 的默认名，避免冲突 */
    @Bean
    public com.ruoyi.mall.address.MallAddressService mallAddressServiceCore(AddressRepository addressRepository)
    {
        return new com.ruoyi.mall.address.MallAddressService(addressRepository);
    }

    @Bean
    public MallAftersaleService mallAftersaleService(AftersaleRepository aftersaleRepository,
                                                     StockRepository stockRepository,
                                                     MallStockService mallStockService)
    {
        return new MallAftersaleService(aftersaleRepository, stockRepository, clock, mallStockService);
    }

    @Bean
    public MallMemberService mallMemberService(MemberRepository memberRepository)
    {
        return new MallMemberService(memberRepository);
    }

    @Bean
    public MallCartService mallCartService(CartRepository cartRepository,
                                           MallProductMapper productMapper,
                                           MallProductCache productCache)
    {
        return new MallCartService(cartRepository, productMapper, productCache);
    }

    @Bean
    public AutoReceiveJob autoReceiveJob(OrderRepository orderRepository)
    {
        return new AutoReceiveJob(orderRepository, clock);
    }

    @Bean
    public MallProductCacheProperties mallProductCacheProperties()
    {
        return new MallProductCacheProperties();
    }

    @Bean
    public MallProductCacheMetrics mallProductCacheMetrics()
    {
        return new MallProductCacheMetrics();
    }

    @Bean(name = "mallProductCacheRefreshExecutor")
    public ThreadPoolTaskExecutor mallProductCacheRefreshExecutor()
    {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("mall-cache-refresh-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        return executor;
    }

    @Bean(name = "mallProductCacheDelayScheduler")
    public ThreadPoolTaskScheduler mallProductCacheDelayScheduler()
    {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("mall-cache-delay-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        return scheduler;
    }

    @Bean
    public MallProductCache mallProductCache(StringRedisTemplate stringRedisTemplate,
                                             MallProductMapper productMapper,
                                             MallStockMapper stockMapper,
                                             MallProductCacheProperties props,
                                             MallProductCacheMetrics metrics,
                                             @Qualifier("mallProductCacheRefreshExecutor") Executor refreshExecutor,
                                             @Qualifier("mallProductCacheDelayScheduler") ThreadPoolTaskScheduler delayScheduler)
    {
        return new MallProductCache(stringRedisTemplate, productMapper, stockMapper, props, metrics,
                refreshExecutor, delayScheduler);
    }
}
