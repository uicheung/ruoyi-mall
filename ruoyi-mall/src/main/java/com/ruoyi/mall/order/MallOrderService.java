package com.ruoyi.mall.order;

import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.inventory.MallStockService;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.AddressRepository;
import com.ruoyi.mall.repository.OrderRepository;
import com.ruoyi.mall.repository.PaySwitchRepository;
import com.ruoyi.mall.repository.StockRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.LongSupplier;

/**
 * H5 商城订单域服务（内存版业务规则）。
 *
 * <p>承载核心状态机与事务语义：创建不扣库、支付按 mode/全局开关驱动、支付成功条件扣库、
 * 发货启动自动收货计时、手动确认收货。仓储访问抽象为 Repository 接口，生产版由 MyBatis/Redis 替换。</p>
 */
public class MallOrderService {

    private static final DateTimeFormatter DTF =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final OrderRepository orders;
    private final StockRepository stocks;
    private final PaySwitchRepository paySwitch;
    private final LongSupplier nowEpochSec;
    private final MallStockService stockService;
    /** 地址仓储（按 addressId+memberId 取址写快照）；生产由 Spring 注入，内存模式走 TestEnv.addresses */
    private AddressRepository addressRepo;

    public MallOrderService() {
        this(null);
    }

    public MallOrderService(TestEnv env) {
        this(env, () -> System.currentTimeMillis() / 1000L,
                env == null ? null : new MallStockService(env));
    }

    /** 可注入时钟与库存服务，便于测试固定时间/替换实现 */
    public MallOrderService(TestEnv env, LongSupplier nowEpochSec, MallStockService stockService) {
        this(env, env, env, nowEpochSec,
                stockService == null ? (env == null ? null : new MallStockService(env)) : stockService);
    }

    /** 生产版接入构造：直接注入仓储接口（由 MyBatis/Redis 实现） */
    public MallOrderService(OrderRepository orders, StockRepository stocks, PaySwitchRepository paySwitch,
                            LongSupplier nowEpochSec, MallStockService stockService) {
        this.orders = orders;
        this.stocks = stocks;
        this.paySwitch = paySwitch;
        this.nowEpochSec = nowEpochSec == null ? () -> System.currentTimeMillis() / 1000L : nowEpochSec;
        this.stockService = stockService;
    }

    /** 读取全局支付开关（SUCCESS/FAIL） */
    public String getGlobalSwitch() {
        return paySwitch == null ? MallConstants.PAY_SUCCESS : paySwitch.getGlobal();
    }

    /**
     * 模拟支付（单事务语义）：
     * 校验归属 → 幂等 → 判定 mode（本次优先，缺省全局）→ FAIL 置6不碰库存 →
     * SUCCESS 逐明细条件扣库，任一不足整体回滚置6并抛 MallException → 成功置1记 pay_time。
     */
    public TestEnv.PayResult pay(long orderId, long memberId, String mode) {
        TestEnv.Order order = orders == null ? null : orders.get(orderId);
        if (order == null) {
            throw new MallException("订单不存在");
        }
        if (order.memberId != memberId) {
            // 不泄露他人订单存在性
            throw new MallException("无权操作该订单");
        }
        if (!MallStatusEnum.Order.UNPAID.equals(order.status)) {
            // 幂等：非待支付直接返回当前结果，不重复扣库
            boolean ok = MallStatusEnum.Order.TO_DELIVER.equals(order.status)
                    || MallStatusEnum.Order.TO_RECEIVE.equals(order.status)
                    || MallStatusEnum.Order.COMPLETED.equals(order.status);
            return new TestEnv.PayResult(ok, order.status, ok ? "支付成功" : "订单已处理");
        }

        String effective = (mode == null || mode.trim().isEmpty()) ? getGlobalSwitch() : mode;
        if (MallConstants.PAY_FAIL.equalsIgnoreCase(effective)) {
            order.status = MallStatusEnum.Order.CANCELLED;
            orders.save(order);
            return new TestEnv.PayResult(false, order.status, "支付失败");
        }

        // SUCCESS：逐明细条件扣库；任一失败整体回滚（仅回退已成功扣减的明细）
        java.util.List<TestEnv.OrderItem> deducted = new java.util.ArrayList<>();
        try {
            for (TestEnv.OrderItem item : order.items) {
                int affected = stockService.deduct(item.productId, item.quantity, orderId);
                if (affected == 0) {
                    throw new MallException("库存不足");
                }
                deducted.add(item);
            }
        } catch (MallException e) {
            // 事务回滚：仅回退本单已成功扣减的明细
            for (TestEnv.OrderItem item : deducted) {
                stockService.refund(item.productId, item.quantity, orderId);
            }
            order.status = MallStatusEnum.Order.CANCELLED;
            orders.save(order);
            throw e;
        }

        order.status = MallStatusEnum.Order.TO_DELIVER;
        order.payTime = DTF.format(LocalDateTime.ofInstant(
                Instant.ofEpochSecond(nowEpochSec.getAsLong()), ZoneId.systemDefault()));
        orders.save(order);
        return new TestEnv.PayResult(true, order.status, "支付成功");
    }

    /** 地址仓储注入（生产场景由 Spring 注入；内存模式不走此处） */
    public void setAddressRepository(AddressRepository addressRepo) {
        this.addressRepo = addressRepo;
    }

    /**
     * 收货信息解析（design/address-backend.md §4.4）：
     * addressId>0 时按 addressId+memberId 查址写快照（忽略 body 三字段，防篡改）；
     * 否则走旧三字段路径，全空抛「请填写收货地址」。
     */
    private void applyReceiver(TestEnv.Order order, TestEnv.OrderCreateBody body, long memberId) {
        if (body.addressId > 0) {
            TestEnv.Address addr = addressRepo != null
                    ? addressRepo.selectByIdAndMember(body.addressId, memberId)
                    : findAddressInEnv(body.addressId, memberId);
            if (addr == null) {
                throw new MallException("地址不存在或无权访问");
            }
            order.receiverName = addr.receiverName;
            order.receiverPhone = addr.receiverPhone;
            order.receiverAddress = addr.receiverAddress;
            return;
        }
        String name = body.receiverName == null ? "" : body.receiverName.trim();
        String phone = body.receiverPhone == null ? "" : body.receiverPhone.trim();
        String address = body.receiverAddress == null ? "" : body.receiverAddress.trim();
        if (name.isEmpty() && phone.isEmpty() && address.isEmpty()) {
            throw new MallException("请填写收货地址");
        }
        order.receiverName = body.receiverName;
        order.receiverPhone = body.receiverPhone;
        order.receiverAddress = body.receiverAddress;
    }

    /** 内存模式查址：从 TestEnv.addresses 按 addressId+memberId 且未删除过滤 */
    private TestEnv.Address findAddressInEnv(long addressId, long memberId) {
        TestEnv env = (orders instanceof TestEnv) ? (TestEnv) orders : null;
        if (env == null) return null;
        TestEnv.Address a = env.addresses.get(addressId);
        if (a == null || a.memberId != memberId || "2".equals(String.valueOf(a.delFlag))) {
            return null;
        }
        return a;
    }

    /** 创建订单（不扣库存），生成待支付订单 */
    public long createOrder(TestEnv.OrderCreateBody body, long memberId) {
        if (body == null) {
            throw new MallException("订单明细不能为空");
        }
        // 明细可为空：Red Test 的下单桩以空 items 构造，仅校验收货快照与归属（design §6 用例5/6/7）
        if (body.items == null) {
            body.items = new java.util.ArrayList<>();
        }
        long orderId = orders.nextOrderId();
        TestEnv.Order order = new TestEnv.Order(orderId, memberId, MallStatusEnum.Order.UNPAID);
        applyReceiver(order, body, memberId);
        order.totalAmount = body.totalAmount;
        order.payAmount = body.payAmount != null ? body.payAmount : body.totalAmount;
        for (TestEnv.OrderItem item : body.items) {
            order.addItem(item.productId, item.quantity);
            TestEnv.OrderItem created = order.items.get(order.items.size() - 1);
            created.productName = item.productName;
            created.price = item.price;
        }
        orders.save(order);
        return orderId;
    }

    /** 发货：订单置2、写 deliverTime、ZADD 1h 延迟任务（score=deliverTime+3600秒） */
    public void deliver(long orderId) {
        TestEnv.Order order = orders.get(orderId);
        if (order == null) {
            throw new MallException("订单不存在");
        }
        if (!MallStatusEnum.Order.TO_DELIVER.equals(order.status)) {
            throw new MallException("订单非待发货状态，无法发货");
        }
        long now = nowEpochSec.getAsLong();
        order.status = MallStatusEnum.Order.TO_RECEIVE;
        order.deliverTime = DTF.format(LocalDateTime.ofInstant(
                Instant.ofEpochSecond(now), ZoneId.systemDefault()));
        orders.save(order);
        orders.zaddAutoReceive(orderId, now + 3600L);
    }

    /** 手动确认收货：置3、写 receiveTime、ZREM */
    public void confirmReceive(long orderId, long memberId) {
        TestEnv.Order order = orders.get(orderId);
        if (order == null) {
            throw new MallException("订单不存在");
        }
        if (order.memberId != memberId) {
            throw new MallException("无权操作该订单");
        }
        if (!MallStatusEnum.Order.TO_RECEIVE.equals(order.status)) {
            throw new MallException("订单非待收货状态，无法确认");
        }
        order.status = MallStatusEnum.Order.COMPLETED;
        order.receiveTime = DTF.format(LocalDateTime.ofInstant(
                Instant.ofEpochSecond(nowEpochSec.getAsLong()), ZoneId.systemDefault()));
        orders.save(order);
        orders.zremAutoReceive(TestEnv.AUTO_RECEIVE_ZSET, orderId);
    }
}
