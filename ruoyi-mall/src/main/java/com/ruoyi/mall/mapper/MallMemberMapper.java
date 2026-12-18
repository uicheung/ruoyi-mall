package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallMember;
import java.util.List;

/**
 * 会员 数据层（仅 mall_member，与 sys_user 隔离）
 */
public interface MallMemberMapper
{
    MallMember selectMemberByPhone(String phone);

    MallMember selectMemberById(Long memberId);

    List<MallMember> selectMemberList(MallMember member);

    int insertMember(MallMember member);

    int updateMember(MallMember member);
}
