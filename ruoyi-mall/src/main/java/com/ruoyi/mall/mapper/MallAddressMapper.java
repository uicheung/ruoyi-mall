package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallAddress;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 收货地址 数据层
 */
public interface MallAddressMapper
{
    /** 按会员列出未删除地址（默认优先、create_time DESC、address_id DESC） */
    List<MallAddress> selectByMemberId(@Param("memberId") Long memberId);

    /** 未删除地址计数 */
    int countByMemberId(@Param("memberId") Long memberId);

    /** 唯一合法的按ID查询入口（带 memberId，del_flag='0'） */
    MallAddress selectByIdAndMember(@Param("addressId") Long addressId, @Param("memberId") Long memberId);

    /** 创建最早的一条未删除地址（删默认补位） */
    MallAddress selectEarliestByMember(@Param("memberId") Long memberId);

    /** 当前最大地址ID（自增序列兜底播种） */
    Long selectMaxAddressId();

    int insertAddress(MallAddress address);

    /** 全字段更新（写操作带 member_id 条件由调用方保证，update 内以 address_id+member_id 定位） */
    int updateAddress(MallAddress address);

    /** 软删（同时清默认，带 member_id 条件） */
    int softDelete(@Param("addressId") Long addressId, @Param("memberId") Long memberId);

    /** 清某会员全部默认 */
    int clearDefaultByMember(@Param("memberId") Long memberId);

    /** 将指定地址设为默认（带 member_id 条件） */
    int setDefault(@Param("addressId") Long addressId, @Param("memberId") Long memberId);
}
