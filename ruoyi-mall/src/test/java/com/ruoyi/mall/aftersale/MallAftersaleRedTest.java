package com.ruoyi.mall.aftersale;

import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.domain.MallOrder;
import com.ruoyi.mall.domain.MallOrderItem;
import com.ruoyi.mall.redtest.TestEnv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 司马懿 · QA Red Test（阶段4）：h5-mall-optimizations 专项新增行为。
 *
 * <p>本测试针对「当前未实现」的后端代码，先跑出红：
 * 1) productName/price 回填（MallAssembler.toOrder 当前未回填）；
 * 2) 退款窗口（status=3 入口、receive_time 起算、右开区间、参数控制）；
 * 3) 退款类型 ONLY_REFUND / RETURN_REFUND；
 * 4) 重复申请；
 * 5) audit 同意/拒绝 + refund_status 写入。
 *
 * <p>为兼容“实现尚未落地”的现状，测试通过反射读写将来会新增的字段
 * （type / refundStatus / 配置注入字段），并用固定时钟与 TestEnv 内存仓储隔离 DB/Redis。
 * 当前代码缺少这些行为 → 断言失败或抛 NoSuchFieldException → 红。
 * 实现完成后测试无需修改即可转绿（Green 阶段由实现 owner 负责）。
 */
class MallAftersaleRedTest {

    private static final long MEMBER = 100L;
    private static final long ORDER = 1000L;
    private static final long PRODUCT = 200L;
    private static final long AFTERSALE = 3000L;
    private static final long NOW = 1_700_000_000L; // 固定“现在”（秒）
    private static final String CONFIG_KEY = "after.sales.processing.time";

    // ===== 反射工具 =====

    /** 调用包可见的 MallAssembler.toOrder(MallOrder, List<MallOrderItem>) */
    @SuppressWarnings("unchecked")
    private static TestEnv.Order assemble(MallOrder o, List<MallOrderItem> items) {
        try {
            Class<?> cls = Class.forName("com.ruoyi.mall.repository.impl.MallAssembler");
            Method m = cls.getDeclaredMethod("toOrder", MallOrder.class, List.class);
            m.setAccessible(true);
            return (TestEnv.Order) m.invoke(null, o, items);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("MallAssembler.toOrder 不可调用", e);
        }
    }

    /** 尽力给对象设置字段（含父类）；字段不存在时返回 false，不直接失败 */
    private static boolean trySetField(Object target, String name, Object value) {
        Field f = findField(target.getClass(), name);
        if (f == null) {
            return false;
        }
        try {
            f.setAccessible(true);
            f.set(target, value);
            return true;
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    /** 读对象字段；字段不存在时抛 AssertionError（测试红） */
    private static Object getField(Object target, String name) {
        Field f = findField(target.getClass(), name);
        if (f == null) {
            throw new AssertionError("缺少字段 " + name + "（功能未实现）");
        }
        try {
            f.setAccessible(true);
            return f.get(target);
        } catch (IllegalAccessException e) {
            throw new AssertionError("无法读取字段 " + name, e);
        }
    }

    private static Field findField(Class<?> cls, String name) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // 继续向上查找
            }
        }
        return null;
    }

    /** 构造售后申请体并设置 type（反射，兼容字段尚未新增；缺失时忽略，由业务断言判定红） */
    private static TestEnv.AftersaleCreateBody body(long orderId, String reason, String type) {
        TestEnv.AftersaleCreateBody b = new TestEnv.AftersaleCreateBody(orderId, reason);
        trySetField(b, "type", type);
        return b;
    }

    /** 用固定时钟构造服务，并把窗口配置写入 TestEnv 内存替身 */
    private static MallAftersaleService service(TestEnv env) {
        env.redisStrings.put(CONFIG_KEY, "1"); // 模拟 sys_config 配置（单位小时）
        return new MallAftersaleService(env, () -> NOW, null);
    }

    /** 播种一个 status=3（已完成）且有 receiveTime 的订单 */
    private static TestEnv completedOrder(long minutesAgo) {
        TestEnv env = new TestEnv().stock(PRODUCT, 10);
        TestEnv.Order order = env.orders.get(ORDER) == null
                ? new TestEnv.Order(ORDER, MEMBER, "3") : env.orders.get(ORDER);
        order.status = "3";
        order.receiveTime = fmt(NOW - minutesAgo * 60L);
        order.payAmount = "100.00";
        order.items.add(new TestEnv.OrderItem(PRODUCT, 3));
        env.orders.put(ORDER, order);
        return env;
    }

    private static String fmt(long epochSec) {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                .format(new Date(epochSec * 1000L));
    }

    // ===== 1. productName 回填 =====

    @Test
    @DisplayName("productName 回填：MallAssembler.toOrder 读回 productName/price 与原始一致")
    void productName_backfilledByAssembler() {
        MallOrder o = new MallOrder();
        o.setOrderId(ORDER);
        o.setMemberId(MEMBER);
        o.setStatus("3");

        MallOrderItem item = new MallOrderItem();
        item.setProductId(PRODUCT);
        item.setQuantity(2);
        item.setProductName("苹果手机");
        item.setPrice(new BigDecimal("5999.00"));

        TestEnv.Order readBack = assemble(o, Collections.singletonList(item));

        assertEquals(1, readBack.items.size(), "读回应包含 1 个订单项");
        assertEquals("苹果手机", readBack.items.get(0).productName,
                "读回的 productName 应与下单快照一致（当前未回填→红）");
        assertEquals("5999.00", readBack.items.get(0).price,
                "读回的 price 应与下单快照一致（当前未回填→红）");
    }

    // ===== 2. 退款窗口 =====

    @Test
    @DisplayName("退款窗口内：status=3 且 receive_time 在窗口内 → applyReturn 成功")
    void applyReturn_withinWindow() {
        TestEnv env = completedOrder(30); // 30 分钟前收货，窗口 1h 内
        MallAftersaleService svc = service(env);

        long id = svc.applyReturn(body(ORDER, "尺寸不合适", "RETURN_REFUND"), MEMBER);

        assertTrue(id > 0, "窗口内应成功创建售后单");
    }

    @Test
    @DisplayName("退款超窗：receive_time 超过窗口 → 拒绝（已超出售后申请时效）")
    void applyReturn_outOfWindow() {
        TestEnv env = completedOrder(180); // 3 小时前收货，超过 1h 窗口
        MallAftersaleService svc = service(env);

        MallException ex = assertThrows(MallException.class,
                () -> svc.applyReturn(body(ORDER, "不想要了", "RETURN_REFUND"), MEMBER),
                "超窗应被拒绝");
        assertTrue(ex.getMessage().contains("时效"), "错误文案应含时效提示");

        assertEquals(0, env.aftersales.size(), "超窗不应创建售后单");
    }

    @Test
    @DisplayName("窗口参数控制：配置改为 2 小时后，1.5 小时前收货仍在窗口内")
    void applyReturn_configControlsWindow() {
        TestEnv env = completedOrder(90); // 90 分钟前收货
        env.redisStrings.put(CONFIG_KEY, "2"); // 配置 2 小时
        MallAftersaleService svc = service(env);
        // 若实现从 env.redisStrings 读取配置，则 90min < 2h 应在窗口内；
        // 若实现忽略配置（默认 1h）会拒绝 → 红。
        // 也尝试把配置写到服务的注入字段（若实现新增了该字段）。
        injectConfigIntoService(svc, "2");

        long id = svc.applyReturn(body(ORDER, "改配置测试", "RETURN_REFUND"), MEMBER);

        assertTrue(id > 0, "配置 2h 时，90 分钟前收货应可申请（当前实现忽略配置/状态→红）");
    }

    private static void injectConfigIntoService(MallAftersaleService svc, String hours) {
        // 尽力把配置写入实现可能新增的字段；字段不存在则忽略，仅依赖 env.redisStrings。
        for (String candidate : new String[]{"configService", "sysConfigService", "configProvider", "windowHours", "afterSaleWindowHours"}) {
            Field f = findField(svc.getClass(), candidate);
            if (f == null) continue;
            try {
                f.setAccessible(true);
                Object cur = f.get(svc);
                if (cur instanceof java.util.Map) {
                    ((java.util.Map<String, Object>) cur).put(CONFIG_KEY, hours);
                } else if (cur instanceof java.util.function.Function) {
                    // 无法直接构造，跳过
                } else if (f.getType() == double.class || f.getType() == Double.class) {
                    f.set(svc, Double.valueOf(hours));
                } else if (f.getType() == String.class) {
                    f.set(svc, hours);
                }
            } catch (IllegalAccessException ignored) {
                // 忽略，交由断言判定
            }
        }
    }

    // ===== 3. 退款类型 =====

    @Test
    @DisplayName("仅退款 ONLY_REFUND：成功、订单保持 3、库存不回退")
    void applyReturn_onlyRefund() {
        TestEnv env = completedOrder(30);
        MallAftersaleService svc = service(env);

        long id = svc.applyReturn(body(ORDER, "仅退款原因", "ONLY_REFUND"), MEMBER);

        assertTrue(id > 0, "仅退款应成功创建售后单");
        assertEquals("3", env.orders.get(ORDER).status, "仅退款订单应保持 3（当前实现会置 4→红）");
        assertEquals(10, env.quantityOf(PRODUCT), "仅退款不应回退库存（当前实现不会回退，保持10）");
    }

    @Test
    @DisplayName("退货退款 RETURN_REFUND：成功、订单置 4、审核同意后回库并置 5")
    void applyReturn_returnRefundThenApprove() {
        TestEnv env = completedOrder(30);
        MallAftersaleService svc = service(env);

        long id = svc.applyReturn(body(ORDER, "退货退款原因", "RETURN_REFUND"), MEMBER);
        assertTrue(id > 0, "退货退款应成功创建售后单");
        assertEquals("4", env.orders.get(ORDER).status, "退货退款申请后订单应置 4");

        svc.audit(id, true);

        assertEquals("5", env.orders.get(ORDER).status, "审核同意后订单应置 5");
        assertEquals(13, env.quantityOf(PRODUCT), "审核同意后应回库：10+3=13");
        assertEquals(1, env.logCount("R"), "审核同意后应写一条回退流水");
    }

    // ===== 4. 重复申请 =====

    @Test
    @DisplayName("重复申请：同一订单已有售后单(status 0/1/2)时再次 applyReturn 被拒绝")
    void applyReturn_duplicateRejected() {
        for (String status : new String[]{"0", "1", "2"}) {
            TestEnv env = completedOrder(30);
            env.aftersale(AFTERSALE, ORDER, MEMBER, status, "已有售后");
            MallAftersaleService svc = service(env);

            MallException ex = assertThrows(MallException.class,
                    () -> svc.applyReturn(body(ORDER, "重复申请", "RETURN_REFUND"), MEMBER),
                    "已有售后单 status=" + status + " 时应拒绝重复申请");
            assertTrue(ex.getMessage().contains("重复"),
                    "错误文案应含“重复申请”（当前实现文案不符→红）");
        }
    }

    // ===== 5. 审核分支 =====

    @Test
    @DisplayName("审核-仅退款同意：refund_status=1、订单仍 3、不回库")
    void audit_onlyRefundApprove() {
        TestEnv env = completedOrder(30);
        env.aftersale(AFTERSALE, ORDER, MEMBER, "0", "仅退款");
        trySetField(env.aftersales.get(AFTERSALE), "type", "ONLY_REFUND");
        MallAftersaleService svc = service(env);

        svc.audit(AFTERSALE, true);

        assertEquals("1", env.aftersales.get(AFTERSALE).status, "售后单应置 1");
        assertEquals("1", String.valueOf(getField(env.aftersales.get(AFTERSALE), "refundStatus")),
                "仅退款同意后 refund_status 应为 1（当前无此字段→红）");
        assertEquals("3", env.orders.get(ORDER).status, "仅退款订单应保持 3");
        assertEquals(10, env.quantityOf(PRODUCT), "仅退款不回库");
    }

    @Test
    @DisplayName("审核-退货退款同意：refund_status=1、订单 5、回库")
    void audit_returnRefundApprove() {
        TestEnv env = completedOrder(30);
        env.aftersale(AFTERSALE, ORDER, MEMBER, "0", "退货退款");
        trySetField(env.aftersales.get(AFTERSALE), "type", "RETURN_REFUND");
        env.orders.get(ORDER).status = "4"; // 退货退款申请后为 4
        MallAftersaleService svc = service(env);

        svc.audit(AFTERSALE, true);

        assertEquals("1", env.aftersales.get(AFTERSALE).status, "售后单应置 1");
        assertEquals("1", String.valueOf(getField(env.aftersales.get(AFTERSALE), "refundStatus")),
                "退货退款同意后 refund_status 应为 1（当前无此字段→红）");
        assertEquals("5", env.orders.get(ORDER).status, "订单应置 5");
        assertEquals(13, env.quantityOf(PRODUCT), "应回库 10+3=13");
    }

    @Test
    @DisplayName("审核-仅退款拒绝：refund_status 保持 0、订单仍 3、可再次申请")
    void audit_onlyRefundRejectThenReapply() {
        TestEnv env = completedOrder(30);
        env.aftersale(AFTERSALE, ORDER, MEMBER, "0", "仅退款拒绝");
        trySetField(env.aftersales.get(AFTERSALE), "type", "ONLY_REFUND");
        MallAftersaleService svc = service(env);

        svc.audit(AFTERSALE, false);

        assertEquals("2", env.aftersales.get(AFTERSALE).status, "售后单应置 2");
        Object rs = getField(env.aftersales.get(AFTERSALE), "refundStatus");
        assertFalse("1".equals(String.valueOf(rs)), "拒绝后 refund_status 不应为 1");
        assertEquals("3", env.orders.get(ORDER).status, "仅退款拒绝后订单仍 3");

        // 仅退款拒绝后应可再次申请：当前实现会因 status!=2 拒绝（红）
        long newId = svc.applyReturn(body(ORDER, "再次申请", "ONLY_REFUND"), MEMBER);
        assertTrue(newId > 0, "仅退款拒绝后应允许再次申请（当前实现→红）");
    }

    @Test
    @DisplayName("审核-退货退款拒绝：订单回退 3、refund_status 保持 0、不回库")
    void audit_returnRefundReject() {
        TestEnv env = completedOrder(30);
        env.aftersale(AFTERSALE, ORDER, MEMBER, "0", "退货退款拒绝");
        trySetField(env.aftersales.get(AFTERSALE), "type", "RETURN_REFUND");
        env.orders.get(ORDER).status = "4";
        MallAftersaleService svc = service(env);

        svc.audit(AFTERSALE, false);

        assertEquals("2", env.aftersales.get(AFTERSALE).status, "售后单应置 2");
        Object rs = getField(env.aftersales.get(AFTERSALE), "refundStatus");
        assertFalse("1".equals(String.valueOf(rs)), "拒绝后 refund_status 不应为 1");
        assertEquals("3", env.orders.get(ORDER).status, "退货退款拒绝后订单应回退 3（当前实现不改→红）");
        assertEquals(10, env.quantityOf(PRODUCT), "拒绝后不应回库");
    }
}
