package com.ruoyi.mall.repository.impl;

import com.ruoyi.mall.domain.MallCart;
import com.ruoyi.mall.mapper.MallCartMapper;
import com.ruoyi.mall.repository.CartRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 购物车仓储生产实现（MyBatis）。
 */
@Repository
class CartRepositoryImpl implements CartRepository
{
    @Autowired
    private MallCartMapper cartMapper;

    @Override
    public List<MallCart> selectByMemberId(long memberId)
    {
        return cartMapper.selectByMemberId(memberId);
    }

    @Override
    public MallCart selectByMemberAndProduct(long memberId, long productId)
    {
        return cartMapper.selectByMemberAndProduct(memberId, productId);
    }

    @Override
    public void insert(MallCart cart)
    {
        cartMapper.insertCart(cart);
    }

    @Override
    public void updateQuantity(long memberId, long productId, int quantity)
    {
        cartMapper.updateQuantity(memberId, productId, quantity);
    }

    @Override
    public void updateSelected(long memberId, long productId, String selected)
    {
        cartMapper.updateSelected(memberId, productId, selected);
    }

    @Override
    public void updateSelectedAll(long memberId, String selected)
    {
        cartMapper.updateSelectedAll(memberId, selected);
    }

    @Override
    public void deleteByMemberAndProduct(long memberId, long productId)
    {
        cartMapper.deleteByMemberAndProduct(memberId, productId);
    }

    @Override
    public void deleteSelected(long memberId)
    {
        cartMapper.deleteSelected(memberId);
    }

    @Override
    public void deleteByMemberId(long memberId)
    {
        cartMapper.deleteByMemberId(memberId);
    }
}
