package com.ruoyi.mall.repository;

import com.ruoyi.mall.domain.MallCart;

import java.util.List;

/**
 * 购物车仓储接口。所有方法以 memberId 为强制隔离维度。
 */
public interface CartRepository
{
    List<MallCart> selectByMemberId(long memberId);

    MallCart selectByMemberAndProduct(long memberId, long productId);

    void insert(MallCart cart);

    void updateQuantity(long memberId, long productId, int quantity);

    void updateSelected(long memberId, long productId, String selected);

    void updateSelectedAll(long memberId, String selected);

    void deleteByMemberAndProduct(long memberId, long productId);

    void deleteSelected(long memberId);

    void deleteByMemberId(long memberId);
}
