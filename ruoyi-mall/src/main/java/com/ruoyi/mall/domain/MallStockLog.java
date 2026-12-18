package com.ruoyi.mall.domain;

import java.util.Date;

/**
 * 库存流水 mall_stock_log
 */
public class MallStockLog
{
    private Long logId;
    private Long productId;
    private Long orderId;
    /** D扣减 R回退 M手工调整 */
    private String changeType;
    private Integer changeQuantity;
    private Integer beforeQuantity;
    private Integer afterQuantity;
    private String createBy;
    private Date createTime;
    private String remark;

    public Long getLogId()
    {
        return logId;
    }

    public void setLogId(Long logId)
    {
        this.logId = logId;
    }

    public Long getProductId()
    {
        return productId;
    }

    public void setProductId(Long productId)
    {
        this.productId = productId;
    }

    public Long getOrderId()
    {
        return orderId;
    }

    public void setOrderId(Long orderId)
    {
        this.orderId = orderId;
    }

    public String getChangeType()
    {
        return changeType;
    }

    public void setChangeType(String changeType)
    {
        this.changeType = changeType;
    }

    public Integer getChangeQuantity()
    {
        return changeQuantity;
    }

    public void setChangeQuantity(Integer changeQuantity)
    {
        this.changeQuantity = changeQuantity;
    }

    public Integer getBeforeQuantity()
    {
        return beforeQuantity;
    }

    public void setBeforeQuantity(Integer beforeQuantity)
    {
        this.beforeQuantity = beforeQuantity;
    }

    public Integer getAfterQuantity()
    {
        return afterQuantity;
    }

    public void setAfterQuantity(Integer afterQuantity)
    {
        this.afterQuantity = afterQuantity;
    }

    public String getCreateBy()
    {
        return createBy;
    }

    public void setCreateBy(String createBy)
    {
        this.createBy = createBy;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public String getRemark()
    {
        return remark;
    }

    public void setRemark(String remark)
    {
        this.remark = remark;
    }
}
