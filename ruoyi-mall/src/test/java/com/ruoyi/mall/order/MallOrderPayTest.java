package com.ruoyi.mall.order;

import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.redtest.TestEnv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 司马懿 · QA Red Test
 * 覆盖 P0-01 ~ P0-06（支付成功/库存不足/支付失败/mode 覆盖/订单归属）
 * 断言依据：tasks/test.md §1.1 / §4.2、specs/order|inventory/backend/spec.md、design/backend.md §4/§5、api.md §3/§6。
 *
 * 红因说明：被测 Service 当前为 src/test 桩，方法统一抛 NOT_IMPLEMENTED；
 * 因此每个用例都会在调用处红。Green 阶段实现后，以下断言即为验收判据。
 */
class MallOrderPayTest {

    private static final long MEMBER = 100L;
    private static final long OTHER_MEMBER = 999L;
    private static final long ORDER = 1000L;
    private static final long PRODUCT = 200L;

    private TestEnv envWithOrder(int stockQty, int orderQty) {
        return new TestEnv().stock(PRODUCT, stockQty)
                            .order(ORDER, MEMBER, "0", PRODUCT, orderQty);
    }

    // ===== P0-01 支付成功且库存充足 =====
    @Test
    @DisplayName("P0-01 支付成功：订单置1、按数量扣库、写D流水、记pay_time")
    void pay_success_deductStock() {
        TestEnv env = envWithOrder(10, 3);
        MallOrderService svc = new MallOrderService(env);

        // 支付成功应返回成功结果、扣库、写 D 流水、记录 pay_time
        TestEnv.PayResult r = svc.pay(ORDER, MEMBER, "SUCCESS");

        assertNotNull(r, "支付应返回结果对象");
        assertTrue(r.success, "支付成功时 success=true");
        assertEquals("1", r.status, "订单应转为待发货(1)");
        assertEquals(7, env.quantityOf(PRODUCT), "库存应由10扣减3变为7");
        assertEquals(1, env.logCount("D"), "应写一条扣减流水(change_type=D)");
        assertNotNull(env.orders.get(ORDER).payTime, "应记录 pay_time");
    }

    // ===== P0-02 库存不足回滚订单 =====
    @Test
    @DisplayName("P0-02 库存不足：不扣库、订单回滚为6、提示库存不足、库存不为负")
    void pay_insufficientStock_rollback() {
        TestEnv env = envWithOrder(2, 5); // 库存2 < 需求5
        MallOrderService svc = new MallOrderService(env);

        MallException ex = assertThrows(MallException.class,
                () -> svc.pay(ORDER, MEMBER, "SUCCESS"),
                "库存不足应抛业务异常");
        assertTrue(ex.getMessage().contains("库存不足"), "异常信息应提示库存不足");

        assertEquals(2, env.quantityOf(PRODUCT), "库存应保持原值2，不得扣成负数");
        assertTrue(env.quantityOf(PRODUCT) >= 0, "库存不得为负");
        assertEquals("6", env.orders.get(ORDER).status, "订单应回滚为支付失败(6)");
    }

    // ===== P0-03 支付失败不扣库存 =====
    @Test
    @DisplayName("P0-03 支付失败：订单置6、库存零变动、无D流水")
    void pay_fail_noStockChange() {
        TestEnv env = envWithOrder(10, 3);
        MallOrderService svc = new MallOrderService(env);
        env.globalSwitch = "FAIL";

        TestEnv.PayResult r = svc.pay(ORDER, MEMBER, null); // 未传 mode，回退全局 FAIL

        assertNotNull(r);
        assertFalse(r.success, "支付失败时 success=false");
        assertEquals("6", r.status, "订单应为支付失败(6)");
        assertEquals(10, env.quantityOf(PRODUCT), "库存应与支付前完全一致");
        assertEquals(0, env.logCount("D"), "不应产生任何扣减流水");
    }

    // ===== P0-04 本次 mode=SUCCESS 覆盖全局 FAIL，且全局不变 =====
    @Test
    @DisplayName("P0-04 mode=SUCCESS 覆盖全局FAIL：本次成功、全局开关仍为FAIL")
    void pay_modeSuccess_overrideGlobalFail() {
        TestEnv env = envWithOrder(10, 3);
        env.globalSwitch = "FAIL";
        MallOrderService svc = new MallOrderService(env);

        TestEnv.PayResult r = svc.pay(ORDER, MEMBER, "SUCCESS");

        assertNotNull(r);
        assertTrue(r.success, "本次应按成功处理");
        assertEquals("1", r.status, "订单应转为待发货(1)");
        assertEquals(7, env.quantityOf(PRODUCT), "应扣减库存");
        assertEquals("FAIL", svc.getGlobalSwitch(), "全局开关必须仍为FAIL，不被本次覆盖改写");
    }

    // ===== P0-05 本次 mode=FAIL 覆盖全局 SUCCESS，且全局不变 =====
    @Test
    @DisplayName("P0-05 mode=FAIL 覆盖全局SUCCESS：本次失败、全局开关仍为SUCCESS")
    void pay_modeFail_overrideGlobalSuccess() {
        TestEnv env = envWithOrder(10, 3);
        env.globalSwitch = "SUCCESS";
        MallOrderService svc = new MallOrderService(env);

        TestEnv.PayResult r = svc.pay(ORDER, MEMBER, "FAIL");

        assertNotNull(r);
        assertFalse(r.success, "本次应按失败处理");
        assertEquals("6", r.status, "订单应为支付失败(6)");
        assertEquals(10, env.quantityOf(PRODUCT), "库存不应变化");
        assertEquals("SUCCESS", svc.getGlobalSwitch(), "全局开关必须仍为SUCCESS，不被本次覆盖改写");
    }

    // ===== P0-06 非本人订单支付被拒 =====
    @Test
    @DisplayName("P0-06 越权：会员对非本人订单支付被拒，订单与库存不变")
    void pay_otherMemberOrder_rejected() {
        TestEnv env = envWithOrder(10, 3); // 订单归属 MEMBER
        MallOrderService svc = new MallOrderService(env);

        assertThrows(MallException.class,
                () -> svc.pay(ORDER, OTHER_MEMBER, "SUCCESS"),
                "非本人订单支付应被拒绝");

        assertEquals("0", env.orders.get(ORDER).status, "被越权访问的订单状态应保持待支付(0)不变");
        assertEquals(10, env.quantityOf(PRODUCT), "库存不得因越权支付发生变化");
    }
}
