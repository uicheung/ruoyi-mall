package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.mall.inventory.MallStockService;
import com.ruoyi.mall.service.MallReadService;
import com.ruoyi.mall.vo.StockLogVO;
import com.ruoyi.mall.vo.StockVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端库存：列表、详情、手工调整、流水。
 */
@RestController
@RequestMapping("/mall/admin/inventory")
public class MallInventoryController extends BaseController
{
    @Autowired
    private MallStockService stockService;

    @Autowired
    private MallReadService readService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('mall:stock:list')")
    public TableDataInfo list(@RequestParam(required = false) Long productId)
    {
        startPage();
        return getDataTable(readService.listStock(productId));
    }

    @GetMapping("/{productId}")
    @PreAuthorize("@ss.hasPermi('mall:stock:list')")
    public StockVO get(@PathVariable Long productId)
    {
        return readService.getStock(productId);
    }

    @PutMapping("/{productId}/adjust")
    @PreAuthorize("@ss.hasPermi('mall:stock:adjust')")
    public AjaxResult adjust(@PathVariable Long productId, @RequestBody Map<String, Object> body)
    {
        int target = body.get("quantity") instanceof Number
                ? ((Number) body.get("quantity")).intValue() : Integer.parseInt(String.valueOf(body.get("quantity")));
        if (target < 0) return AjaxResult.error("调整后库存不能小于 0");
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        stockService.adjust(productId, target, remark);
        return AjaxResult.success(readService.getStock(productId));
    }

    @GetMapping("/logs")
    @PreAuthorize("@ss.hasPermi('mall:stock:list')")
    public TableDataInfo logs(@RequestParam(required = false) Long productId)
    {
        startPage();
        return getDataTable(readService.listStockLogs(productId));
    }
}
