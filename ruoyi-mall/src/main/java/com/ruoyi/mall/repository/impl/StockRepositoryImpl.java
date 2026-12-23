package com.ruoyi.mall.repository.impl;

import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.mall.cache.MallProductCache;
import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.domain.MallStock;
import com.ruoyi.mall.domain.MallStockLog;
import com.ruoyi.mall.mapper.MallStockLogMapper;
import com.ruoyi.mall.mapper.MallStockMapper;
import com.ruoyi.mall.repository.StockRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

/**
 * 库存仓储生产实现（防超卖核心）。
 * 条件扣减由 SQL "UPDATE ... WHERE quantity>=qty" 的原子性与返回影响行数保证。
 */
@Repository
public class StockRepositoryImpl implements StockRepository
{
    @Autowired
    private MallStockMapper stockMapper;

    @Autowired
    private MallStockLogMapper logMapper;

    @Autowired(required = false)
    private MallProductCache productCache;

    @Override
    public int quantityOf(long productId)
    {
        MallStock stock = stockMapper.selectStockByProductId(productId);
        return stock == null || stock.getQuantity() == null ? 0 : stock.getQuantity();
    }

    @Override
    public int deduct(long productId, int qty, long orderId)
    {
        int before = quantityOf(productId);
        int affected = stockMapper.deduct(productId, qty);
        if (affected == 0)
        {
            return 0; // 库存不足，不写流水
        }
        writeLog(productId, orderId, MallConstants.STOCK_CHANGE_DEDUCT, -qty, before, before - qty);
        evictStockCache(productId);
        return affected;
    }

    @Override
    public void refund(long productId, int qty, long orderId)
    {
        ensureStockRow(productId);
        int before = quantityOf(productId);
        stockMapper.refund(productId, qty);
        writeLog(productId, orderId, MallConstants.STOCK_CHANGE_REFUND, qty, before, before + qty);
        evictStockCache(productId);
    }

    @Override
    public void adjust(long productId, int target, String remark)
    {
        ensureStockRow(productId);
        int before = quantityOf(productId);
        stockMapper.adjust(productId, target);
        writeLog(productId, null, MallConstants.STOCK_CHANGE_ADJUST, target - before, before, target, remark);
        evictStockCache(productId);
    }

    /** 库存行不存在时初始化为 0，保证 refund/adjust 可写 */
    private void ensureStockRow(long productId)
    {
        if (stockMapper.selectStockByProductId(productId) == null)
        {
            MallStock stock = new MallStock();
            stock.setProductId(productId);
            stock.setQuantity(0);
            stockMapper.insertStock(stock);
        }
    }

    private void writeLog(long productId, Long orderId, String type, int change, int before, int after)
    {
        writeLog(productId, orderId, type, change, before, after, null);
    }

    private void writeLog(long productId, Long orderId, String type, int change, int before, int after, String remark)
    {
        MallStockLog log = new MallStockLog();
        log.setProductId(productId);
        log.setOrderId(orderId);
        log.setChangeType(type);
        log.setChangeQuantity(change);
        log.setBeforeQuantity(before);
        log.setAfterQuantity(after);
        log.setRemark(remark);
        log.setCreateBy(currentUser());
        logMapper.insertLog(log);
    }

    private void evictStockCache(long productId)
    {
        if (productCache != null) productCache.evictStock(productId);
    }

    private String currentUser()
    {
        try
        {
            return SecurityUtils.getUsername();
        }
        catch (Exception ex)
        {
            return "mall";
        }
    }
}
