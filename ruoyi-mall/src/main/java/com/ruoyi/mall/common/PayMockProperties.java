package com.ruoyi.mall.common;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 商城配置属性：application.yml 中 mall.* 段。
 */
@Component
@ConfigurationProperties(prefix = "mall")
public class PayMockProperties
{
    /** 模拟支付默认开关（启动初始化 Redis 用） */
    private Pay pay = new Pay();

    /** 订单自动收货配置 */
    private Order order = new Order();

    public static class Pay
    {
        /** 默认 SUCCESS */
        private String mockDefault = MallConstants.PAY_SUCCESS;

        public String getMockDefault()
        {
            return mockDefault;
        }

        public void setMockDefault(String mockDefault)
        {
            this.mockDefault = mockDefault;
        }
    }

    public static class Order
    {
        /** 发货后自动收货窗口（秒） */
        private long autoReceiveSeconds = 3600L;

        /** 调度间隔（毫秒） */
        private long autoReceiveFixedDelay = 60000L;

        public long getAutoReceiveSeconds()
        {
            return autoReceiveSeconds;
        }

        public void setAutoReceiveSeconds(long autoReceiveSeconds)
        {
            this.autoReceiveSeconds = autoReceiveSeconds;
        }

        public long getAutoReceiveFixedDelay()
        {
            return autoReceiveFixedDelay;
        }

        public void setAutoReceiveFixedDelay(long autoReceiveFixedDelay)
        {
            this.autoReceiveFixedDelay = autoReceiveFixedDelay;
        }
    }

    public Pay getPay()
    {
        return pay;
    }

    public void setPay(Pay pay)
    {
        this.pay = pay;
    }

    public Order getOrder()
    {
        return order;
    }

    public void setOrder(Order order)
    {
        this.order = order;
    }
}
