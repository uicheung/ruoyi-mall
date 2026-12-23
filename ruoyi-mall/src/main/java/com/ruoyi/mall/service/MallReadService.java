package com.ruoyi.mall.service;

import com.ruoyi.mall.cache.MallProductCache;
import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.domain.*;
import com.ruoyi.mall.mapper.*;
import com.ruoyi.mall.vo.*;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    @Autowired(required = false) private MallProductCache productCache;
    @Autowired(required = false) private com.ruoyi.system.service.ISysConfigService configService;

    /** 售后窗口配置键（小时） */
    private static final String AFTER_SALE_CONFIG_KEY = "after.sales.processing.time";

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
        List<MallOrderItem> orderItems = itemMapper.selectItemsByOrderId(o.getOrderId());
        // 快照兜底：明细表 product_name/price 可能为空（下单快照未落库的历史脏数据），
        // 主图又不在明细表，故统一按 productId 实时投影补全，保证列表/详情能正常展示。
        // 优先走商品缓存批量接口，避免逐条查库产生 N+1；无 Spring/缓存 Bean 时回退逐条查询。
        if (productCache != null)
        {
            Set<Long> ids = new LinkedHashSet<>();
            for (MallOrderItem i : orderItems)
            {
                if (i.getProductId() != null) ids.add(i.getProductId());
            }
            Map<Long, ProductBaseVO> productMap = ids.isEmpty() ? null : productCache.getBaseBatch(ids);
            for (MallOrderItem i : orderItems)
            {
                OrderVO.ItemVO iv = new OrderVO.ItemVO();
                iv.setProductId(i.getProductId());
                iv.setProductName(i.getProductName());
                iv.setPrice(i.getPrice());
                iv.setQuantity(i.getQuantity());
                ProductBaseVO p = productMap == null ? null : productMap.get(i.getProductId());
                if (p != null)
                {
                    if (iv.getProductName() == null || iv.getProductName().trim().isEmpty())
                    {
                        iv.setProductName(p.getProductName());
                    }
                    if (iv.getPrice() == null || iv.getPrice().compareTo(java.math.BigDecimal.ZERO) == 0)
                    {
                        iv.setPrice(p.getPrice());
                    }
                    iv.setImage(p.getImage());
                }
                items.add(iv);
            }
        }
        else
        {
            for (MallOrderItem i : orderItems)
            {
                OrderVO.ItemVO iv = new OrderVO.ItemVO();
                iv.setProductId(i.getProductId());
                iv.setProductName(i.getProductName());
                iv.setPrice(i.getPrice());
                iv.setQuantity(i.getQuantity());
                MallProduct p = productMapper.selectProductById(i.getProductId());
                if (p != null)
                {
                    if (iv.getProductName() == null || iv.getProductName().trim().isEmpty())
                    {
                        iv.setProductName(p.getProductName());
                    }
                    if (iv.getPrice() == null || iv.getPrice().compareTo(java.math.BigDecimal.ZERO) == 0)
                    {
                        iv.setPrice(p.getPrice());
                    }
                    iv.setImage(p.getImage());
                }
                items.add(iv);
            }
        }
        vo.setItems(items);
        // B5 窗口下发：时长读系统参数（默认1兜底），可申请=已完成且窗口内且无未删除售后单
        double hours = windowHours();
        vo.setAfterSaleWindowHours(hours);
        boolean eligible = false;
        if (MallStatusEnum.Order.COMPLETED.equals(o.getStatus()) && o.getReceiveTime() != null)
        {
            long elapsedSec = (System.currentTimeMillis() - o.getReceiveTime().getTime()) / 1000L;
            boolean withinWindow = elapsedSec < (long) (hours * 3600L);
            boolean noAftersale = aftersaleMapper.selectByOrderId(o.getOrderId()).isEmpty();
            eligible = withinWindow && noAftersale;
        }
        vo.setAfterSaleEligible(eligible);
        return vo;
    }

    private double windowHours()
    {
        String v = null;
        if (configService != null)
        {
            try
            {
                v = configService.selectConfigByKey(AFTER_SALE_CONFIG_KEY);
            }
            catch (Exception ignored)
            {
                // 参数读取失败走默认1小时
            }
        }
        double hours = NumberUtils.toDouble(v, 1.0);
        return hours <= 0 ? 1.0 : hours;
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
        vo.setType(a.getType());
        vo.setRefundAmount(a.getRefundAmount());
        vo.setRefundStatus(a.getRefundStatus());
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
