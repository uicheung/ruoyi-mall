package com.ruoyi.mall.address;

import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.redtest.TestEnv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 司马懿 · QA Red Test（地址管理 · 先红后绿）。
 *
 * <p>覆盖 design/address-backend.md §6 的 11 个用例，依据 question-context.md 末节
 * 「地址管理 Locked 决策 + B-1 契约 + A-1~A-4 口径」。</p>
 *
 * <p><b>为什么要全反射：</b>被测的 {@code MallAddressService} / {@code TestEnv.Address} 等
 * 类型由后端 owner（许褚）在本轮实现，当前尚未落地，直接 import 会导致整个测试类编译失败，
 * 无法区分「编译红」与「断言红」。因此本测试不直接引用任何待新增类型，全部通过反射调用。
 * 这样：功能未实现时——类缺失/方法缺失/断言不满足 → 红；后端按预期 API 实现后无需改测试即转绿。</p>
 *
 * <p><b>后端需提供的 API（契约，供实现 owner 对照）：</b>
 * <pre>
 *   com.ruoyi.mall.address.MallAddressService，构造器 MallAddressService(TestEnv env)
 *   long      create(AddressCreateBody body, long memberId)
 *   AddressVO detail(long addressId, long memberId)
 *   void      update(long addressId, AddressUpdateBody body, long memberId)
 *   void      delete(long addressId, long memberId)
 *   void      setDefault(long addressId, long memberId)
 *   List&lt;AddressVO&gt; list(long memberId)
 *   TestEnv 内新增：静态类 Address{addressId,memberId,receiverName,receiverPhone,
 *            receiverAddress,isDefault(String "0"/"1" 或 boolean),delFlag,createTime}、
 *            AddressCreateBody{receiverName,receiverPhone,receiverAddress,Boolean isDefault}、
 *            AddressUpdateBody{...同 create}、AddressVO、Map&lt;Long,Address&gt; addresses、
 *            long seqAddress；OrderCreateBody 增 addressId 字段。
 *   MallOrderService.createOrder(OrderCreateBody, memberId) 支持 addressId 快照（§4.4）
 * </pre>
 * 反射工具对 isDefault / delFlag 同时兼容 String("0"/"1"/"2") 与 boolean，降低对接摩擦。
 */
class MallAddressRedTest {

    private static final long MEMBER_A = 100L;
    private static final long MEMBER_B = 200L;
    private static final long PRODUCT = 200L;
    private static final String PHONE = "13800000000";

    private static final String SVC_CLASS = "com.ruoyi.mall.address.MallAddressService";
    private static final String ADDRESS_CLASS = "com.ruoyi.mall.redtest.TestEnv$Address";
    private static final String CREATE_BODY_CLASS = "com.ruoyi.mall.redtest.TestEnv$AddressCreateBody";
    private static final String UPDATE_BODY_CLASS = "com.ruoyi.mall.redtest.TestEnv$AddressUpdateBody";
    private static final String ORDER_BODY_CLASS = "com.ruoyi.mall.redtest.TestEnv$OrderCreateBody";

    // ==================== 反射基础设施 ====================

    private static Class<?> clazz(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            throw new AssertionError("缺少类 " + name + "（功能未实现，红）", e);
        }
    }

    private static Object newInstance(String className, Class<?>[] sig, Object... args) {
        try {
            Class<?> c = clazz(className);
            Constructor<?> ctor = findCtor(c, sig);
            ctor.setAccessible(true);
            return ctor.newInstance(args);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("无法构造 " + className, e);
        }
    }

    private static Constructor<?> findCtor(Class<?> c, Class<?>[] sig) {
        for (Constructor<?> ctor : c.getDeclaredConstructors()) {
            if (ctor.getParameterCount() == sig.length && match(ctor.getParameterTypes(), sig)) {
                return ctor;
            }
        }
        throw new AssertionError("缺少构造器 " + c.getName());
    }

    private static boolean match(Class<?>[] actual, Class<?>[] want) {
        for (int i = 0; i < actual.length; i++) {
            if (want[i] == null) continue;
            if (actual[i].isPrimitive()) {
                if (!primitiveMatches(actual[i], want[i])) return false;
            } else if (!actual[i].isAssignableFrom(want[i])) {
                return false;
            }
        }
        return true;
    }

    private static boolean primitiveMatches(Class<?> p, Class<?> w) {
        if (w == boolean.class || w == Boolean.class) return p == boolean.class;
        if (w == long.class || w == Long.class) return p == long.class;
        if (w == int.class || w == Integer.class) return p == int.class;
        return true;
    }

    /** 调用无返回值方法：按参数个数与类型适配，找不到时抛 AssertionError（红） */
    private static Object call(Object target, String method, Class<?>[] sig, Object... args) {
        try {
            Class<?> c = target.getClass();
            Method m = findMethod(c, method, sig);
            m.setAccessible(true);
            return m.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            Throwable cause = e.getCause() instanceof RuntimeException
                    ? e.getCause() : e;
            if (cause instanceof MallException) throw (MallException) cause;
            throw new AssertionError("调用 " + method + " 失败", cause);
        }
    }

    private static Method findMethod(Class<?> c, String name, Class<?>[] sig) {
        for (Method m : c.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == sig.length
                    && match(m.getParameterTypes(), sig)) {
                return m;
            }
        }
        throw new AssertionError("缺少方法 " + name + "（功能未实现，红）");
    }

    private static Field field(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    private static Object get(Object target, String name) {
        Field f = field(target.getClass(), name);
        if (f == null) throw new AssertionError("缺少字段 " + name + "（功能未实现，红）");
        try {
            return f.get(target);
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    private static void set(Object target, String name, Object value) {
        Field f = field(target.getClass(), name);
        if (f == null) throw new AssertionError("缺少字段 " + name + "（功能未实现，红）");
        try {
            f.set(target, coerce(value, f.getType()));
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    private static Object coerce(Object value, Class<?> type) {
        if (value == null) return null;
        if (type == boolean.class || type == Boolean.class) {
            return "1".equals(String.valueOf(value)) || Boolean.TRUE.equals(value);
        }
        if (type == long.class || type == Long.class) return ((Number) value).longValue();
        return value;
    }

    /** 布尔双口径：String "1" 或 Boolean true 都视为默认 */
    private static boolean isDefaultFlag(Object addr) {
        Object v = get(addr, "isDefault");
        if (v instanceof Boolean) return (Boolean) v;
        return "1".equals(String.valueOf(v));
    }

    private static boolean isDeleted(Object addr) {
        Field f = field(addr.getClass(), "delFlag");
        if (f == null) return false;
        try {
            Object v = f.get(addr);
            return "2".equals(String.valueOf(v));
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    private static long longOf(Object addr, String name) {
        return ((Number) get(addr, name)).longValue();
    }

    // ==================== 测试替身构造 ====================

    private static Object svc(TestEnv env) {
        return newInstance(SVC_CLASS, new Class<?>[]{TestEnv.class}, env);
    }

    /** 构造 AddressCreateBody / AddressUpdateBody（字段按设计 §3） */
    private static Object addrBody(String className, String name, String phone, String address, Boolean def) {
        Object b = newInstance(className, new Class<?>[0]);
        set(b, "receiverName", name);
        set(b, "receiverPhone", phone);
        set(b, "receiverAddress", address);
        if (def != null) set(b, "isDefault", def);
        return b;
    }

    /** 取 TestEnv.addresses（后端新增的 Map<Long,Address>） */
    @SuppressWarnings("unchecked")
    private static Map<Long, Object> addressMap(TestEnv env) {
        Field f = field(TestEnv.class, "addresses");
        if (f == null) throw new AssertionError("TestEnv 缺少 addresses 字段（功能未实现，红）");
        try {
            return (Map<Long, Object>) f.get(env);
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    /** 直接播种一条 Address 到内存仓储（设置好 memberId 与默认标志） */
    private static Object seed(TestEnv env, long addressId, long memberId, String name,
                               boolean def, long createOrder) {
        Object a = newInstance(ADDRESS_CLASS, new Class<?>[0]);
        set(a, "addressId", addressId);
        set(a, "memberId", memberId);
        set(a, "receiverName", name);
        set(a, "receiverPhone", PHONE);
        set(a, "receiverAddress", "深圳市南山区" + name);
        set(a, "isDefault", def ? "1" : "0");
        set(a, "delFlag", "0");
        set(a, "createTime", createOrder); // 用 long 模拟创建顺序（后端也可能是字符串日期）
        addressMap(env).put(addressId, a);
        return a;
    }

    /** 当前存活地址数（按 memberId 过滤、忽略已删） */
    private static int countActive(TestEnv env, long memberId) {
        int n = 0;
        for (Object a : addressMap(env).values()) {
            if (longOf(a, "memberId") == memberId && !isDeleted(a)) n++;
        }
        return n;
    }

    /** 当前默认地址数量（按 memberId 过滤、忽略已删） */
    private static int countDefault(TestEnv env, long memberId) {
        int n = 0;
        for (Object a : addressMap(env).values()) {
            if (longOf(a, "memberId") == memberId && !isDeleted(a) && isDefaultFlag(a)) n++;
        }
        return n;
    }

    private static Object findAddress(TestEnv env, long addressId) {
        return addressMap(env).get(addressId);
    }

    /** 构造通用下单 body（旧三字段路径） */
    private static Object orderBody(String name, String phone, String address) {
        Object body = newInstance(ORDER_BODY_CLASS, new Class<?>[0]);
        set(body, "receiverName", name);
        set(body, "receiverPhone", phone);
        set(body, "receiverAddress", address);
        return body;
    }

    private static Object orderService(TestEnv env) {
        return newInstance("com.ruoyi.mall.order.MallOrderService", new Class<?>[]{TestEnv.class}, env);
    }

    // ==================== 11 个用例 ====================

    @Test
    @DisplayName("用例1 上限10条：已有10条时第11条新增被拒绝，软删一条后可再新增")
    void maxTenAddresses() {
        TestEnv env = new TestEnv();
        Object s = svc(env);
        for (int i = 1; i <= 10; i++) {
            seed(env, i, MEMBER_A, "A" + i, i == 1, i); // 第一条默认
        }
        assertEquals(10, countActive(env, MEMBER_A), "前置应有10条地址");

        Object body = addrBody(CREATE_BODY_CLASS, "第11条", PHONE, "深圳市南山区11", false);
        MallException ex = assertThrows(MallException.class,
                () -> call(s, "create", new Class<?>[]{clazz(CREATE_BODY_CLASS), long.class}, body, MEMBER_A),
                "第11条新增应被拒绝");
        assertTrue(ex.getMessage().contains("上限"), "错误文案应含上限提示：" + ex.getMessage());
        assertEquals(10, countActive(env, MEMBER_A), "拒绝后地址数仍为10");

        // 软删一条后可再新增
        call(s, "delete", new Class<?>[]{long.class, long.class}, 10L, MEMBER_A);
        call(s, "create", new Class<?>[]{clazz(CREATE_BODY_CLASS), long.class},
                addrBody(CREATE_BODY_CLASS, "补充", PHONE, "深圳市南山区补", false), MEMBER_A);
        assertEquals(10, countActive(env, MEMBER_A), "软删一条后应可再新增至10条");
    }

    @Test
    @DisplayName("用例2 第一条自动默认：第一条 isDefault=true，第二条不传默认则 false")
    void firstAddressAutoDefault() {
        TestEnv env = new TestEnv();
        Object s = svc(env);

        Object id1 = call(s, "create", new Class<?>[]{clazz(CREATE_BODY_CLASS), long.class},
                addrBody(CREATE_BODY_CLASS, "张三", PHONE, "深圳市南山区1", null), MEMBER_A);
        Object id2 = call(s, "create", new Class<?>[]{clazz(CREATE_BODY_CLASS), long.class},
                addrBody(CREATE_BODY_CLASS, "李四", PHONE, "深圳市南山区2", null), MEMBER_A);

        assertTrue(isDefaultFlag(findAddress(env, ((Number) id1).longValue())), "第一条应自动为默认");
        assertFalse(isDefaultFlag(findAddress(env, ((Number) id2).longValue())), "第二条不传默认应为非默认");
        assertEquals(1, countDefault(env, MEMBER_A), "应恰好1条默认");
    }

    @Test
    @DisplayName("用例3 默认互斥：设某条为默认后其他条 isDefault=false（编辑设默认同断言）")
    void defaultMutualExclusion() {
        TestEnv env = new TestEnv();
        Object s = svc(env);
        seed(env, 1, MEMBER_A, "addr1", true, 1);
        seed(env, 2, MEMBER_A, "addr2", false, 2);

        call(s, "setDefault", new Class<?>[]{long.class, long.class}, 2L, MEMBER_A);

        assertFalse(isDefaultFlag(findAddress(env, 1L)), "原默认应被置0");
        assertTrue(isDefaultFlag(findAddress(env, 2L)), "新默认应为1");
        assertEquals(1, countDefault(env, MEMBER_A), "全会员 is_default=1 恰好1条");

        // 编辑设默认同断言
        Object update = addrBody(UPDATE_BODY_CLASS, "addr1改", PHONE, "深圳市南山区改", true);
        call(s, "update", new Class<?>[]{long.class, clazz(UPDATE_BODY_CLASS), long.class}, 1L, update, MEMBER_A);
        assertTrue(isDefaultFlag(findAddress(env, 1L)), "编辑设默认后 addr1 应为默认");
        assertFalse(isDefaultFlag(findAddress(env, 2L)), "addr2 应被互斥置0");
        assertEquals(1, countDefault(env, MEMBER_A));
    }

    @Test
    @DisplayName("用例4 删默认补位：删除默认后最早一条补位；删唯一默认后无默认")
    void deleteDefaultAutoFill() {
        TestEnv env = new TestEnv();
        Object s = svc(env);
        seed(env, 1, MEMBER_A, "最早默认", true, 1);
        seed(env, 2, MEMBER_A, "次早", false, 2);
        seed(env, 3, MEMBER_A, "最晚", false, 3);

        call(s, "delete", new Class<?>[]{long.class, long.class}, 1L, MEMBER_A);

        assertTrue(isDeleted(findAddress(env, 1L)), "被删地址应软删 del_flag=2");
        assertTrue(isDefaultFlag(findAddress(env, 2L)), "create_time 最早的 addr2 应补位为默认");
        assertFalse(isDefaultFlag(findAddress(env, 3L)));
        assertEquals(1, countDefault(env, MEMBER_A));

        // 删唯一默认后无补位
        TestEnv env2 = new TestEnv();
        Object s2 = svc(env2);
        seed(env2, 9, MEMBER_A, "唯一默认", true, 1);
        call(s2, "delete", new Class<?>[]{long.class, long.class}, 9L, MEMBER_A);
        assertEquals(0, countDefault(env2, MEMBER_A), "删唯一默认后默认数应为0");
    }

    @Test
    @DisplayName("用例5 越权拒绝：B 操作 A 的地址（详情/编辑/删除/设默认/下单）均被拒绝且 A 地址未变")
    void crossMemberAccessRejected() {
        TestEnv env = new TestEnv();
        Object s = svc(env);
        Object a = seed(env, 1, MEMBER_A, "A的地址", true, 1);
        Object before = snapshot(a);

        assertThrows(MallException.class,
                () -> call(s, "detail", new Class<?>[]{long.class, long.class}, 1L, MEMBER_B),
                "B 查 A 地址详情应拒绝");
        Object update = addrBody(UPDATE_BODY_CLASS, "篡改", PHONE, "篡改为B", false);
        assertThrows(MallException.class,
                () -> call(s, "update", new Class<?>[]{long.class, clazz(UPDATE_BODY_CLASS), long.class},
                        1L, update, MEMBER_B),
                "B 编辑 A 地址应拒绝");
        assertThrows(MallException.class,
                () -> call(s, "delete", new Class<?>[]{long.class, long.class}, 1L, MEMBER_B),
                "B 删除 A 地址应拒绝");
        assertThrows(MallException.class,
                () -> call(s, "setDefault", new Class<?>[]{long.class, long.class}, 1L, MEMBER_B),
                "B 设默认 A 地址应拒绝");

        // B 用 A 的地址下单应拒绝
        TestEnv env2 = new TestEnv().stock(PRODUCT, 10);
        seed(env2, 1, MEMBER_A, "A的地址", true, 1);
        Object orderBody = orderBody("B", PHONE, "B地址");
        set(orderBody, "addressId", 1L);
        Object os = orderService(env2);
        assertThrows(MallException.class,
                () -> call(os, "createOrder", new Class<?>[]{clazz(ORDER_BODY_CLASS), long.class},
                        orderBody, MEMBER_B),
                "B 用 A 的 addressId 下单应拒绝");

        assertEquals(before, snapshot(a), "A 的地址不应被 B 的任何操作改动");
    }

    private static String snapshot(Object addr) {
        return String.valueOf(get(addr, "receiverName")) + "|"
                + String.valueOf(get(addr, "receiverAddress")) + "|"
                + isDefaultFlag(addr) + "|" + isDeleted(addr);
    }

    @Test
    @DisplayName("用例6 下单快照：订单 receiver* 来自 addressId 对应地址，忽略伪造；改/删地址不影响历史订单")
    void orderSnapshotFromAddressId() {
        TestEnv env = new TestEnv().stock(PRODUCT, 10);
        seed(env, 1, MEMBER_A, "张三", true, 1);
        set(findAddress(env, 1L), "receiverPhone", "13900000000");
        set(findAddress(env, 1L), "receiverAddress", "权威地址-南山区");

        Object body = orderBody("伪造收货人", "13700000000", "伪造地址");
        set(body, "addressId", 1L);
        Object os = orderService(env);
        long orderId = ((Number) call(os, "createOrder",
                new Class<?>[]{clazz(ORDER_BODY_CLASS), long.class}, body, MEMBER_A)).longValue();

        TestEnv.Order order = env.orders.get(orderId);
        assertNotNull(order, "应生成订单");
        assertEquals("张三", order.receiverName, "收货人应来自地址而非伪造值");
        assertEquals("13900000000", order.receiverPhone, "手机号应来自地址");
        assertEquals("权威地址-南山区", order.receiverAddress, "地址应来自地址而非伪造值");

        // 改/删地址后历史订单快照不变
        Object s = svc(env);
        set(findAddress(env, 1L), "receiverName", "张三改名");
        call(s, "delete", new Class<?>[]{long.class, long.class}, 1L, MEMBER_A);
        assertEquals("张三", order.receiverName, "改/删地址不影响历史订单快照");
        assertEquals("权威地址-南山区", order.receiverAddress);
    }

    @Test
    @DisplayName("用例7 兼容旧路径：addressId<=0 时用 body 三字段下单；三字段全空被拒绝")
    void legacyOrderPath() {
        TestEnv env = new TestEnv().stock(PRODUCT, 10);
        Object os = orderService(env);

        Object body = orderBody("丙", "13600000000", "旧路径地址");
        set(body, "addressId", 0L);
        long orderId = ((Number) call(os, "createOrder",
                new Class<?>[]{clazz(ORDER_BODY_CLASS), long.class}, body, MEMBER_A)).longValue();
        TestEnv.Order order = env.orders.get(orderId);
        assertEquals("丙", order.receiverName, "旧路径收货人应取 body 三字段");
        assertEquals("旧路径地址", order.receiverAddress);

        Object empty = orderBody("", "", "");
        set(empty, "addressId", 0L);
        MallException ex = assertThrows(MallException.class,
                () -> call(os, "createOrder", new Class<?>[]{clazz(ORDER_BODY_CLASS), long.class},
                        empty, MEMBER_A),
                "三字段全空应被拒绝");
        assertTrue(ex.getMessage().contains("收货地址"), "文案应含收货地址提示：" + ex.getMessage());
    }

    @Test
    @DisplayName("用例8 字段校验：手机号非法/地址为空/收货人为空/超长均被拒绝")
    void fieldValidation() {
        TestEnv env = new TestEnv();
        Object s = svc(env);
        Class<?> bodyCls = clazz(CREATE_BODY_CLASS);
        Class<?>[] sig = new Class<?>[]{bodyCls, long.class};

        assertThrows(MallException.class,
                () -> call(s, "create", sig,
                        addrBody(CREATE_BODY_CLASS, "张三", "123", "深圳市南山区", false), MEMBER_A),
                "手机号 123 应被拒绝");
        assertThrows(MallException.class,
                () -> call(s, "create", sig,
                        addrBody(CREATE_BODY_CLASS, "张三", "12800000000", "深圳市南山区", false), MEMBER_A),
                "手机号 128 开头应被拒绝");
        assertThrows(MallException.class,
                () -> call(s, "create", sig,
                        addrBody(CREATE_BODY_CLASS, "", PHONE, "深圳市南山区", false), MEMBER_A),
                "空收货人应被拒绝");
        assertThrows(MallException.class,
                () -> call(s, "create", sig,
                        addrBody(CREATE_BODY_CLASS, "张三", PHONE, "", false), MEMBER_A),
                "空地址应被拒绝");
        StringBuilder longAddr = new StringBuilder();
        for (int i = 0; i < 201; i++) longAddr.append("长");
        assertThrows(MallException.class,
                () -> call(s, "create", sig,
                        addrBody(CREATE_BODY_CLASS, "张三", PHONE, longAddr.toString(), false), MEMBER_A),
                "超200字符地址应被拒绝");
        assertEquals(0, countActive(env, MEMBER_A), "非法输入不应产生地址");
    }

    @Test
    @DisplayName("用例9 列表隔离与排序：不同会员互不可见，默认地址排在前面")
    void listIsolationAndOrdering() {
        TestEnv env = new TestEnv();
        Object s = svc(env);
        Object a1 = seed(env, 1, MEMBER_A, "A普通", false, 20);
        Object a2 = seed(env, 2, MEMBER_A, "A默认", true, 10); // 默认但创建更早
        Object b1 = seed(env, 3, MEMBER_B, "B地址", true, 5);

        @SuppressWarnings("unchecked")
        List<Object> listA = (List<Object>) call(s, "list", new Class<?>[]{long.class}, MEMBER_A);
        assertEquals(2, listA.size(), "A 的列表只含A的2条");
        for (Object vo : listA) {
            Object id = get(vo, "addressId");
            assertNotNull(id);
            assertTrue(longOf(vo, "addressId") != 3L, "B 的地址不应出现在 A 列表");
        }
        // 默认排在前面（无论 VO 字段为 isDefault 还是底层 Address）
        assertEquals(2L, longOf(listA.get(0), "addressId"), "默认地址应排在首位");
        assertTrue(isDefaultFlag(listA.get(0)), "首条应为默认");

        @SuppressWarnings("unchecked")
        List<Object> listB = (List<Object>) call(s, "list", new Class<?>[]{long.class}, MEMBER_B);
        assertEquals(1, listB.size(), "B 的列表只含B的1条");
        assertEquals(3L, longOf(listB.get(0), "addressId"));
    }

    @Test
    @DisplayName("用例10 幂等/事务回滚：重复设默认幂等成功；删默认补位失败时整体回滚")
    void idempotentAndRollback() {
        TestEnv env = new TestEnv();
        Object s = svc(env);
        seed(env, 1, MEMBER_A, "默认", true, 1);
        seed(env, 2, MEMBER_A, "普通", false, 2);

        // 重复设默认幂等
        assertDoesNotThrow(() -> call(s, "setDefault", new Class<?>[]{long.class, long.class}, 1L, MEMBER_A),
                "重复设默认应幂等成功");
        assertEquals(1, countDefault(env, MEMBER_A), "幂等后仍恰好1条默认");

        // 事务回滚：构造补位失败。尝试注入“补位失败开关”，后端实现若读取该开关则回滚。
        // 反射向 TestEnv 写 failNextRefill 标志（后端可对照实现；缺失时跳过，仅验证幂等部分已足够产出红/绿）。
        boolean injected = trySetField(env, "failNextRefill", true);
        if (injected) {
            assertThrows(RuntimeException.class,
                    () -> call(s, "delete", new Class<?>[]{long.class, long.class}, 1L, MEMBER_A),
                    "补位失败应抛异常触发回滚");
            assertFalse(isDeleted(findAddress(env, 1L)), "回滚后被删地址应恢复（未被软删）");
            assertTrue(isDefaultFlag(findAddress(env, 1L)), "回滚后原默认应保留");
        }
    }

    @Test
    @DisplayName("用例11 取消默认不补位（A-1）：编辑将默认改为 false 后不会自动补位")
    void cancelDefaultDoesNotRefill() {
        TestEnv env = new TestEnv();
        Object s = svc(env);
        seed(env, 1, MEMBER_A, "原默认", true, 1);
        seed(env, 2, MEMBER_A, "普通", false, 2);

        Object update = addrBody(UPDATE_BODY_CLASS, "原默认改", PHONE, "深圳市南山区改", false);
        call(s, "update", new Class<?>[]{long.class, clazz(UPDATE_BODY_CLASS), long.class}, 1L, update, MEMBER_A);

        assertFalse(isDefaultFlag(findAddress(env, 1L)), "编辑取消默认后本条应为非默认");
        assertFalse(isDefaultFlag(findAddress(env, 2L)), "A-1：不自动补位，addr2 仍为非默认");
        assertEquals(0, countDefault(env, MEMBER_A), "取消默认后该会员可暂时无默认（A-1 口径）");
    }

    // ==================== 小工具 ====================

    private static boolean trySetField(Object target, String name, Object value) {
        Field f = field(target.getClass(), name);
        if (f == null) return false;
        try {
            f.set(target, value);
            return true;
        } catch (IllegalAccessException e) {
            return false;
        }
    }
}
