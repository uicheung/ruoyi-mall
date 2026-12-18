package com.ruoyi.mall.service;

import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.domain.*;
import com.ruoyi.mall.mapper.*;
import com.ruoyi.mall.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 商城只读查询服务：订单/售后/会员/库存 DO→VO 投影。
 * 写操作由各域业务 Service（MallOrderService 等）负责。
 */
@Service
public class MallReadService
{
    @Autowired private MallOrderMapper orderMapper;
    @Autowired private MallOrderItemMapper itemMapper;
    @Autowired private MallAftersaleMapper aftersaleMapper;
    @Autowired private MallMemberMapper memberMapper;
    @Autowired private MallStockMapper stockMapper;
    @Autowired private MallStockLogMapper stockLogMapper;
    @Autowired private MallProductMapper productMapper;

    // ===== 订单 =====
    public List<OrderVO> listOrders(Long memberId, String status)
    {
        MallOrder q = new MallOrder();
        q.setMemberId(memberId);
        q.setStatus(status);
        List<OrderVO> result = new ArrayList<>();
        for (MallOrder o : orderMapper.selectOrderList(q)) result.add(toOrderVO(o));
        return result;
    }

    public OrderVO getOrder(Long orderId, Long memberId)
    {
        MallOrder o = orderMapper.selectOrderById(orderId);
        if (o == null || (memberId != null && !memberId.equals(o.getMemberId())))
        {
            throw new MallException("订单不存在");
        }
        return toOrderVO(o);
    }

    private OrderVO toOrderVO(MallOrder o)
    {
        OrderVO vo = new OrderVO();
        vo.setOrderId(o.getOrderId());
        vo.setOrderNo(o.getOrderNo());
        vo.setStatus(o.getStatus());
        vo.setTotalAmount(o.getTotalAmount());
        vo.setPayAmount(o.getPayAmount());
        vo.setReceiverName(o.getReceiverName());
        vo.setReceiverPhone(o.getReceiverPhone());
        vo.setReceiverAddress(o.getReceiverAddress());
        vo.setPayTime(o.getPayTime());
        vo.setDeliverTime(o.getDeliverTime());
        vo.setReceiveTime(o.getReceiveTime());
        vo.setCreateTime(o.getCreateTime());
        List<OrderVO.ItemVO> items = new ArrayList<>();
        for (MallOrderItem i : itemMapper.selectItemsByOrderId(o.getOrderId()))
        {
            OrderVO.ItemVO iv = new OrderVO.ItemVO();
            iv.setProductId(i.getProductId());
            iv.setProductName(i.getProductName());
            iv.setPrice(i.getPrice());
            iv.setQuantity(i.getQuantity());
            items.add(iv);
        }
        vo.setItems(items);
        return vo;
    }

    /** 用户端支付响应需要 orderNo/totalAmount，读取归属订单 */
    public MallOrder requireOwnOrder(Long orderId, Long memberId)
    {
        MallOrder o = orderMapper.selectOrderById(orderId);
        if (o == null || !memberId.equals(o.getMemberId())) throw new MallException("无权操作该订单");
        return o;
    }

    // ===== 售后 =====
    public List<AftersaleVO> listAftersales(String status, Long memberId)
    {
        MallAftersale q = new MallAftersale();
        q.setStatus(status);
        q.setMemberId(memberId);
        List<AftersaleVO> result = new ArrayList<>();
        for (MallAftersale a : aftersaleMapper.selectAftersaleList(q)) result.add(toAftersaleVO(a));
        return result;
    }

    public AftersaleVO getAftersale(Long aftersaleId, Long memberId)
    {
        MallAftersale a = aftersaleMapper.selectAftersaleById(aftersaleId);
        if (a == null || (memberId != null && !memberId.equals(a.getMemberId())))
        {
            throw new MallException("退货申请不存在");
        }
        return toAftersaleVO(a);
    }

    public MallAftersale requireAftersale(Long aftersaleId)
    {
        MallAftersale a = aftersaleMapper.selectAftersaleById(aftersaleId);
        if (a == null) throw new MallException("售后单不存在");
        return a;
    }

    private AftersaleVO toAftersaleVO(MallAftersale a)
    {
        AftersaleVO vo = new AftersaleVO();
        vo.setAftersaleId(a.getAftersaleId());
        vo.setAftersaleNo(a.getAftersaleNo());
        vo.setOrderId(a.getOrderId());
        vo.setMemberId(a.getMemberId());
        vo.setReason(a.getReason());
        vo.setStatus(a.getStatus());
        vo.setAuditBy(a.getAuditBy());
        vo.setAuditTime(a.getAuditTime());
        vo.setCreateTime(a.getCreateTime());
        return vo;
    }

    // ===== 会员 =====
    public List<MemberVO> listMembers(String phone, String status)
    {
        MallMember q = new MallMember();
        q.setPhone(phone);
        q.setStatus(status);
        List<MemberVO> result = new ArrayList<>();
        for (MallMember m : memberMapper.selectMemberList(q)) result.add(toMemberVO(m));
        return result;
    }

    public MemberVO getMember(Long memberId, Long currentMemberId)
    {
        MallMember m = memberMapper.selectMemberById(memberId);
        if (m == null || (currentMemberId != null && !currentMemberId.equals(memberId)))
        {
            throw new MallException("会员不存在");
        }
        return toMemberVO(m);
    }

    public MallMember requireMember(Long memberId)
    {
        MallMember m = memberMapper.selectMemberById(memberId);
        if (m == null) throw new MallException("会员不存在");
        return m;
    }

    private MemberVO toMemberVO(MallMember m)
    {
        MemberVO vo = new MemberVO();
        vo.setMemberId(m.getMemberId());
        vo.setPhone(m.getPhone());
        vo.setNickName(m.getNickName());
        vo.setAvatar(m.getAvatar());
        vo.setStatus(m.getStatus());
        vo.setLoginDate(m.getLoginDate());
        return vo;
    }

    // ===== 库存 =====
    public List<StockVO> listStock(Long productId)
    {
        MallStock q = new MallStock();
        q.setProductId(productId);
        List<StockVO> result = new ArrayList<>();
        for (MallStock s : stockMapper.selectStockList(q)) result.add(toStockVO(s));
        return result;
    }

    public StockVO getStock(Long productId)
    {
        MallStock s = stockMapper.selectStockByProductId(productId);
        if (s == null) throw new MallException("库存记录不存在");
        return toStockVO(s);
    }

    private StockVO toStockVO(MallStock s)
    {
        StockVO vo = new StockVO();
        vo.setProductId(s.getProductId());
        vo.setQuantity(s.getQuantity());
        vo.setUpdateTime(s.getUpdateTime());
        MallProduct p = productMapper.selectProductById(s.getProductId());
        if (p != null) vo.setProductName(p.getProductName());
        return vo;
    }

    public List<StockLogVO> listStockLogs(Long productId)
    {
        MallStockLog q = new MallStockLog();
        q.setProductId(productId);
        List<StockLogVO> result = new ArrayList<>();
        for (MallStockLog l : stockLogMapper.selectLogList(q)) result.add(toStockLogVO(l));
        return result;
    }

    private StockLogVO toStockLogVO(MallStockLog l)
    {
        StockLogVO vo = new StockLogVO();
        vo.setLogId(l.getLogId());
        vo.setProductId(l.getProductId());
        vo.setOrderId(l.getOrderId());
        vo.setChangeType(l.getChangeType());
        vo.setChangeQuantity(l.getChangeQuantity());
        vo.setBeforeQuantity(l.getBeforeQuantity());
        vo.setAfterQuantity(l.getAfterQuantity());
        vo.setCreateTime(l.getCreateTime());
        vo.setRemark(l.getRemark());
        return vo;
    }
}
