package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallProduct;
import java.util.List;

/**
 * 商品 数据层
 */
public interface MallProductMapper
{
    List<MallProduct> selectProductList(MallProduct product);

    /** 用户端：仅上架(status=0)且未删除的商品，可按类目过滤 */
    List<MallProduct> selectOnSaleProductList(MallProduct product);

    MallProduct selectProductById(Long productId);

    int insertProduct(MallProduct product);

    int updateProduct(MallProduct product);

    /** 上下架：条件更新状态 */
    int updateProductStatus(Long productId, String status);
}
