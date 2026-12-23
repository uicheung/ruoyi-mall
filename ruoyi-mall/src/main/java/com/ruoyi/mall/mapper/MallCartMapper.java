package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallCart;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 购物车 数据层
 */
public interface MallCartMapper
{
    /** 按会员列出全部购物车条目（创建时间 DESC） */
    List<MallCart> selectByMemberId(@Param("memberId") Long memberId);

    /** 按会员+商品查询单条 */
    MallCart selectByMemberAndProduct(@Param("memberId") Long memberId, @Param("productId") Long productId);

    /** 新增条目 */
    int insertCart(MallCart cart);

    /** 更新数量（带 member_id + product_id 条件） */
    int updateQuantity(@Param("memberId") Long memberId, @Param("productId") Long productId,
                       @Param("quantity") Integer quantity);

    /** 更新勾选状态（带 member_id 条件） */
    int updateSelected(@Param("memberId") Long memberId, @Param("productId") Long productId,
                       @Param("selected") String selected);

    /** 全选/全不选（带 member_id 条件） */
    int updateSelectedAll(@Param("memberId") Long memberId, @Param("selected") String selected);

    /** 删除单条（带 member_id 条件） */
    int deleteByMemberAndProduct(@Param("memberId") Long memberId, @Param("productId") Long productId);

    /** 清空某会员已勾选条目 */
    int deleteSelected(@Param("memberId") Long memberId);

    /** 清空某会员全部条目 */
    int deleteByMemberId(@Param("memberId") Long memberId);
}
