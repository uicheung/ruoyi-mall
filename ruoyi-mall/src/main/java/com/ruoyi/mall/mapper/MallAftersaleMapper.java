package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallAftersale;
import java.util.List;

/**
 * 售后退货申请 数据层
 */
public interface MallAftersaleMapper
{
    MallAftersale selectAftersaleById(Long aftersaleId);

    /** 当前最大售后ID（Redis 自增序列播种用） */
    Long selectMaxAftersaleId();

    List<MallAftersale> selectAftersaleList(MallAftersale aftersale);

    int insertAftersale(MallAftersale aftersale);

    /** 审核更新状态（含 audit_by/audit_time） */
    int updateAftersale(MallAftersale aftersale);
}
