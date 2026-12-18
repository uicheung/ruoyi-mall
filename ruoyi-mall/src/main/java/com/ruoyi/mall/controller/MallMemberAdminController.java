package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.mall.service.MallReadService;
import com.ruoyi.mall.vo.MemberVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端会员只读查询（仅 mall_member，不含 sys_user）。
 */
@RestController
@RequestMapping("/mall/admin/member")
public class MallMemberAdminController extends BaseController
{
    @Autowired
    private MallReadService readService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('mall:member:list')")
    public TableDataInfo list(@RequestParam(required = false) String phone,
                              @RequestParam(required = false) String status)
    {
        startPage();
        return getDataTable(readService.listMembers(phone, status));
    }

    @GetMapping("/{memberId}")
    @PreAuthorize("@ss.hasPermi('mall:member:list')")
    public MemberVO get(@PathVariable Long memberId)
    {
        return readService.getMember(memberId, null);
    }
}
