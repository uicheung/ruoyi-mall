package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.repository.PaySwitchRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 模拟支付开关（管理端全局，BE-11）：GET/PUT /mall/admin/pay/mock-switch。
 * 读写 Redis mall:pay:mock:switch；用户端 mode 仅覆盖本次支付，不写此开关。
 */
@RestController
@RequestMapping("/mall/admin/pay")
public class MallPaySwitchController extends BaseController
{
    @Autowired
    private PaySwitchRepository paySwitchRepository;

    @GetMapping("/mock-switch")
    @PreAuthorize("@ss.hasPermi('mall:pay:switch')")
    public AjaxResult getSwitch()
    {
        Map<String, Object> data = new HashMap<>();
        data.put("mode", paySwitchRepository.getGlobal());
        return AjaxResult.success(data);
    }

    @PutMapping("/mock-switch")
    @PreAuthorize("@ss.hasPermi('mall:pay:switch')")
    public AjaxResult setSwitch(@RequestBody Map<String, String> body)
    {
        String mode = body == null ? null : body.get("mode");
        if (!MallConstants.PAY_SUCCESS.equals(mode) && !MallConstants.PAY_FAIL.equals(mode))
        {
            return AjaxResult.error("mode 只能为 SUCCESS 或 FAIL");
        }
        paySwitchRepository.setGlobal(mode);
        Map<String, Object> data = new HashMap<>();
        data.put("mode", mode);
        return AjaxResult.success(data);
    }
}
