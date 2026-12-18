package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.mall.catalog.MallCatalogService;
import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.common.MallMemberContext;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.domain.MallOrder;
import com.ruoyi.mall.domain.MallProduct;
import com.ruoyi.mall.order.MallOrderService;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.service.MallReadService;
import com.ruoyi.mall.vo.OrderVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户端订单：创建（不扣库）、模拟支付（mode 覆盖）、列表/详情、手动确认收货。
 */
@RestController
@RequestMapping("/mall/app/order")
public class MallOrderAppController extends BaseController
{
    @Autowired
    private MallOrderService orderService;

    @Autowired
    private MallCatalogService catalogService;

    @Autowired
    private MallReadService readService;

    @PostMapping
    public AjaxResult create(@RequestBody Map<String, Object> body)
    {
        long memberId = MallMemberContext.currentMemberId();
        TestEnv.OrderCreateBody createBody = new TestEnv.OrderCreateBody();
        // addressId 优先：>0 时不采信前端三字段（防篡改），收货信息由 Service 按 id+memberId 查库权威获取
        createBody.addressId = num(body.get("addressId"));
        createBody.receiverName = str(body, "receiverName");
        createBody.receiverPhone = str(body, "receiverPhone");
        createBody.receiverAddress = str(body, "receiverAddress");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        if (items == null || items.isEmpty()) throw new MallException("订单明细不能为空");
        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> row : items)
        {
            long productId = num(row.get("productId"));
            int qty = (int) num(row.get("quantity"));
            if (qty <= 0) throw new MallException("商品数量必须大于 0");
            MallProduct product = catalogService.getProduct(productId);
            if (product == null || !MallStatusEnum.Product.ON_SALE.equals(product.getStatus()))
            {
                throw new MallException("商品已下架，无法下单");
            }
            BigDecimal price = product.getPrice() == null ? BigDecimal.ZERO : product.getPrice();
            total = total.add(price.multiply(BigDecimal.valueOf(qty)));
            TestEnv.OrderItem item = new TestEnv.OrderItem(productId, qty);
            item.productName = product.getProductName();
            item.price = price.toPlainString();
            createBody.items.add(item);
        }
        createBody.totalAmount = total.toPlainString();
        createBody.payAmount = total.toPlainString();

        long orderId = orderService.createOrder(createBody, memberId);
        MallOrder o = readService.requireOwnOrder(orderId, memberId);
        Map<String, Object> data = new HashMap<>();
        data.put("orderId", orderId);
        data.put("orderNo", o.getOrderNo());
        data.put("status", o.getStatus());
        data.put("totalAmount", o.getTotalAmount());
        return AjaxResult.success(data);
    }

    @PostMapping("/{orderId}/pay")
    public AjaxResult pay(@PathVariable Long orderId, @RequestBody(required = false) Map<String, String> body)
    {
        long memberId = MallMemberContext.currentMemberId();
        // 归属校验：non-本人订单返回业务错误
        readService.requireOwnOrder(orderId, memberId);
        String mode = body == null ? null : body.get("mode");
        TestEnv.PayResult result = orderService.pay(orderId, memberId, mode);
        Map<String, Object> data = new HashMap<>();
        data.put("success", result.success);
        data.put("status", result.status);
        data.put("msg", result.msg);
        return AjaxResult.success(data);
    }

    @GetMapping("/list")
    public TableDataInfo list(@RequestParam(required = false) String status)
    {
        startPage();
        return getDataTable(readService.listOrders(MallMemberContext.currentMemberId(), status));
    }

    @GetMapping("/{orderId}")
    public OrderVO detail(@PathVariable Long orderId)
    {
        return readService.getOrder(orderId, MallMemberContext.currentMemberId());
    }

    @PostMapping("/{orderId}/confirm-receive")
    public AjaxResult confirmReceive(@PathVariable Long orderId)
    {
        orderService.confirmReceive(orderId, MallMemberContext.currentMemberId());
        return AjaxResult.success();
    }

    private String str(Map<String, Object> body, String key)
    {
        Object v = body == null ? null : body.get(key);
        return v == null ? "" : v.toString();
    }

    private long num(Object v)
    {
        if (v instanceof Number) return ((Number) v).longValue();
        return v == null ? 0L : Long.parseLong(v.toString());
    }
}
