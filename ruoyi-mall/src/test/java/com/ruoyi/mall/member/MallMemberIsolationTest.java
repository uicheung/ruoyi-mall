package com.ruoyi.mall.member;

import com.ruoyi.mall.redtest.TestEnv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 司马懿 · QA Red Test
 * 覆盖 P0-14（会员体系与 sys_user 完全隔离）
 * 断言依据：tasks/test.md §1.3 / §4.2、specs/member/backend/spec.md、design/backend.md §2.3/§8、api.md §0/§2。
 *
 * 红因：被测 Service 当前为 src/test 桩，统一抛 NOT_IMPLEMENTED。
 */
class MallMemberIsolationTest {

    private static final String PHONE = "13800000000";

    // ===== P0-14 会员与 sys_user 隔离 =====
    @Test
    @DisplayName("P0-14 注册写入mall_member并返回有效member JWT")
    void register_writesMemberAndReturnsToken() {
        TestEnv env = new TestEnv();
        MallMemberService svc = new MallMemberService(env);

        long memberId = svc.register(PHONE, "pass123", "会员甲"); // RED: 桩抛 NOT_IMPLEMENTED

        assertTrue(memberId > 0, "注册应返回有效 memberId");
        assertNotNull(env.membersByPhone.get(PHONE), "应写入 mall_member 记录");
        String token = svc.login(PHONE, "pass123");
        assertNotNull(token, "登录应返回有效 member JWT token");
        assertTrue(token.startsWith("mall:"), "member token 应使用 mall: 前缀与 sys_user 隔离");
    }

    @Test
    @DisplayName("P0-14 管理端会员列表仅含mall_member、不含任何sys_user记录")
    void listMembers_noSysUser() {
        TestEnv env = new TestEnv();
        env.member(1L, PHONE);
        env.member(2L, "13900000000");
        MallMemberService svc = new MallMemberService(env);

        List<TestEnv.Member> members = svc.listMembers(); // RED: 桩抛 NOT_IMPLEMENTED

        assertNotNull(members);
        assertEquals(2, members.size(), "列表应仅返回 2 条 mall_member 记录");
        for (TestEnv.Member m : members) {
            assertTrue(m.memberId > 0, "结果必须是会员记录，不得混入 sys_user");
            assertNotNull(m.phone, "会员记录应包含 phone");
        }
    }
}
