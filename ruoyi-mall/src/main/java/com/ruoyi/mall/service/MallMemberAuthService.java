package com.ruoyi.mall.service;

import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.config.MallMemberTokenService;
import com.ruoyi.mall.domain.MallMember;
import com.ruoyi.mall.mapper.MallMemberMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * 生产会员认证：注册用 BCrypt 写库，登录用 BCrypt 校验并签发独立 member token。
 * 与内存版 MallMemberService 隔离，保证 sys_user 不受影响。
 */
@Service
public class MallMemberAuthService
{
    @Autowired
    private MallMemberMapper memberMapper;

    @Autowired
    private MallMemberTokenService tokenService;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Transactional(rollbackFor = Exception.class)
    public long register(String phone, String password, String nickName)
    {
        if (phone == null || phone.trim().isEmpty()) throw new MallException("手机号不能为空");
        if (password == null || password.trim().isEmpty()) throw new MallException("密码不能为空");
        if (memberMapper.selectMemberByPhone(phone) != null) throw new MallException("手机号已存在");
        MallMember m = new MallMember();
        m.setPhone(phone);
        m.setPassword(passwordEncoder.encode(password));
        m.setNickName(nickName);
        m.setStatus("0");
        memberMapper.insertMember(m);
        return m.getMemberId();
    }

    public Map<String, Object> login(String phone, String password)
    {
        MallMember m = memberMapper.selectMemberByPhone(phone);
        if (m == null) throw new MallException("手机号未注册");
        if (password == null || !passwordEncoder.matches(password, m.getPassword()))
        {
            throw new MallException("密码错误");
        }
        String token = tokenService.createToken(m.getMemberId());
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("memberId", m.getMemberId());
        data.put("nickName", m.getNickName());
        return data;
    }
}
