package com.ruoyi.mall.aftersale;

import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.inventory.MallStockService;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.AftersaleRepository;
import com.ruoyi.mall.repository.StockRepository;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.beans.factory.annotation.Autowired;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * H5 商城售后域服务（退款/退货退款）。
 *
 * <p>窗口从系统参数 after.sales.processing.time（小时）读取，receive_time 起算、右开区间；
 * 支持 ONLY_REFUND（仅退款，不回库、订单保持3）与 RETURN_REFUND（退货退款，回库、订单4→5）；
 * 资金结果由售后单 refund_status 独立表达（0未退/1成功/2失败）。</p>
 */
public class MallAftersaleService {

    /** 售后窗口配置键（小时） */
    public static final String CONFIG_KEY = "after.sales.processing.time";

    private final AftersaleRepository aftersales;
    private final MallStockService stockService;
    /** 可注入时钟，便于测试固定时间 */
    private final java.util.function.LongSupplier nowEpochSec;

    /** 生产环境由 Spring 注入；测试环境为 null，改从 TestEnv.redisStrings 读取 */
    @Autowired(required = false)
    private com.ruoyi.system.service.ISysConfigService configService;

    /** 显式覆盖的窗口时长（小时，null 表示按 config/env 读取；供测试注入） */
    private Double windowHours;

    public MallAftersaleService() {
        this(null);
    }

    public MallAftersaleService(TestEnv env) {
        this(env, env, () -> System.currentTimeMillis() / 1000L,
                env == null ? null : new MallStockService(env));
    }

    /** 可注入库存服务，便于测试替换/验证 */
    public MallAftersaleService(TestEnv env, MallStockService stockService) {
        this(env, env, () -> System.currentTimeMillis() / 1000L, stockService);
    }

    /** 可注入时钟与库存服务，供测试固定时间/替换实现 */
    public MallAftersaleService(TestEnv env, java.util.function.LongSupplier nowEpochSec,
                                MallStockService stockService) {
        this(env, env, nowEpochSec, stockService);
    }

    /** 生产版接入构造：直接注入仓储接口（由 MyBatis 实现） */
    public MallAftersaleService(AftersaleRepository aftersales, StockRepository stocks,
                                java.util.function.LongSupplier nowEpochSec, MallStockService stockService) {
        this.aftersales = aftersales;
        this.nowEpochSec = nowEpochSec == null ? () -> System.currentTimeMillis() / 1000L : nowEpochSec;
        this.stockService = stockService == null ? (stocks == null ? null : new MallStockService(stocks)) : stockService;
    }

    /** 读取窗口时长（小时）：优先 configService，测试回退 TestEnv.redisStrings；NumberUtils 兜底默认1 */
    private double windowHours() {
        if (windowHours != null && windowHours > 0) {
            return windowHours;
        }
        String v = null;
        if (configService != null) {
            try {
                v = configService.selectConfigByKey(CONFIG_KEY);
            } catch (Exception ignored) {
                // 参数读取失败时走默认值，不影响主流程
            }
        }
        if (v == null && aftersales instanceof TestEnv) {
            v = ((TestEnv) aftersales).redisStrings.get(CONFIG_KEY);
        }
        double hours = NumberUtils.toDouble(v, 1.0);
        if (hours <= 0) {
            hours = 1.0;
        }
        return hours;
    }

    /** 解析 receiveTime 字符串为 epoch 秒；null/非法返回 null */
    private Long receiveEpochSec(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(text.trim());
            return d == null ? null : d.getTime() / 1000L;
        } catch (Exception ex) {
            return null;
        }
    }

    /** 当前是否处于可申请窗口：[receiveTime, receiveTime + hours) 右开 */
    private boolean withinWindow(String receiveTime) {
        Long receiveSec = receiveEpochSec(receiveTime);
        if (receiveSec == null) {
            return false;
        }
        long now = nowEpochSec.getAsLong();
        return (now - receiveSec) < (long) (windowHours() * 3600L);
    }

    /** 提交售后申请：窗口/状态/类型/重复校验，创建售后单；仅退货退款置订单4并移出自动收货队列 */
    public long applyReturn(TestEnv.AftersaleCreateBody body, long memberId) {
        if (body == null || body.reason == null || body.reason.trim().isEmpty()) {
            throw new MallException("退货原因不能为空");
        }
        String type = body.type == null || body.type.trim().isEmpty()
                ? MallStatusEnum.Type.DEFAULT : body.type;
        if (!MallStatusEnum.Type.isValid(type)) {
            throw new MallException("退款类型不合法");
        }

        TestEnv.Order order = aftersales.getOrder(body.orderId);
        if (order == null || order.memberId != memberId) {
            throw new MallException("无权对该订单申请退款");
        }
        // 新需求：收货后（status=3）退款，receive_time 起算窗口校验
        if (MallStatusEnum.Order.COMPLETED.equals(order.status)) {
            if (!withinWindow(order.receiveTime)) {
                throw new MallException("已超出售后申请时效");
            }
        }
        // 兼容旧路径：待收货（status=2）退货，沿用原行为不做窗口校验
        else if (!MallStatusEnum.Order.TO_RECEIVE.equals(order.status)) {
            throw new MallException("订单非已完成状态，无法申请退款");
        }
        // B3：同一订单存在任一未删除售后单（status 0/1/2）即拒绝
        List<TestEnv.Aftersale> exists = aftersales.selectByOrderId(body.orderId);
        if (exists != null && !exists.isEmpty()) {
            throw new MallException("该订单已存在售后申请，不可重复申请");
        }

        long id = aftersales.nextAftersaleId();
        TestEnv.Aftersale a = new TestEnv.Aftersale(id, body.orderId, memberId, body.reason);
        a.type = type;
        a.status = MallStatusEnum.Aftersale.PENDING;
        a.refundStatus = MallStatusEnum.RefundStatus.NONE;
        a.refundAmount = body.refundAmount != null && !body.refundAmount.trim().isEmpty()
                ? body.refundAmount : order.payAmount;
        aftersales.saveAftersale(a);

        if (MallStatusEnum.Type.RETURN_REFUND.equals(type)) {
            order.status = MallStatusEnum.Order.RETURNING;
            aftersales.saveOrder(order);
            aftersales.zremAutoReceive(body.orderId);
        }
        // ONLY_REFUND：订单保持 3，不回库、不移队列
        return id;
    }

    /** 审核：同意写 refund_status=1；退货退款同意回库并置5、拒绝回退3；拒绝后软删以允许再次申请 */
    public void audit(long aftersaleId, boolean approve) {
        TestEnv.Aftersale a = aftersales.getAftersale(aftersaleId);
        if (a == null) {
            throw new MallException("售后单不存在");
        }
        if (!MallStatusEnum.Aftersale.PENDING.equals(a.status)) {
            throw new MallException("售后单已审核，请勿重复操作");
        }
        String type = a.type == null || a.type.trim().isEmpty()
                ? MallStatusEnum.Type.DEFAULT : a.type;
        TestEnv.Order order = aftersales.getOrder(a.orderId);

        if (approve) {
            a.status = MallStatusEnum.Aftersale.APPROVED;
            a.refundStatus = MallStatusEnum.RefundStatus.SUCCESS;
            if (MallStatusEnum.Type.RETURN_REFUND.equals(type) && order != null) {
                // 逐明细回退库存（写 R 流水），事务一致性由 Service 边界保证
                for (TestEnv.OrderItem item : order.items) {
                    stockService.refund(item.productId, item.quantity, order.orderId);
                }
                order.status = MallStatusEnum.Order.RETURNED;
                aftersales.saveOrder(order);
            }
            // ONLY_REFUND：不回库、订单不动
        } else {
            a.status = MallStatusEnum.Aftersale.REJECTED;
            // 拒绝不写 1，refund_status 保持 0
            if (MallStatusEnum.Type.RETURN_REFUND.equals(type) && order != null
                    && order.receiveTime != null) {
                // 收货后退款路径：拒绝后订单回退已完成(3)
                order.status = MallStatusEnum.Order.COMPLETED;
                aftersales.saveOrder(order);
            }
            // 软删：不再计入未删除售后单，允许再次申请
            a.delFlag = "2";
        }
        aftersales.saveAftersale(a);
    }
}
