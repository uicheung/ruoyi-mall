package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallProduct;
import org.apache.ibatis.annotations.Param;
import java.util.Collection;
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

    /** 商品详情缓存：按 ids 批量查未删除商品 */
    List<MallProduct> selectByIds(@Param("ids") Collection<Long> ids);

    /** 查上架未删除商品 id 列表，可按类目过滤 */
    List<Long> selectOnSaleIdsByCategory(@Param("categoryId") Long categoryId);

    int insertProduct(MallProduct product);

    int updateProduct(MallProduct product);

    /** 上下架：条件更新状态 */
    int updateProductStatus(Long productId, String status);
}
