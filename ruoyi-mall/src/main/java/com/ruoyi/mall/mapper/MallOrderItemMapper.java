package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallOrderItem;
import java.util.List;

/**
 * 订单明细 数据层
 */
public interface MallOrderItemMapper
{
    List<MallOrderItem> selectItemsByOrderId(Long orderId);

    int insertItem(MallOrderItem item);

    /** 按订单物理删除明细（订单创建失败回滚时/重复保存兜底） */
    int deleteItemsByOrderId(Long orderId);
}
