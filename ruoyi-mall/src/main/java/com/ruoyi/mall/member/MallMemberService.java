package com.ruoyi.mall.member;

import com.ruoyi.mall.common.MallConstants;
import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.MemberRepository;

import java.util.List;
import java.util.UUID;

/**
 * H5 商城会员域服务（内存版业务规则）。
 *
 * <p>会员与 sys_user 完全隔离：注册写 mall_member（内存模型），手机号唯一；
 * 登录签发以 "mall:" 前缀的独立 token，与管理端 token 隔离。生产版由第二波用 MyBatis + BCrypt 替换。</p>
 */
public class MallMemberService {

    private final MemberRepository members;

    public MallMemberService() {
        this(null);
    }

    public MallMemberService(TestEnv env) {
        this((MemberRepository) env);
    }

    /** 生产版接入构造：直接注入会员仓储接口 */
    public MallMemberService(MemberRepository members) {
        this.members = members;
    }

    /** 会员注册：写 mall_member，返回 memberId；重复手机号抛 MallException */
    public long register(String phone, String password, String nickName) {
        if (phone == null || phone.trim().isEmpty()) {
            throw new MallException("手机号不能为空");
        }
        if (members.findByPhone(phone) != null) {
            throw new MallException("手机号已存在");
        }
        long id = members.nextMemberId();
        TestEnv.Member m = new TestEnv.Member(id, phone);
        m.nickName = nickName;
        m.password = password;
        members.saveMember(m);
        return id;
    }

    /** 会员登录：返回以 mall: 前缀的独立 token */
    public String login(String phone, String password) {
        TestEnv.Member m = members.findByPhone(phone);
        if (m == null) {
            throw new MallException("手机号未注册");
        }
        if (password == null || !password.equals(m.password)) {
            throw new MallException("密码错误");
        }
        return MallConstants.KEY_PREFIX + UUID.randomUUID().toString().replace("-", "");
    }

    /** 管理端会员列表：仅 mall_member，不含 sys_user */
    public List<TestEnv.Member> listMembers() {
        return members.listAll();
    }
}
