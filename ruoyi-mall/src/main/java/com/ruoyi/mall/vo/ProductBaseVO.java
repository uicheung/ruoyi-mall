package com.ruoyi.mall.vo;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 商品基础信息（不含库存投影），用于商品详情缓存存储。
 */
public class ProductBaseVO
{
    private Long productId;
    private Long categoryId;
    private String productName;
    private String subTitle;
    private BigDecimal price;
    private String image;
    private String description;
    private String status;
    private Date createTime;

    public static ProductBaseVO from(ProductVO vo)
    {
        if (vo == null)
        {
            return null;
        }
        ProductBaseVO base = new ProductBaseVO();
        base.setProductId(vo.getProductId());
        base.setCategoryId(vo.getCategoryId());
        base.setProductName(vo.getProductName());
        base.setSubTitle(vo.getSubTitle());
        base.setPrice(vo.getPrice());
        base.setImage(vo.getImage());
        base.setDescription(vo.getDescription());
        base.setStatus(vo.getStatus());
        base.setCreateTime(vo.getCreateTime());
        return base;
    }

    public Long getProductId()
    {
        return productId;
    }

    public void setProductId(Long productId)
    {
        this.productId = productId;
    }

    public Long getCategoryId()
    {
        return categoryId;
    }

    public void setCategoryId(Long categoryId)
    {
        this.categoryId = categoryId;
    }

    public String getProductName()
    {
        return productName;
    }

    public void setProductName(String productName)
    {
        this.productName = productName;
    }

    public String getSubTitle()
    {
        return subTitle;
    }

    public void setSubTitle(String subTitle)
    {
        this.subTitle = subTitle;
    }

    public BigDecimal getPrice()
    {
        return price;
    }

    public void setPrice(BigDecimal price)
    {
        this.price = price;
    }

    public String getImage()
    {
        return image;
    }

    public void setImage(String image)
    {
        this.image = image;
    }

    public String getDescription()
    {
        return description;
    }

    public void setDescription(String description)
    {
        this.description = description;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }
}
