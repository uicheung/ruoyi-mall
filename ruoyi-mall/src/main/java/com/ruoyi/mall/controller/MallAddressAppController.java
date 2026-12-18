package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.mall.common.MallMemberContext;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.service.MallAddressService;
import com.ruoyi.mall.vo.AddressVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户端收货地址管理（B-1 唯一权威契约）。
 *
 * <p>身份一律取 MallMemberContext.currentMemberId()，不接收前端传的 memberId。</p>
 */
@RestController
@RequestMapping("/mall/app/address")
public class MallAddressAppController extends BaseController
{
    @Autowired
    private MallAddressService addressService;

    /** 列表：默认优先、create_time DESC、address_id DESC；空列表返回 [] */
    @GetMapping("/list")
    public AjaxResult list()
    {
        List<AddressVO> list = addressService.list(MallMemberContext.currentMemberId());
        return AjaxResult.success(list);
    }

    /** 详情：非本人/不存在/已删统一「地址不存在或无权访问」 */
    @GetMapping("/{id}")
    public AddressVO detail(@PathVariable Long id)
    {
        return addressService.detail(id, MallMemberContext.currentMemberId());
    }

    /** 新增：返回 addressId */
    @PostMapping
    public AjaxResult create(@RequestBody Map<String, Object> body)
    {
        TestEnv.AddressCreateBody req = new TestEnv.AddressCreateBody();
        req.receiverName = str(body, "receiverName");
        req.receiverPhone = str(body, "receiverPhone");
        req.receiverAddress = str(body, "receiverAddress");
        req.isDefault = bool(body.get("isDefault"));
        long id = addressService.create(req, MallMemberContext.currentMemberId());
        Map<String, Object> data = new HashMap<>();
        data.put("addressId", id);
        return AjaxResult.success(data);
    }

    /** 编辑（B-1：PUT /mall/app/address/{id}，path 带 id） */
    @PutMapping("/{id}")
    public AjaxResult update(@PathVariable Long id, @RequestBody Map<String, Object> body)
    {
        TestEnv.AddressUpdateBody req = new TestEnv.AddressUpdateBody();
        req.receiverName = str(body, "receiverName");
        req.receiverPhone = str(body, "receiverPhone");
        req.receiverAddress = str(body, "receiverAddress");
        req.isDefault = bool(body.get("isDefault"));
        addressService.update(id, req, MallMemberContext.currentMemberId());
        return AjaxResult.success();
    }

    /** 删除（删默认自动补位） */
    @DeleteMapping("/{id}")
    public AjaxResult delete(@PathVariable Long id)
    {
        addressService.delete(id, MallMemberContext.currentMemberId());
        return AjaxResult.success();
    }

    /** 设为默认（B-1：POST /mall/app/address/{id}/default，幂等） */
    @PostMapping("/{id}/default")
    public AjaxResult setDefault(@PathVariable Long id)
    {
        addressService.setDefault(id, MallMemberContext.currentMemberId());
        return AjaxResult.success();
    }

    private String str(Map<String, Object> body, String key)
    {
        Object v = body == null ? null : body.get(key);
        return v == null ? "" : v.toString();
    }

    private Boolean bool(Object v)
    {
        if (v == null) return null;
        if (v instanceof Boolean) return (Boolean) v;
        return Boolean.valueOf(v.toString());
    }
}
