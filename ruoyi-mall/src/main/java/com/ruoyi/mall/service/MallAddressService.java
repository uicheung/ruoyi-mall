package com.ruoyi.mall.service;

import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.vo.AddressVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 地址服务生产入口（交付路径 com.ruoyi.mall.service.MallAddressService）。
 *
 * <p>业务规则实现在 {@link com.ruoyi.mall.address.MallAddressService}（同时供 Red Test 反射使用），
 * 本类仅做生产场景委托，保持 Controller 的注入契约稳定。</p>
 */
@Service
public class MallAddressService
{
    @Autowired
    private com.ruoyi.mall.address.MallAddressService delegate;

    public long create(TestEnv.AddressCreateBody body, long memberId)
    {
        return delegate.create(body, memberId);
    }

    public AddressVO detail(long addressId, long memberId)
    {
        return delegate.detail(addressId, memberId);
    }

    public void update(long addressId, TestEnv.AddressUpdateBody body, long memberId)
    {
        delegate.update(addressId, body, memberId);
    }

    public void delete(long addressId, long memberId)
    {
        delegate.delete(addressId, memberId);
    }

    public void setDefault(long addressId, long memberId)
    {
        delegate.setDefault(addressId, memberId);
    }

    public List<AddressVO> list(long memberId)
    {
        return delegate.list(memberId);
    }
}
