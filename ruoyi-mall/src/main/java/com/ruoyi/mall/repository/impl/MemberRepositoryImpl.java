package com.ruoyi.mall.repository.impl;

import com.ruoyi.mall.domain.MallMember;
import com.ruoyi.mall.mapper.MallMemberMapper;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * 会员仓储生产实现（MyBatis，仅 mall_member）。
 */
@Repository
public class MemberRepositoryImpl implements MemberRepository
{
    @Autowired
    private MallMemberMapper memberMapper;

    @Override
    public TestEnv.Member findByPhone(String phone)
    {
        return toCarrier(memberMapper.selectMemberByPhone(phone));
    }

    @Override
    public TestEnv.Member getMember(long memberId)
    {
        return toCarrier(memberMapper.selectMemberById(memberId));
    }

    @Override
    public void saveMember(TestEnv.Member member)
    {
        if (member == null) return;
        MallMember entity = member.memberId > 0 ? memberMapper.selectMemberById(member.memberId) : null;
        if (entity == null)
        {
            entity = new MallMember();
            MallMember existing = memberMapper.selectMemberByPhone(member.phone);
            if (existing != null)
            {
                // 手机号唯一：更新既有记录（注册查重由 Service 保证，这里仅兜底）
                entity = existing;
            }
        }
        entity.setPhone(member.phone);
        if (member.password != null) entity.setPassword(member.password);
        if (member.nickName != null) entity.setNickName(member.nickName);
        if (entity.getStatus() == null) entity.setStatus("0");
        if (entity.getMemberId() == null)
        {
            memberMapper.insertMember(entity);
            member.memberId = entity.getMemberId();
        }
        else
        {
            memberMapper.updateMember(entity);
        }
    }

    @Override
    public long nextMemberId()
    {
        // 自增主键由数据库生成，返回 0 让 saveMember 走 insert 分支
        return 0L;
    }

    @Override
    public List<TestEnv.Member> listAll()
    {
        List<MallMember> entities = memberMapper.selectMemberList(new MallMember());
        List<TestEnv.Member> result = new ArrayList<>();
        for (MallMember e : entities) result.add(toCarrier(e));
        return result;
    }

    private TestEnv.Member toCarrier(MallMember e)
    {
        if (e == null) return null;
        TestEnv.Member m = new TestEnv.Member(e.getMemberId() == null ? 0L : e.getMemberId(), e.getPhone());
        m.nickName = e.getNickName();
        m.password = e.getPassword();
        return m;
    }
}
