package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallStock;
import org.apache.ibatis.annotations.Param;
import java.util.Collection;
import java.util.List;

/**
 * 库存台账 数据层（防超卖核心：条件扣减）
 */
public interface MallStockMapper
{
    MallStock selectStockByProductId(Long productId);

    /** 按 product_id 批量查库存（ids 为空返回空集合） */
    List<MallStock> selectStockByProductIds(@Param("ids") Collection<Long> ids);

    List<MallStock> selectStockList(MallStock stock);

    /** 若库存行不存在则初始化（adjust/refund 时兜底） */
    int insertStock(MallStock stock);

    /** 条件扣减，返回影响行数（0 表示库存不足）。SQL 带 quantity>=qty 原子条件 */
    int deduct(@Param("productId") Long productId, @Param("qty") int qty);

    /** 回退库存（不做 >= 校验） */
    int refund(@Param("productId") Long productId, @Param("qty") int qty);

    /** 手工调整为指定目标库存，返回变动前数量用于写流水 */
    int adjust(@Param("productId") Long productId, @Param("target") int target);
}
