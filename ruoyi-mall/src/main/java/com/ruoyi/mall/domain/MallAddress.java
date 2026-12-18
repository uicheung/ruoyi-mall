package com.ruoyi.mall.domain;

import java.util.Date;

/**
 * 商城会员收货地址 mall_address。
 *
 * <p>receiver_* 三字段与 mall_order.receiver_* 同类型同长度，保证下单快照可直接搬运。</p>
 */
public class MallAddress
{
    private Long addressId;
    private Long memberId;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    /** 是否默认：0否 1是（唯一性由应用层事务保证） */
    private String isDefault;
    /** 删除标志：0存在 2删除（软删） */
    private String delFlag;
    /** 创建时间（删默认后按最早一条补位） */
    private Date createTime;
    private Date updateTime;
    private String remark;

    public Long getAddressId()
    {
        return addressId;
    }

    public void setAddressId(Long addressId)
    {
        this.addressId = addressId;
    }

    public Long getMemberId()
    {
        return memberId;
    }

    public void setMemberId(Long memberId)
    {
        this.memberId = memberId;
    }

    public String getReceiverName()
    {
        return receiverName;
    }

    public void setReceiverName(String receiverName)
    {
        this.receiverName = receiverName;
    }

    public String getReceiverPhone()
    {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone)
    {
        this.receiverPhone = receiverPhone;
    }

    public String getReceiverAddress()
    {
        return receiverAddress;
    }

    public void setReceiverAddress(String receiverAddress)
    {
        this.receiverAddress = receiverAddress;
    }

    public String getIsDefault()
    {
        return isDefault;
    }

    public void setIsDefault(String isDefault)
    {
        this.isDefault = isDefault;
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
