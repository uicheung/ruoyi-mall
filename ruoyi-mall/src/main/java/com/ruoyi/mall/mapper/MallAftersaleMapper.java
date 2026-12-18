package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallAftersale;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 售后退货申请 数据层
 */
public interface MallAftersaleMapper
{
    MallAftersale selectAftersaleById(Long aftersaleId);

    /** 按订单查询未删除售后单（B3 防重复，del_flag='0'） */
    List<MallAftersale> selectByOrderId(@Param("orderId") Long orderId);

    /** 当前最大售后ID（Redis 自增序列播种用） */
    Long selectMaxAftersaleId();

    List<MallAftersale> selectAftersaleList(MallAftersale aftersale);

    int insertAftersale(MallAftersale aftersale);

    /** 审核更新状态（含 audit_by/audit_time） */
    int updateAftersale(MallAftersale aftersale);
}
