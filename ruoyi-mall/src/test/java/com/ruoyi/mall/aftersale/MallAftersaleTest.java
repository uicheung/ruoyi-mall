package com.ruoyi.mall.aftersale;

import com.ruoyi.mall.redtest.TestEnv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 司马懿 · QA Red Test
 * 覆盖 P0-11 ~ P0-13（窗口内申请退货、同意回退库存、不同意不改库存）
 * 断言依据：tasks/test.md §1.3 / §4.2、specs/aftersale|inventory/backend/spec.md、design/backend.md §4.2、api.md §5。
 *
 * 红因：被测 Service 当前为 src/test 桩，统一抛 NOT_IMPLEMENTED。
 */
class MallAftersaleTest {

    private static final long MEMBER = 100L;
    private static final long ORDER = 1000L;
    private static final long PRODUCT = 200L;
    private static final long AFTERSALE = 3000L;
    private static final long NOW = 1_700_000_000L;

    // ===== P0-11 窗口内提交退货申请 =====
    @Test
    @DisplayName("P0-11 窗口内退货申请：创建售后单0、订单置4、移出自动收货队列")
    void applyReturn_inWindow() {
        TestEnv env = new TestEnv().stock(PRODUCT, 7)
                                   .order(ORDER, MEMBER, "2", PRODUCT, 3);
        env.orders.get(ORDER).deliverTime = "2026-12-17 10:00:00";
        env.zadd(TestEnv.AUTO_RECEIVE_ZSET, NOW + 3600, String.valueOf(ORDER));
        MallAftersaleService svc = new MallAftersaleService(env);

        long aftersaleId = svc.applyReturn(new TestEnv.AftersaleCreateBody(ORDER, "尺寸不合适"), MEMBER);

        assertTrue(aftersaleId > 0, "应创建有效售后单");
        assertEquals("0", env.aftersales.get(aftersaleId).status, "售后单应为待审核(0)");
        assertEquals("4", env.orders.get(ORDER).status, "订单应转为售后退货中(4)");
        assertEquals(1, env.zremCalls.size(), "应 ZREM 移出自动收货队列，阻止被自动覆盖");
    }

    // ===== P0-12 同意退货回退库存 =====
    @Test
    @DisplayName("P0-12 同意退货：回退库存、写R流水、订单置5、售后置1")
    void audit_approve_refundStock() {
        TestEnv env = new TestEnv().stock(PRODUCT, 7)
                                   .order(ORDER, MEMBER, "4", PRODUCT, 3)
                                   .aftersale(AFTERSALE, ORDER, MEMBER, "0", "质量问题");
        MallAftersaleService svc = new MallAftersaleService(env);

        svc.audit(AFTERSALE, true);

        assertEquals(10, env.quantityOf(PRODUCT), "库存应回退3：7+3=10");
        assertEquals(1, env.logCount("R"), "应写一条回退流水(change_type=R)");
        assertEquals("5", env.orders.get(ORDER).status, "订单应转为已退货(5)");
        assertEquals("1", env.aftersales.get(AFTERSALE).status, "售后单应转为同意(1)");
    }

    // ===== P0-13 不同意退货不改库存 =====
    @Test
    @DisplayName("P0-13 不同意退货：售后置2、库存/订单不变、无R流水")
    void audit_reject_noStockChange() {
        TestEnv env = new TestEnv().stock(PRODUCT, 7)
                                   .order(ORDER, MEMBER, "4", PRODUCT, 3)
                                   .aftersale(AFTERSALE, ORDER, MEMBER, "0", "不想要了");
        MallAftersaleService svc = new MallAftersaleService(env);

        svc.audit(AFTERSALE, false); // RED: 桩抛 NOT_IMPLEMENTED

        assertEquals("2", env.aftersales.get(AFTERSALE).status, "售后单应转为不同意(2)");
        assertEquals(7, env.quantityOf(PRODUCT), "库存应保持不变");
        assertEquals(0, env.logCount("R"), "不应产生回退流水");
        assertEquals("4", env.orders.get(ORDER).status, "订单状态应保持不变");
    }
}
