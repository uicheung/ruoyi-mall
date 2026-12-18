package com.ruoyi.mall.common;

/**
 * H5 商城常量：Redis Key、状态值、库存流水类型。
 */
public final class MallConstants
{
    private MallConstants()
    {
    }

    /** 缓存 key 前缀（与管理端隔离） */
    public static final String KEY_PREFIX = "mall:";

    /** 全局模拟支付开关（Redis String，值 SUCCESS/FAIL） */
    public static final String PAY_SWITCH_KEY = "mall:pay:mock:switch";

    /** 自动收货延迟队列（Redis ZSet，score=deliverTime+窗口，member=orderId） */
    public static final String AUTO_RECEIVE_ZSET = "mall:order:auto-receive";

    /** 会员登录态 key 前缀（30min 滑动续期） */
    public static final String MEMBER_TOKEN_KEY_PREFIX = "mall:token:";

    /** 模拟支付结果：成功 */
    public static final String PAY_SUCCESS = "SUCCESS";
    /** 模拟支付结果：失败 */
    public static final String PAY_FAIL = "FAIL";

    /** 库存流水类型：扣减 */
    public static final String STOCK_CHANGE_DEDUCT = "D";
    /** 库存流水类型：回退 */
    public static final String STOCK_CHANGE_REFUND = "R";
    /** 库存流水类型：手工调整 */
    public static final String STOCK_CHANGE_ADJUST = "M";
}
