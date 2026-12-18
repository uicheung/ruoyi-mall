package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.mall.aftersale.MallAftersaleService;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.domain.MallAftersale;
import com.ruoyi.mall.mapper.MallAftersaleMapper;
import com.ruoyi.mall.service.MallReadService;
import com.ruoyi.mall.vo.AftersaleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 管理端售后：列表、详情、同意（回退库存）、不同意。
 */
@RestController
@RequestMapping("/mall/admin/aftersale")
public class MallAftersaleAdminController extends BaseController
{
    @Autowired
    private MallAftersaleService aftersaleService;

    @Autowired
    private MallReadService readService;

    @Autowired
    private MallAftersaleMapper aftersaleMapper;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('mall:aftersale:list')")
    public TableDataInfo list(@RequestParam(required = false) String status)
    {
        startPage();
        return getDataTable(readService.listAftersales(status, null));
    }

    @GetMapping("/{aftersaleId}")
    @PreAuthorize("@ss.hasPermi('mall:aftersale:list')")
    public AftersaleVO get(@PathVariable Long aftersaleId)
    {
        return readService.getAftersale(aftersaleId, null);
    }

    @PostMapping("/{aftersaleId}/approve")
    @PreAuthorize("@ss.hasPermi('mall:aftersale:audit')")
    public AjaxResult approve(@PathVariable Long aftersaleId)
    {
        aftersaleService.audit(aftersaleId, true);
        recordAudit(aftersaleId);
        Map<String, Object> data = new HashMap<>();
        data.put("status", MallStatusEnum.Aftersale.APPROVED);
        data.put("msg", "已同意退货，库存已回退");
        return AjaxResult.success(data);
    }

    @PostMapping("/{aftersaleId}/reject")
    @PreAuthorize("@ss.hasPermi('mall:aftersale:audit')")
    public AjaxResult reject(@PathVariable Long aftersaleId)
    {
        aftersaleService.audit(aftersaleId, false);
        recordAudit(aftersaleId);
        Map<String, Object> data = new HashMap<>();
        data.put("status", MallStatusEnum.Aftersale.REJECTED);
        data.put("msg", "已不同意退货");
        return AjaxResult.success(data);
    }

    private void recordAudit(Long aftersaleId)
    {
        MallAftersale a = aftersaleMapper.selectAftersaleById(aftersaleId);
        if (a == null) return;
        a.setAuditBy(SecurityUtils.getUsername());
        a.setAuditTime(new Date());
        aftersaleMapper.updateAftersale(a);
    }
}
