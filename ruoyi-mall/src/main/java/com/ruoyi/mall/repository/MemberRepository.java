package com.ruoyi.mall.repository;

import com.ruoyi.mall.redtest.TestEnv;

/**
 * 会员仓储抽象（生产版由 MyBatis Mapper 实现，仅操作 mall_member）。
 */
public interface MemberRepository
{
    TestEnv.Member findByPhone(String phone);

    TestEnv.Member getMember(long memberId);

    void saveMember(TestEnv.Member member);

    long nextMemberId();

    java.util.List<TestEnv.Member> listAll();
}
