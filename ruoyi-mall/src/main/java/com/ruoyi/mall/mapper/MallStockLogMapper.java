package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallStockLog;
import java.util.List;

/**
 * 库存流水 数据层
 */
public interface MallStockLogMapper
{
    List<MallStockLog> selectLogList(MallStockLog log);

    int insertLog(MallStockLog log);
}
