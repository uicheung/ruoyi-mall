package com.ruoyi.mall.order;

import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.OrderRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * H5 商城自动收货任务（Redis ZSet 延迟队列 + 条件更新 + 后置 ZREM）。
 *
 * <p>发货时 ZADD score=deliverTime+窗口；本任务扫描 score<=now 的订单，
 * 仅对仍为「待收货(2)」的订单条件置3，成功后再 ZREM（失败下轮重试，保证不丢）。
 * 已被退货(status=4/5)等状态一律跳过，避免覆盖。</p>
 */
public class AutoReceiveJob {

    private static final DateTimeFormatter DTF =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final OrderRepository orders;
    /** 可注入时钟（供生产调度/测试使用；autoReceiveDueOrders 的 now 由调用方传入） */
    private final LongSupplier nowEpochSec;

    public AutoReceiveJob() {
        this(null);
    }

    public AutoReceiveJob(TestEnv env) {
        this(env, () -> System.currentTimeMillis() / 1000L);
    }

    /** 生产版接入构造：直接注入订单仓储接口 */
    public AutoReceiveJob(OrderRepository orders, LongSupplier nowEpochSec) {
        this.orders = orders;
        this.nowEpochSec = nowEpochSec == null ? () -> System.currentTimeMillis() / 1000L : nowEpochSec;
    }

    /**
     * 扫描到期订单：条件 UPDATE WHERE status='2' 置3、写 receiveTime、ZREM。
     * 非目标状态（如已退货 4）不更新、不 ZREM。
     */
    public void autoReceiveDueOrders(long nowEpochSec) {
        if (orders == null) return;
        Set<String> due = orders.findDueOrderIds(TestEnv.AUTO_RECEIVE_ZSET, nowEpochSec);
        if (due == null || due.isEmpty()) return;

        String receiveTime = DTF.format(LocalDateTime.ofInstant(
                Instant.ofEpochSecond(nowEpochSec), ZoneId.systemDefault()));
        for (String member : due) {
            long orderId;
            try {
                orderId = Long.parseLong(member);
            } catch (NumberFormatException ex) {
                continue;
            }
            // 条件更新：影响行数=0 表示已被其它流程处理（如退货），放弃本次流转
            int affected = orders.completeIfToReceive(orderId, receiveTime, TestEnv.AUTO_RECEIVE_ZSET);
            if (affected > 0) {
                orders.zremAutoReceive(TestEnv.AUTO_RECEIVE_ZSET, orderId);
            }
        }
    }
}
