package com.ruoyi.mall.vo;

import java.util.Date;

/** 库存响应（api.md §4 StockVO） */
public class StockVO
{
    private Long productId;
    private String productName;
    private Integer quantity;
    private Date updateTime;

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
