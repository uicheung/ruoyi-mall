package com.ruoyi.mall.common;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 用户端当前会员身份：由 MallMemberTokenFilter 注入 SecurityContext（principal=memberId）。
 */
public final class MallMemberContext
{
    private MallMemberContext()
    {
    }

    public static long currentMemberId()
    {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null)
        {
            throw new MallException("未登录或登录已过期");
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof Long) return (Long) principal;
        if (principal instanceof Number) return ((Number) principal).longValue();
        throw new MallException("未登录或登录已过期");
    }
}
