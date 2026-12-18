package com.ruoyi.mall.redtest;

import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.repository.AftersaleRepository;
import com.ruoyi.mall.repository.MemberRepository;
import com.ruoyi.mall.repository.OrderRepository;
import com.ruoyi.mall.repository.PaySwitchRepository;
import com.ruoyi.mall.repository.StockRepository;

import java.util.*;

/**
 * H5 商城「领域模型 + 内存仓储」实现。
 *
 * <p>本类以与 QA Red Test 相同的 FQN（com.ruoyi.mall.redtest.TestEnv）落在 src/main，
 * 既作为单测的内存存储后端，又是仓储接口（StockRepository/OrderRepository/...）的内存实现。
 * 生产版由第二波各域 agent 用 MyBatis/Redis 实现同名仓储接口替换，Service 业务规则无需改动。</p>
 *
 * <p>注意：本类刻意保留与 QA 测试桩完全一致的公共字段与方法，确保测试删桩后零修改即可编译通过。</p>
 */
public final class TestEnv implements StockRepository, OrderRepository, AftersaleRepository,
        MemberRepository, PaySwitchRepository {

    // ===== 领域模型（与 design/backend.md §3 字段对齐的精简版） =====

    public static class OrderItem {
        public long productId;
        public int quantity;
        /** 下单时商品名/单价快照（生产版由 Controller 解析商品后填充） */
        public String productName;
        public String price;
        public OrderItem(long productId, int quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }
    }

    /** 订单状态：0待支付 1待发货 2待收货 3已完成 4售后退货中 5已退货 6支付失败/取消 */
    public static class Order {
        public long orderId;
        public long memberId;
        public String status = "0";
        public String payTime;
        public String deliverTime;
        public String receiveTime;
        public String orderNo;
        public String totalAmount;
        public String payAmount;
        public String receiverName;
        public String receiverPhone;
        public String receiverAddress;
        public List<OrderItem> items = new ArrayList<>();
        public Order() {}
        public Order(long orderId, long memberId, String status) {
            this.orderId = orderId;
            this.memberId = memberId;
            this.status = status;
        }
        public Order addItem(long productId, int qty) {
            items.add(new OrderItem(productId, qty));
            return this;
        }
    }

    /** 库存：productId 1:1，quantity 可用数量 */
    public static class Stock {
        public long productId;
        public int quantity;
        public Stock(long productId, int quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }
    }

    /** 库存流水：changeType D=扣减 R=回退 M=手工调整 */
    public static class StockLog {
        public long productId;
        public Long orderId;
        public String changeType;
        public int changeQuantity;
        public int beforeQuantity;
        public int afterQuantity;
        public StockLog() {}
        public StockLog(long productId, Long orderId, String changeType, int changeQuantity,
                        int beforeQuantity, int afterQuantity) {
            this.productId = productId;
            this.orderId = orderId;
            this.changeType = changeType;
            this.changeQuantity = changeQuantity;
            this.beforeQuantity = beforeQuantity;
            this.afterQuantity = afterQuantity;
        }
    }

    /** 售后：status 0待审核 1同意 2不同意；refundStatus 0未退 1成功 2失败 */
    public static class Aftersale {
        public long aftersaleId;
        public long orderId;
        public long memberId;
        public String reason;
        /** 退款类型 ONLY_REFUND仅退款 RETURN_REFUND退货退款 */
        public String type = "RETURN_REFUND";
        /** 退款金额（null 表示按订单实付全额） */
        public String refundAmount;
        /** 资金状态：0未退 1退款成功 2退款失败 */
        public String refundStatus = "0";
        public String status = "0";
        /** 删除标志：0存在 2删除（拒绝后软删，允许再次申请） */
        public String delFlag = "0";
        public Aftersale() {}
        public Aftersale(long aftersaleId, long orderId, long memberId, String reason) {
            this.aftersaleId = aftersaleId;
            this.orderId = orderId;
            this.memberId = memberId;
            this.reason = reason;
        }
    }

    public static class Member {
        public long memberId;
        public String phone;
        public String nickName;
        /** BCrypt/模拟密码哈希，与 mall_member.password 对齐 */
        public String password;
        public Member(long memberId, String phone) {
            this.memberId = memberId;
            this.phone = phone;
        }
    }

    /** 支付结果：success / status / msg（对应 api.md §3 支付响应 data） */
    public static class PayResult {
        public boolean success;
        public String status;
        public String msg;
        public PayResult() {}
        public PayResult(boolean success, String status, String msg) {
            this.success = success;
            this.status = status;
            this.msg = msg;
        }
    }

    public static class OrderCreateBody {
        public List<OrderItem> items = new ArrayList<>();
        public String receiverName = "张三";
        public String receiverPhone = "13800000000";
        public String receiverAddress = "深圳市南山区";
        /** 结算页选地址：>0 时按 addressId+memberId 查址写快照（addressId 优先，忽略上方三字段） */
        public long addressId;
        /** 生产版由 Controller 解析商品后回填的快照与金额 */
        public String totalAmount;
        public String payAmount;
        public OrderCreateBody addItem(long productId, int qty) {
            items.add(new OrderItem(productId, qty));
            return this;
        }
    }

    // ===== 收货地址模型与入参（design/address-backend.md §2 / red-test-report §4） =====

    /** 收货地址：字段对应 mall_address 全列；isDefault/delFlag 用 String("0"/"1"/"2") 表达，与订单/售后域口径一致 */
    public static class Address {
        public long addressId;
        public long memberId;
        public String receiverName;
        public String receiverPhone;
        public String receiverAddress;
        /** 是否默认："0"否 "1"是（测试反射兼容 boolean） */
        public String isDefault = "0";
        /** 删除标志："0"存在 "2"删除 */
        public String delFlag = "0";
        /** 创建时间：生产版为 Date，内存桩用 long 模拟创建顺序 */
        public Object createTime;
        public String updateTime;
        public String remark;
        public Address() {}
    }

    /** 新增地址入参（UI 契约：三字段 + 可选 isDefault） */
    public static class AddressCreateBody {
        public String receiverName;
        public String receiverPhone;
        public String receiverAddress;
        public Boolean isDefault;
        public AddressCreateBody() {}
    }

    /** 编辑地址入参（同新增） */
    public static class AddressUpdateBody {
        public String receiverName;
        public String receiverPhone;
        public String receiverAddress;
        public Boolean isDefault;
        public AddressUpdateBody() {}
    }

    /** 地址出参 VO（字段名与 UI 契约一致） */
    public static class AddressVO {
        public long addressId;
        public String receiverName;
        public String receiverPhone;
        public String receiverAddress;
        public Boolean isDefault;
        public Object createTime;
        public AddressVO() {}
    }

    public static class AftersaleCreateBody {
        public long orderId;
        public String reason;
        /** 退款类型 ONLY_REFUND / RETURN_REFUND，缺省 RETURN_REFUND（向后兼容） */
        public String type;
        /** 退款金额（null 表示按订单实付全额） */
        public String refundAmount;
        public AftersaleCreateBody(long orderId, String reason) {
            this.orderId = orderId;
            this.reason = reason;
        }
    }

    // ===== 内存状态 =====
    public final Map<Long, Order> orders = new LinkedHashMap<>();
    public final Map<Long, Stock> stocks = new LinkedHashMap<>();
    public final List<StockLog> stockLogs = new ArrayList<>();
    public final Map<Long, Aftersale> aftersales = new LinkedHashMap<>();
    public final Map<String, Member> membersByPhone = new LinkedHashMap<>();
    public final List<Member> memberList = new ArrayList<>();
    /** 地址内存仓储（key=addressId），由 MallAddressService 内存模式读写 */
    public final Map<Long, Address> addresses = new LinkedHashMap<>();
    public String globalSwitch = "SUCCESS";
    /** 事务回滚测试开关：删除默认地址补位失败时置 true，Service 检测到即抛异常触发回滚 */
    public boolean failNextRefill = false;

    // Redis 假实现：String + ZSet
    public final Map<String, String> redisStrings = new LinkedHashMap<>();
    public final Map<String, NavigableMap<Double, Set<String>>> redisZSets = new LinkedHashMap<>();

    // 记录 ZADD/ZREM 调用，便于断言
    public final List<String> zaddCalls = new ArrayList<>();
    public final List<String> zremCalls = new ArrayList<>();

    public static final String PAY_SWITCH_KEY = "mall:pay:mock:switch";
    public static final String AUTO_RECEIVE_ZSET = "mall:order:auto-receive";

    private long seqOrder = 1000L;
    private long seqAftersale = 3000L;
    private long seqMember = 1L;
    private long seqAddress = 1L;

    /** 取下一个地址ID（Service 内存模式调用）：跳过已被 seed 占用的 id */
    public long nextAddressId() {
        long candidate = ++seqAddress;
        while (addresses.containsKey(candidate)) {
            candidate = ++seqAddress;
        }
        return candidate;
    }

    // ===== 播种与查询辅助 =====
    public TestEnv stock(long productId, int qty) {
        stocks.put(productId, new Stock(productId, qty));
        return this;
    }

    public TestEnv order(long orderId, long memberId, String status, long productId, int qty) {
        orders.put(orderId, new Order(orderId, memberId, status).addItem(productId, qty));
        return this;
    }

    public TestEnv aftersale(long id, long orderId, long memberId, String status, String reason) {
        Aftersale a = new Aftersale(id, orderId, memberId, reason);
        a.status = status;
        aftersales.put(id, a);
        return this;
    }

    public TestEnv member(long memberId, String phone) {
        Member m = new Member(memberId, phone);
        membersByPhone.put(phone, m);
        memberList.add(m);
        return this;
    }

    public int quantityOf(long productId) {
        Stock s = stocks.get(productId);
        return s == null ? 0 : s.quantity;
    }

    public int logCount(String changeType) {
        int n = 0;
        for (StockLog l : stockLogs) {
            if (Objects.equals(l.changeType, changeType)) n++;
        }
        return n;
    }

    public double scoreOf(String zset, String member) {
        NavigableMap<Double, Set<String>> zm = redisZSets.get(zset);
        if (zm == null) return Double.NaN;
        for (Map.Entry<Double, Set<String>> e : zm.entrySet()) {
            if (e.getValue().contains(member)) return e.getKey();
        }
        return Double.NaN;
    }

    public void zadd(String zset, double score, String member) {
        redisZSets.computeIfAbsent(zset, k -> new TreeMap<>())
                  .computeIfAbsent(score, k -> new HashSet<>()).add(member);
        zaddCalls.add(zset + "|" + score + "|" + member);
    }

    public void zrem(String zset, String member) {
        NavigableMap<Double, Set<String>> zm = redisZSets.get(zset);
        if (zm != null) {
            for (Set<String> members : zm.values()) members.remove(member);
        }
        zremCalls.add(zset + "|" + member);
    }

    public boolean zsetContains(String zset, String member) {
        return !Double.isNaN(scoreOf(zset, member));
    }

    // ===== StockRepository 实现（条件扣减防超卖） =====
    @Override
    public int deduct(long productId, int qty, long orderId) {
        Stock s = stocks.get(productId);
        if (s == null || s.quantity < qty) {
            return 0; // 影响行数=0 表示库存不足
        }
        int before = s.quantity;
        s.quantity = before - qty; // 原子 UPDATE ... SET quantity=quantity-qty WHERE quantity>=qty
        stockLogs.add(new StockLog(productId, orderId, MallConstants.STOCK_CHANGE_DEDUCT,
                -qty, before, s.quantity));
        return 1;
    }

    @Override
    public void refund(long productId, int qty, long orderId) {
        Stock s = stocks.computeIfAbsent(productId, id -> new Stock(id, 0));
        int before = s.quantity;
        s.quantity = before + qty;
        stockLogs.add(new StockLog(productId, orderId, MallConstants.STOCK_CHANGE_REFUND,
                qty, before, s.quantity));
    }

    @Override
    public void adjust(long productId, int target, String remark) {
        Stock s = stocks.computeIfAbsent(productId, id -> new Stock(id, 0));
        int before = s.quantity;
        s.quantity = target;
        stockLogs.add(new StockLog(productId, null, MallConstants.STOCK_CHANGE_ADJUST,
                target - before, before, s.quantity));
    }

    // ===== OrderRepository 实现 =====
    @Override
    public Order get(long orderId) {
        return orders.get(orderId);
    }

    @Override
    public void save(Order order) {
        orders.put(order.orderId, order);
    }

    @Override
    public long nextOrderId() {
        return ++seqOrder;
    }

    @Override
    public Set<String> findDueOrderIds(String zset, long now) {
        Set<String> result = new LinkedHashSet<>();
        NavigableMap<Double, Set<String>> zm = redisZSets.get(zset);
        if (zm == null) return result;
        for (Map.Entry<Double, Set<String>> e : zm.entrySet()) {
            if (e.getKey() <= (double) now) result.addAll(e.getValue());
        }
        return result;
    }

    @Override
    public int completeIfToReceive(long orderId, String receiveTime, String zset) {
        Order order = orders.get(orderId);
        if (order == null || !com.ruoyi.mall.common.MallStatusEnum.Order.TO_RECEIVE.equals(order.status)) {
            return 0; // 条件更新影响行数=0
        }
        order.status = com.ruoyi.mall.common.MallStatusEnum.Order.COMPLETED;
        order.receiveTime = receiveTime;
        return 1;
    }

    @Override
    public void zremAutoReceive(String zset, long orderId) {
        zrem(zset, String.valueOf(orderId));
    }

    @Override
    public void zaddAutoReceive(long orderId, long expireEpochSec) {
        zadd(AUTO_RECEIVE_ZSET, (double) expireEpochSec, String.valueOf(orderId));
    }

    // ===== AftersaleRepository 实现 =====
    @Override
    public Aftersale getAftersale(long aftersaleId) {
        return aftersales.get(aftersaleId);
    }

    @Override
    public List<Aftersale> selectByOrderId(long orderId) {
        List<Aftersale> result = new ArrayList<>();
        for (Aftersale a : aftersales.values()) {
            if (a.orderId == orderId && "0".equals(String.valueOf(a.delFlag))) {
                result.add(a);
            }
        }
        return result;
    }

    @Override
    public void saveAftersale(Aftersale aftersale) {
        aftersales.put(aftersale.aftersaleId, aftersale);
    }

    @Override
    public long nextAftersaleId() {
        return ++seqAftersale;
    }

    @Override
    public Order getOrder(long orderId) {
        return orders.get(orderId);
    }

    @Override
    public void saveOrder(Order order) {
        if (order != null) orders.put(order.orderId, order);
    }

    @Override
    public void zremAutoReceive(long orderId) {
        zrem(AUTO_RECEIVE_ZSET, String.valueOf(orderId));
    }

    // ===== MemberRepository 实现 =====
    @Override
    public Member findByPhone(String phone) {
        return membersByPhone.get(phone);
    }

    @Override
    public Member getMember(long memberId) {
        for (Member m : memberList) {
            if (m.memberId == memberId) return m;
        }
        return null;
    }

    @Override
    public void saveMember(Member member) {
        membersByPhone.put(member.phone, member);
        if (!memberList.contains(member)) memberList.add(member);
    }

    @Override
    public long nextMemberId() {
        return ++seqMember;
    }

    @Override
    public List<Member> listAll() {
        return memberList;
    }

    // ===== PaySwitchRepository 实现 =====
    @Override
    public String getGlobal() {
        return globalSwitch;
    }

    @Override
    public void setGlobal(String mode) {
        this.globalSwitch = mode;
    }
}
