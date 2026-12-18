package com.ruoyi.mall.repository;

import com.ruoyi.mall.redtest.TestEnv;

/**
 * 售后仓储抽象（生产版由 MyBatis Mapper 实现）。
 */
public interface AftersaleRepository
{
    TestEnv.Aftersale getAftersale(long aftersaleId);

    void saveAftersale(TestEnv.Aftersale aftersale);

    long nextAftersaleId();

    /** 读取关联订单（提交退货时校验归属与状态） */
    TestEnv.Order getOrder(long orderId);

    /** 持久化订单状态变更（退货申请/审核同意后订单状态需落库） */
    void saveOrder(TestEnv.Order order);

    /** 将订单移出自动收货延迟队列（提交退货后阻止自动覆盖） */
    void zremAutoReceive(long orderId);
}
