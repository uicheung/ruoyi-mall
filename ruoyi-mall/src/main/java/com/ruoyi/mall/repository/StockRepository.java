package com.ruoyi.mall.repository;

/**
 * 库存仓储抽象（防超卖的核心边界）。
 * 条件扣减返回影响行数=0 表示库存不足；生产版由 MyBatis MallStockMapper 实现。
 */
public interface StockRepository
{
    /** 当前可用库存 */
    int quantityOf(long productId);

    /**
     * 条件扣减（原子）：UPDATE ... WHERE quantity >= qty。
     * @return 影响行数，0 表示库存不足
     */
    int deduct(long productId, int qty, long orderId);

    /** 回退库存（不做 >= 校验），并写 R 流水 */
    void refund(long productId, int qty, long orderId);

    /** 手工调整为指定目标库存，写 M 流水 */
    void adjust(long productId, int target, String remark);
}
