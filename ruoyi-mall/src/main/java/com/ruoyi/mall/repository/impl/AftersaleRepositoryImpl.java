package com.ruoyi.mall.repository.impl;

import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.domain.MallAftersale;
import com.ruoyi.mall.domain.MallOrder;
import com.ruoyi.mall.mapper.MallAftersaleMapper;
import com.ruoyi.mall.mapper.MallOrderItemMapper;
import com.ruoyi.mall.mapper.MallOrderMapper;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.AftersaleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * 售后仓储生产实现（MyBatis + Redis ZSet）。
 */
@Repository
public class AftersaleRepositoryImpl implements AftersaleRepository
{
    private static final String AFTERSALE_SEQ_KEY = "mall:aftersale:seq";

    @Autowired
    private MallAftersaleMapper aftersaleMapper;

    @Autowired
    private MallOrderMapper orderMapper;

    @Autowired
    private MallOrderItemMapper itemMapper;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public TestEnv.Aftersale getAftersale(long aftersaleId)
    {
        return toCarrier(aftersaleMapper.selectAftersaleById(aftersaleId));
    }

    @Override
    public List<TestEnv.Aftersale> selectByOrderId(long orderId)
    {
        List<TestEnv.Aftersale> result = new ArrayList<>();
        for (MallAftersale e : aftersaleMapper.selectByOrderId(orderId))
        {
            result.add(toCarrier(e));
        }
        return result;
    }

    @Override
    public void saveAftersale(TestEnv.Aftersale aftersale)
    {
        if (aftersale == null) return;
        MallAftersale entity = aftersale.aftersaleId > 0
                ? aftersaleMapper.selectAftersaleById(aftersale.aftersaleId) : null;
        if (entity == null)
        {
            entity = new MallAftersale();
            entity.setAftersaleId(aftersale.aftersaleId);
            entity.setAftersaleNo("A" + aftersale.aftersaleId);
            entity.setType("RETURN_REFUND");
            entity.setRefundStatus("0");
        }
        entity.setOrderId(aftersale.orderId);
        entity.setMemberId(aftersale.memberId);
        if (aftersale.reason != null) entity.setReason(aftersale.reason);
        if (aftersale.type != null) entity.setType(aftersale.type);
        entity.setRefundAmount(aftersale.refundAmount == null ? null : new java.math.BigDecimal(aftersale.refundAmount));
        if (aftersale.refundStatus != null) entity.setRefundStatus(aftersale.refundStatus);
        if (aftersale.status != null) entity.setStatus(aftersale.status);
        if (aftersale.delFlag != null) entity.setDelFlag(aftersale.delFlag);
        entity.setUpdateTime(new java.util.Date());
        if (entity.getCreateTime() == null && aftersaleMapper.selectAftersaleById(aftersale.aftersaleId) == null)
        {
            aftersaleMapper.insertAftersale(entity);
        }
        else
        {
            aftersaleMapper.updateAftersale(entity);
        }
    }

    @Override
    public long nextAftersaleId()
    {
        // 用 StringRedisTemplate：value 走 StringRedisSerializer，存的是纯数字，
        // 避免 FastJson 序列化 long 时写入 "2L" 导致 INCRBY 报 not an integer
        Long n = stringRedisTemplate.opsForValue().increment(AFTERSALE_SEQ_KEY);
        if (n != null && n == 1L)
        {
            // 首次自增（key 不存在）时按 DB 最大值播种，避免与历史数据冲突
            Long max = aftersaleMapper.selectMaxAftersaleId();
            long seed = (max == null ? 0L : max) + 1L;
            stringRedisTemplate.opsForValue().set(AFTERSALE_SEQ_KEY, String.valueOf(seed));
            return seed;
        }
        return n == null ? System.currentTimeMillis() : n;
    }

    @Override
    public TestEnv.Order getOrder(long orderId)
    {
        MallOrder o = orderMapper.selectOrderById(orderId);
        if (o == null) return null;
        return MallAssembler.toOrder(o, itemMapper.selectItemsByOrderId(orderId));
    }

    @Override
    public void saveOrder(TestEnv.Order order)
    {
        if (order == null) return;
        MallOrder entity = orderMapper.selectOrderById(order.orderId);
        if (entity == null) return;
        entity.setStatus(order.status);
        entity.setReceiveTime(MallAssembler.parse(order.receiveTime));
        entity.setUpdateBy("mall");
        orderMapper.updateOrder(entity);
    }

    @Override
    public void zremAutoReceive(long orderId)
    {
        RedisTemplate rt = redisCache.redisTemplate;
        rt.opsForZSet().remove(MallConstants.AUTO_RECEIVE_ZSET, String.valueOf(orderId));
    }

    private TestEnv.Aftersale toCarrier(MallAftersale e)
    {
        if (e == null) return null;
        TestEnv.Aftersale a = new TestEnv.Aftersale(
                e.getAftersaleId() == null ? 0L : e.getAftersaleId(),
                e.getOrderId() == null ? 0L : e.getOrderId(),
                e.getMemberId() == null ? 0L : e.getMemberId(),
                e.getReason());
        a.status = e.getStatus();
        a.type = e.getType() == null ? "RETURN_REFUND" : e.getType();
        a.refundAmount = e.getRefundAmount() == null ? null : e.getRefundAmount().toPlainString();
        a.refundStatus = e.getRefundStatus() == null ? "0" : e.getRefundStatus();
        a.delFlag = e.getDelFlag() == null ? "0" : e.getDelFlag();
        return a;
    }
}
