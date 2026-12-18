package com.ruoyi.mall.vo;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/** 订单响应（api.md §3 OrderVO，含明细） */
public class OrderVO
{
    private Long orderId;
    private String orderNo;
    private String status;
    private BigDecimal totalAmount;
    private BigDecimal payAmount;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Date payTime;
    private Date deliverTime;
    private Date receiveTime;
    private Date createTime;
    /** 是否可申请售后（status=3 且窗口内且无未删除售后单） */
    private Boolean afterSaleEligible;
    /** 售后窗口时长（小时，读系统参数含默认1兜底） */
    private Double afterSaleWindowHours;
    private List<ItemVO> items;

    public static class ItemVO
    {
        private Long productId;
        private String productName;
        private BigDecimal price;
        private Integer quantity;
        /** 商品主图（下单时从 mall_product 投影，便于列表/详情展示） */
        private String image;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public String getImage() { return image; }
        public void setImage(String image) { this.image = image; }
    }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public BigDecimal getPayAmount() { return payAmount; }
    public void setPayAmount(BigDecimal payAmount) { this.payAmount = payAmount; }
    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }
    public String getReceiverPhone() { return receiverPhone; }
    public void setReceiverPhone(String receiverPhone) { this.receiverPhone = receiverPhone; }
    public String getReceiverAddress() { return receiverAddress; }
    public void setReceiverAddress(String receiverAddress) { this.receiverAddress = receiverAddress; }
    public Date getPayTime() { return payTime; }
    public void setPayTime(Date payTime) { this.payTime = payTime; }
    public Date getDeliverTime() { return deliverTime; }
    public void setDeliverTime(Date deliverTime) { this.deliverTime = deliverTime; }
    public Date getReceiveTime() { return receiveTime; }
    public void setReceiveTime(Date receiveTime) { this.receiveTime = receiveTime; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Boolean getAfterSaleEligible() { return afterSaleEligible; }
    public void setAfterSaleEligible(Boolean afterSaleEligible) { this.afterSaleEligible = afterSaleEligible; }
    public Double getAfterSaleWindowHours() { return afterSaleWindowHours; }
    public void setAfterSaleWindowHours(Double afterSaleWindowHours) { this.afterSaleWindowHours = afterSaleWindowHours; }
    public List<ItemVO> getItems() { return items; }
    public void setItems(List<ItemVO> items) { this.items = items; }
}
