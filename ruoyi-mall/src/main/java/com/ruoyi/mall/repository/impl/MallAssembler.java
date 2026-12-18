package com.ruoyi.mall.repository.impl;

import com.ruoyi.mall.domain.MallOrder;
import com.ruoyi.mall.domain.MallOrderItem;
import com.ruoyi.mall.redtest.TestEnv;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * DO 与领域载体（TestEnv.*）之间的转换。
 * 仓储接口以 TestEnv 对象为载体，生产实现落库时用 DO，故需双向转换。
 */
final class MallAssembler
{
    private static final DateTimeFormatter DTF =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private MallAssembler()
    {
    }

    static TestEnv.Order toOrder(MallOrder o, List<MallOrderItem> items)
    {
        if (o == null) return null;
        TestEnv.Order order = new TestEnv.Order(o.getOrderId(), o.getMemberId(), o.getStatus());
        order.payTime = fmt(o.getPayTime());
        order.deliverTime = fmt(o.getDeliverTime());
        order.receiveTime = fmt(o.getReceiveTime());
        if (items != null)
        {
            for (MallOrderItem item : items)
            {
                TestEnv.OrderItem oi = new TestEnv.OrderItem(item.getProductId(), item.getQuantity());
                oi.productName = item.getProductName();
                oi.price = item.getPrice() == null ? null : item.getPrice().toPlainString();
                order.items.add(oi);
            }
        }
        return order;
    }

    static String fmt(Date date)
    {
        if (date == null) return null;
        return DTF.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(date.getTime()), ZoneId.systemDefault()));
    }

    static Date parse(String text)
    {
        if (text == null || text.trim().isEmpty()) return null;
        try
        {
            return Date.from(LocalDateTime.parse(text, DTF).atZone(ZoneId.systemDefault()).toInstant());
        }
        catch (Exception ex)
        {
            return null;
        }
    }

    static BigDecimal decimal(String amount)
    {
        return amount == null ? BigDecimal.ZERO : new BigDecimal(amount);
    }
}
