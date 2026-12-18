package com.ruoyi.mall.repository.impl;

import com.ruoyi.mall.domain.MallAddress;
import com.ruoyi.mall.mapper.MallAddressMapper;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.AddressRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * 收货地址仓储生产实现（MyBatis）。
 *
 * <p>写操作一律带 member_id 条件；计数只认 del_flag='0'；所有按ID查询走 selectByIdAndMember。</p>
 */
@Repository
public class AddressRepositoryImpl implements AddressRepository
{
    @Autowired
    private MallAddressMapper addressMapper;

    @Override
    public List<TestEnv.Address> selectByMemberId(long memberId)
    {
        List<TestEnv.Address> result = new ArrayList<>();
        for (MallAddress e : addressMapper.selectByMemberId(memberId))
        {
            result.add(toCarrier(e));
        }
        return result;
    }

    @Override
    public int countByMemberId(long memberId)
    {
        return addressMapper.countByMemberId(memberId);
    }

    @Override
    public void save(TestEnv.Address address)
    {
        if (address == null) return;
        MallAddress entity = address.addressId > 0
                ? addressMapper.selectByIdAndMember(address.addressId, address.memberId) : null;
        boolean insert = entity == null;
        if (insert)
        {
            entity = new MallAddress();
            entity.setAddressId(address.addressId > 0 ? address.addressId : null);
        }
        entity.setMemberId(address.memberId);
        entity.setReceiverName(address.receiverName);
        entity.setReceiverPhone(address.receiverPhone);
        entity.setReceiverAddress(address.receiverAddress);
        entity.setIsDefault(nvl(address.isDefault, "0"));
        entity.setDelFlag(nvl(address.delFlag, "0"));
        if (insert)
        {
            addressMapper.insertAddress(entity);
        }
        else
        {
            addressMapper.updateAddress(entity);
        }
    }

    @Override
    public void softDelete(long addressId, long memberId)
    {
        addressMapper.softDelete(addressId, memberId);
    }

    @Override
    public int clearDefaultByMember(long memberId)
    {
        return addressMapper.clearDefaultByMember(memberId);
    }

    @Override
    public int setDefault(long addressId, long memberId)
    {
        return addressMapper.setDefault(addressId, memberId);
    }

    @Override
    public TestEnv.Address selectEarliestByMember(long memberId)
    {
        return toCarrier(addressMapper.selectEarliestByMember(memberId));
    }

    @Override
    public long nextAddressId()
    {
        Long max = addressMapper.selectMaxAddressId();
        long seed = (max == null ? 0L : max) + 1L;
        // 生产环境主键由 AUTO_INCREMENT 生成，返回 0 表示让 insert 使用自增 ID
        return seed == 1L ? 0L : seed;
    }

    @Override
    public TestEnv.Address selectByIdAndMember(long addressId, long memberId)
    {
        return toCarrier(addressMapper.selectByIdAndMember(addressId, memberId));
    }

    private static String nvl(String v, String def)
    {
        return v == null || v.trim().isEmpty() ? def : v;
    }

    private TestEnv.Address toCarrier(MallAddress e)
    {
        if (e == null) return null;
        TestEnv.Address a = new TestEnv.Address();
        a.addressId = e.getAddressId() == null ? 0L : e.getAddressId();
        a.memberId = e.getMemberId() == null ? 0L : e.getMemberId();
        a.receiverName = e.getReceiverName();
        a.receiverPhone = e.getReceiverPhone();
        a.receiverAddress = e.getReceiverAddress();
        a.isDefault = e.getIsDefault() == null ? "0" : e.getIsDefault();
        a.delFlag = e.getDelFlag() == null ? "0" : e.getDelFlag();
        a.createTime = e.getCreateTime();
        a.updateTime = e.getUpdateTime() == null ? null : e.getUpdateTime().toString();
        a.remark = e.getRemark();
        return a;
    }
}
