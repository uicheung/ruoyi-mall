package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.mall.aftersale.MallAftersaleService;
import com.ruoyi.mall.common.MallMemberContext;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.service.MallReadService;
import com.ruoyi.mall.vo.AftersaleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户端售后：提交退货申请（必填原因）、我的申请、详情。
 */
@RestController
@RequestMapping("/mall/app/aftersale")
public class MallAftersaleAppController extends BaseController
{
    @Autowired
    private MallAftersaleService aftersaleService;

    @Autowired
    private MallReadService readService;

    @PostMapping
    public AjaxResult create(@RequestBody Map<String, Object> body)
    {
        long memberId = MallMemberContext.currentMemberId();
        long orderId = body.get("orderId") instanceof Number
                ? ((Number) body.get("orderId")).longValue() : Long.parseLong(String.valueOf(body.get("orderId")));
        String reason = body.get("reason") == null ? null : body.get("reason").toString();
        TestEnv.AftersaleCreateBody req = new TestEnv.AftersaleCreateBody(orderId, reason);
        if (body.get("type") != null) req.type = body.get("type").toString();
        if (body.get("refundAmount") != null) req.refundAmount = body.get("refundAmount").toString();
        long id = aftersaleService.applyReturn(req, memberId);
        AftersaleVO vo = readService.getAftersale(id, memberId);
        Map<String, Object> data = new HashMap<>();
        data.put("aftersaleId", vo.getAftersaleId());
        data.put("aftersaleNo", vo.getAftersaleNo());
        data.put("status", vo.getStatus());
        return AjaxResult.success(data);
    }

    @GetMapping("/my")
    public TableDataInfo my(@RequestParam(required = false) Long orderId)
    {
        startPage();
        java.util.List<AftersaleVO> list = readService.listAftersales(null, MallMemberContext.currentMemberId());
        if (orderId != null)
        {
            list = list.stream().filter(vo -> java.util.Objects.equals(vo.getOrderId(), orderId))
                        .collect(java.util.stream.Collectors.toList());
        }
        return getDataTable(list);
    }

    @GetMapping("/{aftersaleId}")
    public AftersaleVO detail(@PathVariable Long aftersaleId)
    {
        return readService.getAftersale(aftersaleId, MallMemberContext.currentMemberId());
    }
}
