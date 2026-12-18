package com.ruoyi.mall.aftersale;

import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.inventory.MallStockService;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.AftersaleRepository;
import com.ruoyi.mall.repository.StockRepository;

/**
 * H5 商城售后域服务（内存版业务规则）。
 *
 * <p>提交退货：校验归属/状态、创建待审核售后单、订单置4、主动 ZREM 移出自动收货队列。
 * 审核：同意在同一事务内回退库存并写 R 流水、订单置5、售后置1；不同意仅售后置2，库存/订单不变。</p>
 */
public class MallAftersaleService {

    private final AftersaleRepository aftersales;
    private final MallStockService stockService;
    /** 可注入时钟，便于测试固定时间（与 MallOrderService 同款） */
    private final java.util.function.LongSupplier nowEpochSec;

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

    /** 提交退货申请：创建售后单0、订单置4、ZREM 移出自动收货队列 */
    public long applyReturn(TestEnv.AftersaleCreateBody body, long memberId) {
        if (body == null || body.reason == null || body.reason.trim().isEmpty()) {
            throw new MallException("退货原因不能为空");
        }
        TestEnv.Order order = aftersales.getOrder(body.orderId);
        if (order == null || order.memberId != memberId) {
            throw new MallException("无权对该订单申请退货");
        }
        if (!MallStatusEnum.Order.TO_RECEIVE.equals(order.status)) {
            throw new MallException("订单非待收货状态，无法申请退货");
        }
        long id = aftersales.nextAftersaleId();
        TestEnv.Aftersale a = new TestEnv.Aftersale(id, body.orderId, memberId, body.reason);
        a.status = MallStatusEnum.Aftersale.PENDING;
        aftersales.saveAftersale(a);
        order.status = MallStatusEnum.Order.RETURNING;
        aftersales.saveOrder(order);
        aftersales.zremAutoReceive(body.orderId);
        return id;
    }

    /** 审核：同意回退库存并置5/1；不同意仅置2，库存/订单不变；重复审核拒绝 */
    public void audit(long aftersaleId, boolean approve) {
        TestEnv.Aftersale a = aftersales.getAftersale(aftersaleId);
        if (a == null) {
            throw new MallException("售后单不存在");
        }
        if (!MallStatusEnum.Aftersale.PENDING.equals(a.status)) {
            throw new MallException("售后单已审核，请勿重复操作");
        }
        TestEnv.Order order = aftersales.getOrder(a.orderId);
        if (approve) {
            // 逐明细回退库存（写 R 流水），事务一致性由 Service 边界保证
            if (order != null) {
                for (TestEnv.OrderItem item : order.items) {
                    stockService.refund(item.productId, item.quantity, order.orderId);
                }
                order.status = MallStatusEnum.Order.RETURNED;
                aftersales.saveOrder(order);
            }
            a.status = MallStatusEnum.Aftersale.APPROVED;
            aftersales.saveAftersale(a);
        } else {
            a.status = MallStatusEnum.Aftersale.REJECTED;
            aftersales.saveAftersale(a);
            // 不同意不改变订单与库存（订单状态保持不变）
        }
    }
}
