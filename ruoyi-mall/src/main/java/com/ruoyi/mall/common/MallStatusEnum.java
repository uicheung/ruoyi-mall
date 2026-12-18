package com.ruoyi.mall.common;

/**
 * H5 商城状态字典（与 design/backend.md §3.7 完全一致）。
 */
public final class MallStatusEnum
{
    private MallStatusEnum()
    {
    }

    /** 订单状态：0待支付 1待发货 2待收货 3已完成 4售后退货中 5已退货 6已取消/支付失败 */
    public static final class Order
    {
        private Order()
        {
        }

        public static final String UNPAID = "0";
        public static final String TO_DELIVER = "1";
        public static final String TO_RECEIVE = "2";
        public static final String COMPLETED = "3";
        public static final String RETURNING = "4";
        public static final String RETURNED = "5";
        public static final String CANCELLED = "6";
    }

    /** 售后状态：0待审核 1同意 2不同意 */
    public static final class Aftersale
    {
        private Aftersale()
        {
        }

        public static final String PENDING = "0";
        public static final String APPROVED = "1";
        public static final String REJECTED = "2";
    }

    /** 商品状态：0上架 1下架 */
    public static final class Product
    {
        private Product()
        {
        }

        public static final String ON_SALE = "0";
        public static final String OFF_SALE = "1";
    }
}
