package com.ruoyi.mall.config;

import com.ruoyi.mall.order.AutoReceiveJob;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 生产调度器：周期性驱动自动收货业务（Redis ZSet 到期扫描 + 条件更新 + 后置 ZREM）。
 * 规则集中在 {@link AutoReceiveJob}，本类仅按固定间隔触发。
 */
@Component
public class AutoReceiveScheduler
{
    @Autowired
    private AutoReceiveJob autoReceiveJob;

    @Scheduled(fixedDelayString = "${mall.order.auto-receive-fixed-delay:60000}")
    public void run()
    {
        long now = System.currentTimeMillis() / 1000L;
        autoReceiveJob.autoReceiveDueOrders(now);
    }
}
