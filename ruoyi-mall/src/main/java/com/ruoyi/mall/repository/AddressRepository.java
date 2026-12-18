package com.ruoyi.mall.repository;

import com.ruoyi.mall.redtest.TestEnv;

import java.util.List;

/**
 * 收货地址仓储抽象（生产版由 MyBatis Mapper 实现）。
 *
 * <p>以 {@link TestEnv.Address} 作为跨内存/生产两种实现的统一载体，Service 业务规则无需分叉。
 * 遵循 A-3：不提供裸 {@code selectById(long)}，所有业务路径只用
 * {@link #selectByIdAndMember(long, long)}，杜绝绕过 memberId 过滤的越权查询。</p>
 */
public interface AddressRepository
{
    /** 按会员列出未删除地址（默认优先、create_time DESC、address_id DESC） */
    List<TestEnv.Address> selectByMemberId(long memberId);

    /** 未删除地址计数（上限校验，del_flag='0'） */
    int countByMemberId(long memberId);

    /** 新增或更新地址（写操作均带 member_id 条件） */
    void save(TestEnv.Address address);

    /** 软删地址（同时清默认） */
    void softDelete(long addressId, long memberId);

    /** 清某会员全部默认（is_default=0） */
    int clearDefaultByMember(long memberId);

    /** 将指定地址设为默认（带 member_id 条件） */
    int setDefault(long addressId, long memberId);

    /** 取该会员创建最早的一条未删除地址（删默认补位用） */
    TestEnv.Address selectEarliestByMember(long memberId);

    /** 取下一个地址ID */
    long nextAddressId();

    /** 按 addressId + memberId 查未删除地址（唯一合法的按ID查询入口） */
    TestEnv.Address selectByIdAndMember(long addressId, long memberId);
}
