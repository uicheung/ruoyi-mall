package com.ruoyi.mall.inventory;

import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.StockRepository;

/**
 * H5 商城库存域服务（内存版业务规则）。
 *
 * <p>业务规则（防超卖）在 deduct 中以「条件扣减」体现：返回受影响行数，0 表示库存不足。
 * 仓储访问抽象为 {@link StockRepository}，生产版由 MyBatis 实现替换。</p>
 */
public class MallStockService {

    private final StockRepository repository;

    public MallStockService() {
        this(null);
    }

    public MallStockService(TestEnv env) {
        this((StockRepository) env);
    }

    /** 供生产版/其它仓储实现注入 */
    public MallStockService(StockRepository repository) {
        this.repository = repository;
    }

    /**
     * 条件扣减：UPDATE mall_stock SET quantity=quantity-qty,version=version+1
     * WHERE product_id=? AND quantity>=qty。返回影响行数，0 表示库存不足。
     */
    public int deduct(long productId, int qty, long orderId) {
        return repo().deduct(productId, qty, orderId);
    }

    /** 回退库存（退货同意），写 R 流水 */
    public void refund(long productId, int qty, long orderId) {
        repo().refund(productId, qty, orderId);
    }

    /** 手工调整库存，写 M 流水 */
    public void adjust(long productId, int target, String remark) {
        repo().adjust(productId, target, remark);
    }

    private StockRepository repo() {
        if (repository == null) {
            throw new IllegalStateException("StockRepository 未初始化");
        }
        return repository;
    }
}
