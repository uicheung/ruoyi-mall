package com.ruoyi.mall.domain;

import java.util.Date;

/**
 * 售后退货申请 mall_aftersale（仅退货退款）
 */
public class MallAftersale
{
    private Long aftersaleId;
    private String aftersaleNo;
    private Long orderId;
    private Long memberId;
    private String reason;
    /** 退款类型：ONLY_REFUND仅退款 RETURN_REFUND退货退款 */
    private String type;
    /** 退款金额（null 表示按订单实付全额） */
    private java.math.BigDecimal refundAmount;
    /** 资金状态：0未退款 1退款成功 2退款失败 */
    private String refundStatus;
    /** 状态：0待审核 1同意 2不同意 */
    private String status;
    private String auditBy;
    private Date auditTime;
    private String delFlag;
    private Date createTime;
    private Date updateTime;
    private String remark;

    public Long getAftersaleId()
    {
        return aftersaleId;
    }

    public void setAftersaleId(Long aftersaleId)
    {
        this.aftersaleId = aftersaleId;
    }

    public String getAftersaleNo()
    {
        return aftersaleNo;
    }

    public void setAftersaleNo(String aftersaleNo)
    {
        this.aftersaleNo = aftersaleNo;
    }

    public Long getOrderId()
    {
        return orderId;
    }

    public void setOrderId(Long orderId)
    {
        this.orderId = orderId;
    }

    public Long getMemberId()
    {
        return memberId;
    }

    public void setMemberId(Long memberId)
    {
        this.memberId = memberId;
    }

    public String getReason()
    {
        return reason;
    }

    public void setReason(String reason)
    {
        this.reason = reason;
    }

    public String getType()
    {
        return type;
    }

    public void setType(String type)
    {
        this.type = type;
    }

    public java.math.BigDecimal getRefundAmount()
    {
        return refundAmount;
    }

    public void setRefundAmount(java.math.BigDecimal refundAmount)
    {
        this.refundAmount = refundAmount;
    }

    public String getRefundStatus()
    {
        return refundStatus;
    }

    public void setRefundStatus(String refundStatus)
    {
        this.refundStatus = refundStatus;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getAuditBy()
    {
        return auditBy;
    }

    public void setAuditBy(String auditBy)
    {
        this.auditBy = auditBy;
    }

    public Date getAuditTime()
    {
        return auditTime;
    }

    public void setAuditTime(Date auditTime)
    {
        this.auditTime = auditTime;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public Date getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime)
    {
        this.updateTime = updateTime;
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
