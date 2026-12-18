package com.ruoyi.mall.repository;

import com.ruoyi.mall.redtest.TestEnv;

/**
 * 订单仓储抽象（生产版由 MyBatis Mapper 实现）。
 * 用 TestEnv.Order 作为领域对象载体，保持内存中止版与生产版接口一致。
 */
public interface OrderRepository
{
    TestEnv.Order get(long orderId);

    void save(TestEnv.Order order);

    long nextOrderId();

    /** 扫描自动收货 ZSet 中到期（score <= now）的订单号 */
    java.util.Set<String> findDueOrderIds(String zset, long now);

    /** 条件更新：仅当订单仍为待收货(2)时置完成(3)，返回影响行数（0 表示已被其它流程处理） */
    int completeIfToReceive(long orderId, String receiveTime, String zset);

    /** 将订单移出自动收货延迟队列 */
    void zremAutoReceive(String zset, long orderId);

    /** 发货时注册自动收货延迟任务：ZADD score=expireEpochSec，member=orderId */
    void zaddAutoReceive(long orderId, long expireEpochSec);
}
