package com.ruoyi.mall.domain;

import java.util.Date;

/**
 * 商城会员购物车 mall_cart。
 *
 * <p>仅存 member_id / product_id / quantity / selected，商品名/单价/主图由 mall_product 实时投影。</p>
 */
public class MallCart
{
    private Long cartId;
    private Long memberId;
    private Long productId;
    private Integer quantity;
    /** 是否勾选：0否 1是 */
    private String selected;
    private Date createTime;
    private Date updateTime;

    public Long getCartId()
    {
        return cartId;
    }

    public void setCartId(Long cartId)
    {
        this.cartId = cartId;
    }

    public Long getMemberId()
    {
        return memberId;
    }

    public void setMemberId(Long memberId)
    {
        this.memberId = memberId;
    }

    public Long getProductId()
    {
        return productId;
    }

    public void setProductId(Long productId)
    {
        this.productId = productId;
    }

    public Integer getQuantity()
    {
        return quantity;
    }

    public void setQuantity(Integer quantity)
    {
        this.quantity = quantity;
    }

    public String getSelected()
    {
        return selected;
    }

    public void setSelected(String selected)
    {
        this.selected = selected;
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
}
