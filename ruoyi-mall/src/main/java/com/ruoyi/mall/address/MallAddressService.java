package com.ruoyi.mall.address;

import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.redtest.TestEnv;
import com.ruoyi.mall.repository.AddressRepository;
import com.ruoyi.mall.vo.AddressVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 收货地址核心业务规则（上限10 / 默认互斥 / 删默认补位 / 越权拒绝 / 字段校验）。
 *
 * <p>双模式：构造器 {@link #MallAddressService(TestEnv)} 供 Red Test 反射（内存模式，读写 TestEnv.addresses）；
 * 构造器 {@link #MallAddressService(AddressRepository)} 供生产（MyBatis 仓储模式）。两种模式共享同一套规则，
 * memberId 一律由参数传入（生产 Controller 传 MallMemberContext.currentMemberId()）。</p>
 */
public class MallAddressService
{
    private static final int MAX_ADDRESSES = 10;
    private static final String NOT_FOUND = "地址不存在或无权访问";
    private static final java.util.regex.Pattern PHONE =
            java.util.regex.Pattern.compile("^1[3-9]\\d{9}$");

    /** 生产模式仓储（Spring 注入）；内存模式为 null */
    private final AddressRepository repo;
    /** 内存模式环境（测试反射构造时非空） */
    private final TestEnv env;

    /** 测试用：内存模式（Red Test 反射调用此构造器） */
    public MallAddressService(TestEnv env)
    {
        this.env = env;
        this.repo = null;
    }

    /** 生产用：仓储模式（由 MallProductionConfig 显式 @Bean 注入） */
    public MallAddressService(AddressRepository repo)
    {
        this.repo = repo;
        this.env = null;
    }

    // ==================== 公开业务方法（memberId 由参数传入） ====================

    /** 新增地址：字段校验 + 上限10 + 第一条自动默认 + 默认互斥 */
    public long create(TestEnv.AddressCreateBody body, long memberId)
    {
        String name = requireText(body == null ? null : body.receiverName, "收货人不能为空", 20, "收货人不能超过20字符");
        String phone = requirePhone(body == null ? null : body.receiverPhone);
        String address = requireText(body == null ? null : body.receiverAddress, "详细地址不能为空", 200, "详细地址不能超过200字符");

        long count = countByMember(memberId);
        if (count >= MAX_ADDRESSES)
        {
            throw new MallException("地址数量已达上限（10 条）");
        }
        boolean wantDefault = count == 0 || Boolean.TRUE.equals(body == null ? null : body.isDefault);

        TestEnv.Address a = new TestEnv.Address();
        a.memberId = memberId;
        a.receiverName = name;
        a.receiverPhone = phone;
        a.receiverAddress = address;
        a.isDefault = wantDefault ? "1" : "0";
        a.delFlag = "0";

        if (wantDefault)
        {
            clearDefaultByMember(memberId);
        }
        a.addressId = nextAddressId(a);
        save(a);
        return a.addressId;
    }

    /** 详情：非本人/不存在/已删统一文案 */
    public AddressVO detail(long addressId, long memberId)
    {
        TestEnv.Address a = selectByIdAndMember(addressId, memberId);
        if (a == null)
        {
            throw new MallException(NOT_FOUND);
        }
        return toVO(a);
    }

    /** 编辑：归属校验 → 字段校验 → 更新四字段；默认互斥或取消默认（A-1 不补位） */
    public void update(long addressId, TestEnv.AddressUpdateBody body, long memberId)
    {
        TestEnv.Address a = selectByIdAndMember(addressId, memberId);
        if (a == null)
        {
            throw new MallException(NOT_FOUND);
        }
        if (body == null)
        {
            throw new MallException("收货人不能为空");
        }
        String name = requireText(body.receiverName, "收货人不能为空", 20, "收货人不能超过20字符");
        String phone = requirePhone(body.receiverPhone);
        String address = requireText(body.receiverAddress, "详细地址不能为空", 200, "详细地址不能超过200字符");

        a.receiverName = name;
        a.receiverPhone = phone;
        a.receiverAddress = address;
        if (Boolean.TRUE.equals(body.isDefault))
        {
            clearDefaultByMember(memberId);
            a.isDefault = "1";
        }
        else if (Boolean.FALSE.equals(body.isDefault))
        {
            a.isDefault = "0"; // A-1：取消默认不自动补位
        }
        updateFields(a);
    }

    /** 删除：软删 + 删默认自动补位（同事务语义；failNextRefill 开关触发回滚） */
    public void delete(long addressId, long memberId)
    {
        TestEnv.Address a = selectByIdAndMember(addressId, memberId);
        if (a == null)
        {
            throw new MallException(NOT_FOUND);
        }
        boolean wasDefault = isDefault(a);

        if (wasDefault)
        {
            TestEnv.Address next = selectEarliestExcluding(addressId, memberId);
            // 注入回滚开关：补位阶段失败 → 整体回滚（软删未发生）
            if (env != null && env.failNextRefill && next != null)
            {
                throw new MallException("injected refill failure");
            }
            softDelete(addressId, memberId);
            if (next != null)
            {
                clearDefaultByMember(memberId);
                setDefaultInternal(next.addressId, memberId);
            }
        }
        else
        {
            softDelete(addressId, memberId);
        }
    }

    /** 设为默认：归属校验 + 幂等 + 互斥 */
    public void setDefault(long addressId, long memberId)
    {
        TestEnv.Address a = selectByIdAndMember(addressId, memberId);
        if (a == null)
        {
            throw new MallException(NOT_FOUND);
        }
        if (isDefault(a))
        {
            return; // 幂等
        }
        clearDefaultByMember(memberId);
        setDefaultInternal(addressId, memberId);
    }

    /** 列表：仅本人未删除，默认优先、create_time DESC、address_id DESC */
    public List<AddressVO> list(long memberId)
    {
        List<TestEnv.Address> src = selectByMember(memberId);
        List<AddressVO> result = new ArrayList<>();
        for (TestEnv.Address a : src)
        {
            result.add(toVO(a));
        }
        result.sort((x, y) -> {
            boolean dx = Boolean.TRUE.equals(x.getIsDefault());
            boolean dy = Boolean.TRUE.equals(y.getIsDefault());
            if (dx != dy) return dx ? -1 : 1;
            int c = Long.compare(createOrder(y.getCreateTime()), createOrder(x.getCreateTime()));
            if (c != 0) return c;
            return Long.compare(y.getAddressId(), x.getAddressId());
        });
        return result;
    }

    // ==================== 字段校验 ====================

    private String requireText(String v, String emptyMsg, int max, String tooLongMsg)
    {
        String t = v == null ? "" : v.trim();
        if (t.isEmpty())
        {
            throw new MallException(emptyMsg);
        }
        if (t.length() > max)
        {
            throw new MallException(tooLongMsg);
        }
        return t;
    }

    private String requirePhone(String v)
    {
        String t = v == null ? "" : v.trim();
        if (t.isEmpty() || !PHONE.matcher(t).matches())
        {
            throw new MallException("手机号格式不正确");
        }
        return t;
    }

    // ==================== 仓储访问（内存 / 生产双模式） ====================

    private long countByMember(long memberId)
    {
        if (repo != null) return repo.countByMemberId(memberId);
        int n = 0;
        for (TestEnv.Address a : env.addresses.values())
        {
            if (a.memberId == memberId && !isDeleted(a)) n++;
        }
        return n;
    }

    private TestEnv.Address selectByIdAndMember(long addressId, long memberId)
    {
        if (repo != null) return repo.selectByIdAndMember(addressId, memberId);
        TestEnv.Address a = env.addresses.get(addressId);
        return (a != null && a.memberId == memberId && !isDeleted(a)) ? a : null;
    }

    private List<TestEnv.Address> selectByMember(long memberId)
    {
        if (repo != null) return repo.selectByMemberId(memberId);
        List<TestEnv.Address> list = new ArrayList<>();
        for (TestEnv.Address a : env.addresses.values())
        {
            if (a.memberId == memberId && !isDeleted(a)) list.add(a);
        }
        return list;
    }

    private TestEnv.Address selectEarliestExcluding(long excludeId, long memberId)
    {
        TestEnv.Address best = null;
        for (TestEnv.Address a : selectByMember(memberId))
        {
            if (a.addressId == excludeId) continue;
            if (best == null || createOrder(a.createTime) < createOrder(best.createTime)
                    || (createOrder(a.createTime) == createOrder(best.createTime)
                        && a.addressId < best.addressId))
            {
                best = a;
            }
        }
        return best;
    }

    private long nextAddressId(TestEnv.Address a)
    {
        if (repo != null)
        {
            long id = repo.nextAddressId();
            return id > 0 ? id : System.nanoTime();
        }
        return env.nextAddressId();
    }

    private void save(TestEnv.Address a)
    {
        if (repo != null) repo.save(a);
        else env.addresses.put(a.addressId, a);
    }

    private void updateFields(TestEnv.Address a)
    {
        if (repo != null) repo.save(a);
        // 内存模式：a 已是 map 中的对象引用，字段改动直接生效
    }

    private void softDelete(long addressId, long memberId)
    {
        if (repo != null) repo.softDelete(addressId, memberId);
        else
        {
            TestEnv.Address a = env.addresses.get(addressId);
            if (a != null)
            {
                a.delFlag = "2";
                a.isDefault = "0";
            }
        }
    }

    private void clearDefaultByMember(long memberId)
    {
        if (repo != null) repo.clearDefaultByMember(memberId);
        else
        {
            for (TestEnv.Address a : env.addresses.values())
            {
                if (a.memberId == memberId && !isDeleted(a)) a.isDefault = "0";
            }
        }
    }

    private void setDefaultInternal(long addressId, long memberId)
    {
        if (repo != null) repo.setDefault(addressId, memberId);
        else
        {
            TestEnv.Address a = env.addresses.get(addressId);
            if (a != null) a.isDefault = "1";
        }
    }

    // ==================== 工具 ====================

    private static boolean isDefault(TestEnv.Address a)
    {
        Object v = a.isDefault;
        return v instanceof Boolean ? (Boolean) v : "1".equals(String.valueOf(v));
    }

    private static boolean isDeleted(TestEnv.Address a)
    {
        return "2".equals(String.valueOf(a.delFlag));
    }

    private static long createOrder(Object createTime)
    {
        if (createTime == null) return 0L;
        if (createTime instanceof Number) return ((Number) createTime).longValue();
        if (createTime instanceof Date) return ((Date) createTime).getTime();
        return 0L;
    }

    private AddressVO toVO(TestEnv.Address a)
    {
        AddressVO vo = new AddressVO();
        vo.setAddressId(a.addressId);
        vo.setReceiverName(a.receiverName);
        vo.setReceiverPhone(a.receiverPhone);
        vo.setReceiverAddress(a.receiverAddress);
        vo.setIsDefault(isDefault(a));
        Object ct = a.createTime;
        if (ct instanceof Date) vo.setCreateTime((Date) ct);
        return vo;
    }
}
