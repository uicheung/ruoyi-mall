package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.mall.cache.MallProductCacheMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 商品详情缓存监控（管理端只读）：命中率、穿透/刷新/降级计数。
 */
@RestController
@RequestMapping("/mall/admin/cache")
public class MallProductCacheMonitorController extends BaseController
{
    @Autowired(required = false)
    private MallProductCacheMetrics metrics;

    @GetMapping("/product/snapshot")
    @PreAuthorize("@ss.hasPermi('mall:product:list')")
    public AjaxResult snapshot()
    {
        if (metrics == null)
        {
            return AjaxResult.success(new java.util.HashMap<String, Object>());
        }
        Map<String, Object> data = metrics.snapshot();
        return AjaxResult.success(data);
    }
}
