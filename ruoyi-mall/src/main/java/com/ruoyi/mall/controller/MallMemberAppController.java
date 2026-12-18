package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.common.MallMemberContext;
import com.ruoyi.mall.config.MallMemberTokenService;
import com.ruoyi.mall.service.MallMemberAuthService;
import com.ruoyi.mall.service.MallReadService;
import com.ruoyi.mall.vo.MemberVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 用户端会员（注册/登录匿名，退出/资料需会员令牌）。
 */
@RestController
@RequestMapping("/mall/app/member")
public class MallMemberAppController extends BaseController
{
    @Autowired
    private MallMemberAuthService authService;

    @Autowired
    private MallReadService readService;

    @Autowired
    private MallMemberTokenService tokenService;

    @PostMapping("/register")
    public AjaxResult register(@RequestBody Map<String, String> body)
    {
        long id = authService.register(val(body, "phone"), val(body, "password"), val(body, "nickName"));
        return AjaxResult.success(id);
    }

    @PostMapping("/login")
    public AjaxResult login(@RequestBody Map<String, String> body)
    {
        return AjaxResult.success(authService.login(val(body, "phone"), val(body, "password")));
    }

    @PostMapping("/logout")
    public AjaxResult logout(@RequestHeader(value = "Authorization", required = false) String authorization)
    {
        if (authorization != null && authorization.startsWith("Bearer "))
        {
            tokenService.remove(authorization.substring(7).trim());
        }
        return AjaxResult.success();
    }

    @GetMapping("/profile")
    public AjaxResult profile()
    {
        long memberId = MallMemberContext.currentMemberId();
        return AjaxResult.success(readService.getMember(memberId, memberId));
    }

    private String val(Map<String, String> body, String key)
    {
        return body == null ? null : body.get(key);
    }
}
