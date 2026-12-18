package com.ruoyi.mall.config;

import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.mall.common.MallConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * 用户端会员令牌过滤器：仅处理 /mall/app/**，解析 Authorization: Bearer mall:&lt;uuid&gt;，
 * 校验通过后将 memberId 注入 SecurityContext（principal=memberId，含 ROLE_MEMBER）。
 * 与管理端 JwtAuthenticationTokenFilter 互不识别，保证两套鉴权隔离。
 */
public class MallMemberTokenFilter extends OncePerRequestFilter {

    @Autowired
    private MallMemberTokenService tokenService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // 仅处理用户端路径
        return !request.getRequestURI().startsWith("/mall/app/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7).trim();
            Long memberId = tokenService.verify(token);
            if (memberId != null) {
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                memberId, null,
                                Collections.singletonList(() -> "ROLE_MEMBER"));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        chain.doFilter(request, response);
    }
}
