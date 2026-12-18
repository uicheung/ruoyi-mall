package com.ruoyi.mall.repository;

/**
 * 模拟支付开关仓储抽象（内存版由 TestEnv 实现，生产版走 Redis String）。
 * mode 覆盖仅作用于本次支付，不写全局开关。
 */
public interface PaySwitchRepository
{
    /** 读全局开关（SUCCESS/FAIL） */
    String getGlobal();

    /** 写全局开关（管理端 PUT 使用） */
    void setGlobal(String mode);
}
