package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallOrder;
import org.apache.ibatis.annotations.Param;
import java.util.Date;
import java.util.List;

/**
 * 订单主表 数据层
 */
public interface MallOrderMapper
{
    MallOrder selectOrderById(Long orderId);

    /** 当前最大订单ID（Redis 自增序列播种用） */
    Long selectMaxOrderId();

    List<MallOrder> selectOrderList(MallOrder order);

    int insertOrder(MallOrder order);

    /** 保存/更新订单全部可变字段（支付/发货/收货/售后状态落库） */
    int updateOrder(MallOrder order);

    /** 条件更新：仅当 status=待收货(2) 时置完成(3)，防自动收货覆盖退货状态 */
    int completeIfToReceive(@Param("orderId") Long orderId,
                            @Param("receiveTime") Date receiveTime,
                            @Param("toReceive") String toReceive,
                            @Param("completed") String completed);
}
