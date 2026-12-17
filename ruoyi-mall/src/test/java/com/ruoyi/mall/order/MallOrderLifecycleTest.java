package com.ruoyi.mall.order;

import com.ruoyi.mall.redtest.TestEnv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 司马懿 · QA Red Test
 * 覆盖 P0-07 ~ P0-10（创建不扣库、发货计时、超时自动收货、手动确认收货）
 * 断言依据：tasks/test.md §1.2 / §4.2、specs/order/backend/spec.md、design/backend.md §6、api.md §3。
 *
 * 红因：被测 Service/Job 当前为 src/test 桩，统一抛 NOT_IMPLEMENTED。
 */
class MallOrderLifecycleTest {

    private static final long MEMBER = 100L;
    private static final long ORDER = 1000L;
    private static final long PRODUCT = 200L;
    private static final long NOW = 1_700_000_000L;

    // ===== P0-07 创建订单不扣库存 =====
    @Test
    @DisplayName("P0-07 创建订单：生成待支付订单0、库存与创建前一致")
    void createOrder_noStockDeduct() {
        TestEnv env = new TestEnv().stock(PRODUCT, 10);
        MallOrderService svc = new MallOrderService(env);

        TestEnv.OrderCreateBody body = new TestEnv.OrderCreateBody();
        body.items.add(new TestEnv.OrderItem(PRODUCT, 3));
        body.receiverName = "张三";
        body.receiverPhone = "13800000000";
        body.receiverAddress = "深圳市南山区";

        long orderId = svc.createOrder(body, MEMBER); // RED: 桩抛 NOT_IMPLEMENTED

        assertTrue(orderId > 0, "应生成有效订单ID");
        assertEquals("0", env.orders.get(orderId).status, "新订单应为待支付(0)");
        assertEquals(10, env.quantityOf(PRODUCT), "创建订单不得扣减库存");
    }

    // ===== P0-08 发货启动 1h 计时 =====
    @Test
    @DisplayName("P0-08 发货：订单置2、写deliver_time、ZADD延迟任务score=deliverTime+3600")
    void deliver_startAutoReceiveTimer() {
        TestEnv env = new TestEnv().stock(PRODUCT, 7)
                                   .order(ORDER, MEMBER, "1", PRODUCT, 3); // 待发货
        MallOrderService svc = new MallOrderService(env, () -> NOW,
                mock(com.ruoyi.mall.inventory.MallStockService.class));

        svc.deliver(ORDER);

        assertEquals("2", env.orders.get(ORDER).status, "发货后订单应为待收货(2)");
        assertNotNull(env.orders.get(ORDER).deliverTime, "应记录 deliver_time");
        assertEquals(1, env.zaddCalls.size(), "应调用一次 ZADD 注册延迟任务");
        double expectedScore = NOW + 3600;
        assertTrue(env.zsetContains(TestEnv.AUTO_RECEIVE_ZSET, String.valueOf(ORDER)),
                "订单应进入自动收货 ZSet");
        assertEquals(expectedScore, env.scoreOf(TestEnv.AUTO_RECEIVE_ZSET, String.valueOf(ORDER)), 1e-9,
                "ZSet score 应为 deliverTime+3600 秒");
    }

    // ===== P0-09 超时自动确认收货 =====
    @Test
    @DisplayName("P0-09 超时自动收货：到期订单条件置3、写receive_time、ZREM")
    void autoReceive_dueOrder() {
        TestEnv env = new TestEnv().stock(PRODUCT, 7)
                                   .order(ORDER, MEMBER, "2", PRODUCT, 3);
        env.orders.get(ORDER).deliverTime = "2026-12-17 10:00:00";
        env.zadd(TestEnv.AUTO_RECEIVE_ZSET, NOW - 10, String.valueOf(ORDER)); // 已到期
        AutoReceiveJob job = new AutoReceiveJob(env);

        job.autoReceiveDueOrders(NOW); // RED: 桩抛 NOT_IMPLEMENTED

        assertEquals("3", env.orders.get(ORDER).status, "到期订单应自动转为已完成(3)");
        assertNotNull(env.orders.get(ORDER).receiveTime, "应记录 receive_time");
        assertEquals(1, env.zremCalls.size(), "处理后应 ZREM 移除延迟任务");
    }

    @Test
    @DisplayName("P0-09 子用例：已被退货(status=4)的订单不被自动收货覆盖")
    void autoReceive_skipReturnedOrder() {
        TestEnv env = new TestEnv().stock(PRODUCT, 7)
                                   .order(ORDER, MEMBER, "4", PRODUCT, 3); // 售后中
        env.zadd(TestEnv.AUTO_RECEIVE_ZSET, NOW - 10, String.valueOf(ORDER));
        AutoReceiveJob job = new AutoReceiveJob(env);

        job.autoReceiveDueOrders(NOW); // RED: 桩抛 NOT_IMPLEMENTED

        assertEquals("4", env.orders.get(ORDER).status, "售后中订单不得被自动置3覆盖");
        assertEquals(0, env.zremCalls.size(), "非目标状态不应被 ZREM 消费");
    }

    // ===== P0-10 手动确认收货 =====
    @Test
    @DisplayName("P0-10 手动确认收货：窗口内置3、写receive_time、ZREM")
    void confirmReceive_manual() {
        TestEnv env = new TestEnv().stock(PRODUCT, 7)
                                   .order(ORDER, MEMBER, "2", PRODUCT, 3);
        env.zadd(TestEnv.AUTO_RECEIVE_ZSET, NOW + 3600, String.valueOf(ORDER));
        MallOrderService svc = new MallOrderService(env);

        svc.confirmReceive(ORDER, MEMBER); // RED: 桩抛 NOT_IMPLEMENTED

        assertEquals("3", env.orders.get(ORDER).status, "确认后订单应立即转为已完成(3)");
        assertNotNull(env.orders.get(ORDER).receiveTime, "应记录 receive_time");
        assertEquals(1, env.zremCalls.size(), "应 ZREM 移除延迟任务");
        assertFalse(env.zsetContains(TestEnv.AUTO_RECEIVE_ZSET, String.valueOf(ORDER)),
                "延迟队列中不应再包含该订单");
    }
}
