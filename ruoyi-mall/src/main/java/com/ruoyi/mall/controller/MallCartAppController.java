package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.mall.cart.MallCartService;
import com.ruoyi.mall.common.MallMemberContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户端购物车（身份一律取 MallMemberContext.currentMemberId()，不接收前端 memberId）。
 */
@RestController
@RequestMapping("/mall/app/cart")
public class MallCartAppController extends BaseController
{
    @Autowired
    private MallCartService cartService;

    /** 列表：商品名/单价/主图/库存实时投影 */
    @GetMapping("/list")
    public AjaxResult list()
    {
        return AjaxResult.success(cartService.list(MallMemberContext.currentMemberId()));
    }

    /** 加购：{ productId, quantity }，同商品数量累加 */
    @PostMapping
    public AjaxResult add(@RequestBody Map<String, Object> body)
    {
        long memberId = MallMemberContext.currentMemberId();
        cartService.add(memberId, num(body.get("productId")), (int) num(body.get("quantity"), 1));
        return AjaxResult.success();
    }

    /** 合并本地购物车（登录后调用）：{ items: [{ productId, quantity }] } */
    @PostMapping("/merge")
    public AjaxResult merge(@RequestBody Map<String, Object> body)
    {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        cartService.merge(MallMemberContext.currentMemberId(), MallCartService.toQuantityMap(items));
        return AjaxResult.success();
    }

    /** 改数量：{ quantity } */
    @PutMapping("/{productId}")
    public AjaxResult updateQuantity(@PathVariable Long productId, @RequestBody Map<String, Object> body)
    {
        cartService.updateQuantity(MallMemberContext.currentMemberId(), productId,
                (int) num(body.get("quantity")));
        return AjaxResult.success();
    }

    /** 勾选/取消勾选：{ selected } */
    @PutMapping("/{productId}/selected")
    public AjaxResult updateSelected(@PathVariable Long productId, @RequestBody Map<String, Object> body)
    {
        cartService.updateSelected(MallMemberContext.currentMemberId(), productId, bool(body.get("selected")));
        return AjaxResult.success();
    }

    /** 全选/全不选：{ selected } */
    @PutMapping("/selected-all")
    public AjaxResult updateSelectedAll(@RequestBody Map<String, Object> body)
    {
        cartService.updateSelectedAll(MallMemberContext.currentMemberId(), bool(body.get("selected")));
        return AjaxResult.success();
    }

    /** 删除单条 */
    @DeleteMapping("/{productId}")
    public AjaxResult remove(@PathVariable Long productId)
    {
        cartService.remove(MallMemberContext.currentMemberId(), productId);
        return AjaxResult.success();
    }

    /** 清空已勾选条目（下单成功后调用） */
    @DeleteMapping("/selected")
    public AjaxResult clearSelected()
    {
        cartService.clearSelected(MallMemberContext.currentMemberId());
        return AjaxResult.success();
    }

    /** 清空全部 */
    @DeleteMapping
    public AjaxResult clear()
    {
        cartService.clear(MallMemberContext.currentMemberId());
        return AjaxResult.success();
    }

    private long num(Object v)
    {
        return num(v, 0L);
    }

    private long num(Object v, long def)
    {
        if (v == null) return def;
        if (v instanceof Number) return ((Number) v).longValue();
        try
        {
            return Long.parseLong(v.toString().trim());
        }
        catch (NumberFormatException e)
        {
            return def;
        }
    }

    private boolean bool(Object v)
    {
        if (v instanceof Boolean) return (Boolean) v;
        if (v == null) return false;
        String s = v.toString().trim();
        return "1".equals(s) || "true".equalsIgnoreCase(s);
    }
}
