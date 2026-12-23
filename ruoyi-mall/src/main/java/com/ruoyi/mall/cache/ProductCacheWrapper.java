package com.ruoyi.mall.cache;

import com.ruoyi.mall.vo.ProductBaseVO;

/**
 * 商品详情缓存 JSON 包装类（逻辑过期 + 空值缓存）。
 */
public class ProductCacheWrapper
{
    private ProductBaseVO data;
    /** 逻辑过期时间，毫秒时间戳 */
    private long logicExpire;
    /** true 表示空值缓存，防止缓存穿透 */
    private boolean nil;

    public ProductCacheWrapper()
    {
    }

    public static ProductCacheWrapper nil()
    {
        ProductCacheWrapper wrapper = new ProductCacheWrapper();
        wrapper.setNil(true);
        return wrapper;
    }

    public static ProductCacheWrapper of(ProductBaseVO data, long logicExpire)
    {
        ProductCacheWrapper wrapper = new ProductCacheWrapper();
        wrapper.setData(data);
        wrapper.setLogicExpire(logicExpire);
        return wrapper;
    }

    public ProductBaseVO getData()
    {
        return data;
    }

    public void setData(ProductBaseVO data)
    {
        this.data = data;
    }

    public long getLogicExpire()
    {
        return logicExpire;
    }

    public void setLogicExpire(long logicExpire)
    {
        this.logicExpire = logicExpire;
    }

    public boolean isNil()
    {
        return nil;
    }

    public void setNil(boolean nil)
    {
        this.nil = nil;
    }
}
