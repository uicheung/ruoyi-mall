package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.order.MallOrderService;
import com.ruoyi.mall.service.MallReadService;
import com.ruoyi.mall.vo.OrderVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理端订单：全量筛选、详情、发货（启动 1h 自动收货计时）。
 */
@RestController
@RequestMapping("/mall/admin/order")
public class MallOrderAdminController extends BaseController
{
    @Autowired
    private MallOrderService orderService;

    @Autowired
    private MallReadService readService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('mall:order:list')")
    public TableDataInfo list(@RequestParam(required = false) String status,
                              @RequestParam(required = false) Long memberId)
    {
        startPage();
        return getDataTable(readService.listOrders(memberId, status));
    }

    @GetMapping("/{orderId}")
    @PreAuthorize("@ss.hasPermi('mall:order:list')")
    public OrderVO get(@PathVariable Long orderId)
    {
        return readService.getOrder(orderId, null);
    }

    @PostMapping("/{orderId}/deliver")
    @PreAuthorize("@ss.hasPermi('mall:order:deliver')")
    public AjaxResult deliver(@PathVariable Long orderId)
    {
        orderService.deliver(orderId);
        OrderVO vo = readService.getOrder(orderId, null);
        Map<String, Object> data = new HashMap<>();
        data.put("status", MallStatusEnum.Order.TO_RECEIVE);
        data.put("deliverTime", vo.getDeliverTime());
        return AjaxResult.success(data);
    }
}
