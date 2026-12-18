package com.ruoyi.mall.repository.impl;

import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.domain.MallOrder;
import com.ruoyi.mall.domain.MallOrderItem;
import com.ruoyi.mall.mapper.MallOrderItemMapper;
import com.ruoyi.mall.mapper.MallOrderMapper;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 订单仓储生产实现（MyBatis + Redis ZSet）。
 * 订单状态/时间落库到 mall_order；明细落 mall_order_item；自动收货延迟队列走 Redis ZSet。
 */
@Repository
public class OrderRepositoryImpl implements OrderRepository
{
    private static final String ORDER_SEQ_KEY = "mall:order:seq";

    @Autowired
    private MallOrderMapper orderMapper;

    @Autowired
    private MallOrderItemMapper itemMapper;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public TestEnv.Order get(long orderId)
    {
        MallOrder order = orderMapper.selectOrderById(orderId);
        if (order == null) return null;
        return MallAssembler.toOrder(order, itemMapper.selectItemsByOrderId(orderId));
    }

    @Override
    public void save(TestEnv.Order order)
    {
        if (order == null) return;
        MallOrder entity = orderMapper.selectOrderById(order.orderId);
        boolean isNew = entity == null;
        if (isNew)
        {
            entity = new MallOrder();
            entity.setOrderId(order.orderId);
            entity.setOrderNo(buildOrderNo(order.orderId));
            entity.setCreateBy("mall");
        }
        entity.setMemberId(order.memberId);
        entity.setStatus(order.status);
        entity.setPayTime(MallAssembler.parse(order.payTime));
        entity.setDeliverTime(MallAssembler.parse(order.deliverTime));
        entity.setReceiveTime(MallAssembler.parse(order.receiveTime));
        if (order.receiverName != null) entity.setReceiverName(order.receiverName);
        if (order.receiverPhone != null) entity.setReceiverPhone(order.receiverPhone);
        if (order.receiverAddress != null) entity.setReceiverAddress(order.receiverAddress);
        if (order.totalAmount != null) entity.setTotalAmount(new BigDecimal(order.totalAmount));
        if (order.payAmount != null) entity.setPayAmount(new BigDecimal(order.payAmount));
        if (entity.getTotalAmount() == null) entity.setTotalAmount(BigDecimal.ZERO);
        if (entity.getPayAmount() == null) entity.setPayAmount(BigDecimal.ZERO);
        if (isNew)
        {
            if (entity.getReceiverName() == null) entity.setReceiverName("");
            if (entity.getReceiverPhone() == null) entity.setReceiverPhone("");
            if (entity.getReceiverAddress() == null) entity.setReceiverAddress("");
        }
        entity.setUpdateBy("mall");

        if (isNew)
        {
            orderMapper.insertOrder(entity);
        }
        else
        {
            orderMapper.updateOrder(entity);
        }

        // 明细：save 时同步落库（createOrder 的明细来自调用方已写入 item 列表）
        if (order.items != null && !order.items.isEmpty())
        {
            itemMapper.deleteItemsByOrderId(order.orderId);
            for (TestEnv.OrderItem item : order.items)
            {
                MallOrderItem e = new MallOrderItem();
                e.setOrderId(order.orderId);
                e.setProductId(item.productId);
                // 设计 §3.3：仅非 null 才写；但 mall_order_item.price 为 NOT NULL 且 DDL 无默认值，
                // 不写/写 null 会导致 insert 失败，故 null 时保留 BigDecimal.ZERO 兜底（非 null 写入无问题）。
                e.setPrice(item.price == null ? BigDecimal.ZERO : new BigDecimal(item.price));
                e.setQuantity(item.quantity);
                // 设计 §3.3：仅非 null 才写；product_name 列允许 null，null 时不主动写空串。
                if (item.productName != null) e.setProductName(item.productName);
                itemMapper.insertItem(e);
            }
        }
    }

    @Override
    public long nextOrderId()
    {
        // 用 StringRedisTemplate：value 走 StringRedisSerializer，存的是纯数字，
        // 避免 FastJson 序列化 long 时写入 "2L" 导致 INCRBY 报 not an integer
        Long n = stringRedisTemplate.opsForValue().increment(ORDER_SEQ_KEY);
        if (n != null && n == 1L)
        {
            // 首次自增（key 不存在）时按 DB 最大值播种，避免与历史数据冲突
            Long max = orderMapper.selectMaxOrderId();
            long seed = (max == null ? 0L : max) + 1L;
            stringRedisTemplate.opsForValue().set(ORDER_SEQ_KEY, String.valueOf(seed));
            return seed;
        }
        return n == null ? System.currentTimeMillis() : n;
    }

    @Override
    public Set<String> findDueOrderIds(String zset, long now)
    {
        RedisTemplate rt = redisCache.redisTemplate;
        Set<Object> due = rt.opsForZSet().rangeByScore(zset, 0, now);
        if (due == null) return java.util.Collections.emptySet();
        return due.stream().map(String::valueOf).collect(Collectors.toSet());
    }

    @Override
    public int completeIfToReceive(long orderId, String receiveTime, String zset)
    {
        return orderMapper.completeIfToReceive(orderId, MallAssembler.parse(receiveTime),
                MallStatusEnum.Order.TO_RECEIVE, MallStatusEnum.Order.COMPLETED);
    }

    @Override
    public void zremAutoReceive(String zset, long orderId)
    {
        RedisTemplate rt = redisCache.redisTemplate;
        rt.opsForZSet().remove(zset, String.valueOf(orderId));
    }

    @Override
    public void zaddAutoReceive(long orderId, long expireEpochSec)
    {
        RedisTemplate rt = redisCache.redisTemplate;
        rt.opsForZSet().add(zset(), String.valueOf(orderId), expireEpochSec);
    }

    private String zset()
    {
        return MallConstants.AUTO_RECEIVE_ZSET;
    }

    private String buildOrderNo(long orderId)
    {
        return "M" + orderId + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
    }
}
