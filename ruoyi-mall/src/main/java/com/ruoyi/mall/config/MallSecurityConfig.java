package com.ruoyi.mall.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * 用户端独立安全链：仅匹配 /mall/app/**，@Order(1) 优先于管理端主链。
 * 匿名端点放行，其余需 member token（由 MallMemberTokenFilter 注入身份）。
 * 管理端 /mall/admin/** 及既有 sys_user 鉴权语义完全不变，由 framework 主链处理。
 */
@Configuration
public class MallSecurityConfig {

    @Bean
    public MallMemberTokenFilter mallMemberTokenFilter() {
        return new MallMemberTokenFilter();
    }

    @Bean
    @Order(1)
    protected SecurityFilterChain mallAppFilterChain(HttpSecurity http) throws Exception {
        return http
            .securityMatcher("/mall/app/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(requests -> requests
                // 匿名可访问：注册/登录、商品浏览
                .requestMatchers(
                    "/mall/app/member/register",
                    "/mall/app/member/login",
                    "/mall/app/catalog/**"
                ).permitAll()
                // 其余用户端接口需会员令牌
                .anyRequest().authenticated()
            )
            .addFilterBefore(mallMemberTokenFilter(), UsernamePasswordAuthenticationFilter.class)
            .build();
    }
}
