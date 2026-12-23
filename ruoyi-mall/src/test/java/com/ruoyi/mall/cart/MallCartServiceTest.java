package com.ruoyi.mall.cart;

import com.ruoyi.mall.cache.MallProductCache;
import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.domain.MallCart;
import com.ruoyi.mall.domain.MallProduct;
import com.ruoyi.mall.mapper.MallProductMapper;
import com.ruoyi.mall.repository.CartRepository;
import com.ruoyi.mall.vo.CartVO;
import com.ruoyi.mall.vo.ProductVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * 购物车核心规则单测：加购累加/上限、商品实时投影、会员隔离、合并本地购物车、清空选中。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MallCartServiceTest
{
    private static final long MEMBER_A = 100L;
    private static final long MEMBER_B = 200L;
    private static final long PRODUCT = 1L;

    @Mock private CartRepository cartRepo;
    @Mock private MallProductMapper productMapper;
    @Mock private MallProductCache productCache;

    /** 内存仓储替身，避免逐个 stub Repository 行为 */
    private final List<MallCart> rows = new ArrayList<>();
    private MallCartService service;

    @BeforeEach
    void setUp()
    {
        rows.clear();
        when(cartRepo.selectByMemberId(anyLong())).thenAnswer(inv -> {
            long memberId = inv.getArgument(0);
            List<MallCart> out = new ArrayList<>();
            for (MallCart c : rows) if (c.getMemberId() == memberId) out.add(c);
            return out;
        });
        when(cartRepo.selectByMemberAndProduct(anyLong(), anyLong())).thenAnswer(inv -> {
            long memberId = inv.getArgument(0), productId = inv.getArgument(1);
            for (MallCart c : rows)
                if (c.getMemberId() == memberId && c.getProductId() == productId) return c;
            return null;
        });
        doAnswer(inv -> { rows.add(inv.getArgument(0)); return null; }).when(cartRepo).insert(any());
        doAnswer(inv -> {
            long memberId = inv.getArgument(0), productId = inv.getArgument(1);
            int qty = inv.getArgument(2);
            MallCart c = find(memberId, productId);
            if (c != null) c.setQuantity(qty);
            return null;
        }).when(cartRepo).updateQuantity(anyLong(), anyLong(), anyInt());
        doAnswer(inv -> {
            long memberId = inv.getArgument(0), productId = inv.getArgument(1);
            String sel = inv.getArgument(2);
            MallCart c = find(memberId, productId);
            if (c != null) c.setSelected(sel);
            return null;
        }).when(cartRepo).updateSelected(anyLong(), anyLong(), any());
        doAnswer(inv -> {
            long memberId = inv.getArgument(0);
            String sel = inv.getArgument(1);
            for (MallCart c : rows) if (c.getMemberId() == memberId) c.setSelected(sel);
            return null;
        }).when(cartRepo).updateSelectedAll(anyLong(), any());
        doAnswer(inv -> {
            rows.removeIf(c -> c.getMemberId() == inv.getArgument(0) && c.getProductId() == inv.getArgument(1));
            return null;
        }).when(cartRepo).deleteByMemberAndProduct(anyLong(), anyLong());
        doAnswer(inv -> {
            long memberId = inv.getArgument(0);
            rows.removeIf(c -> c.getMemberId() == memberId && "1".equals(c.getSelected()));
            return null;
        }).when(cartRepo).deleteSelected(anyLong());
        doAnswer(inv -> {
            rows.removeIf(c -> c.getMemberId() == inv.getArgument(0));
            return null;
        }).when(cartRepo).deleteByMemberId(anyLong());

        when(productCache.getBatch(any())).thenAnswer(inv -> {
            Collection<Long> ids = inv.getArgument(0);
            Map<Long, ProductVO> out = new HashMap<>();
            for (Long id : ids)
            {
                ProductVO vo = new ProductVO();
                vo.setProductId(id);
                vo.setProductName("商品" + id);
                vo.setPrice(new BigDecimal("12.50"));
                vo.setQuantity(7);
                out.put(id, vo);
            }
            return out;
        });

        service = new MallCartService(cartRepo, productMapper, productCache);
    }

    private MallCart find(long memberId, long productId)
    {
        for (MallCart c : rows) if (c.getMemberId() == memberId && c.getProductId() == productId) return c;
        return null;
    }

    private MallProduct onSaleProduct(long productId, String name, String price)
    {
        MallProduct p = new MallProduct();
        p.setProductId(productId);
        p.setProductName(name);
        p.setPrice(new BigDecimal(price));
        p.setImage("/img/" + productId + ".png");
        p.setStatus("0");
        return p;
    }

    @Test
    @DisplayName("加购同商品累加数量，新建默认勾选")
    void addAccumulates()
    {
        when(productMapper.selectProductById(PRODUCT)).thenReturn(onSaleProduct(PRODUCT, "青瓷杯", "12.50"));

        service.add(MEMBER_A, PRODUCT, 2);
        service.add(MEMBER_A, PRODUCT, 3);

        assertEquals(1, rows.size());
        assertEquals(5, find(MEMBER_A, PRODUCT).getQuantity());
        assertEquals("1", find(MEMBER_A, PRODUCT).getSelected());
    }

    @Test
    @DisplayName("加购数量上限 999999 截断")
    void addClampsAtMax()
    {
        when(productMapper.selectProductById(PRODUCT)).thenReturn(onSaleProduct(PRODUCT, "青瓷杯", "12.50"));

        service.add(MEMBER_A, PRODUCT, 999999);
        service.add(MEMBER_A, PRODUCT, 10);

        assertEquals(999999, find(MEMBER_A, PRODUCT).getQuantity());
    }

    @Test
    @DisplayName("商品下架或不存在时拒绝加购")
    void addRejectsOffSale()
    {
        MallProduct off = onSaleProduct(PRODUCT, "青瓷杯", "12.50");
        off.setStatus("1");
        when(productMapper.selectProductById(PRODUCT)).thenReturn(off);
        assertThrows(MallException.class, () -> service.add(MEMBER_A, PRODUCT, 1));
        assertTrue(rows.isEmpty());
    }

    @Test
    @DisplayName("列表实时投影商品名/单价/主图/库存，不读本地快照")
    void listUsesLiveProductData()
    {
        ProductVO projected = new ProductVO();
        projected.setProductId(PRODUCT);
        projected.setProductName("新名称");
        projected.setPrice(new BigDecimal("99.90"));
        projected.setImage("/img/1.png");
        projected.setQuantity(7);
        doReturn(java.util.Collections.singletonMap(PRODUCT, projected)).when(productCache).getBatch(any());

        MallCart c = new MallCart();
        c.setMemberId(MEMBER_A);
        c.setProductId(PRODUCT);
        c.setQuantity(3);
        c.setSelected("1");
        rows.add(c);

        List<CartVO> list = service.list(MEMBER_A);
        verify(productCache, times(1)).getBatch(any());
        assertEquals(1, list.size());
        CartVO vo = list.get(0);
        assertEquals("新名称", vo.getProductName());
        assertEquals(0, new BigDecimal("99.90").compareTo(vo.getPrice()));
        assertEquals("/img/1.png", vo.getImage());
        assertEquals(3, vo.getQuantity());
        assertEquals(7, vo.getStock());
        assertTrue(vo.getSelected());
    }

    @Test
    @DisplayName("会员间购物车完全隔离")
    void memberIsolation()
    {
        when(productMapper.selectProductById(PRODUCT)).thenReturn(onSaleProduct(PRODUCT, "青瓷杯", "12.50"));
        service.add(MEMBER_A, PRODUCT, 2);
        service.add(MEMBER_B, PRODUCT, 4);

        assertEquals(2, rows.size());
        assertEquals(2, find(MEMBER_A, PRODUCT).getQuantity());
        assertEquals(4, find(MEMBER_B, PRODUCT).getQuantity());
        assertEquals(1, service.list(MEMBER_A).size());
    }

    @Test
    @DisplayName("合并本地购物车：同商品数量累加，下架商品跳过")
    void mergeLocalCart()
    {
        when(productMapper.selectProductById(1L)).thenReturn(onSaleProduct(1L, "青瓷杯", "12.50"));
        when(productMapper.selectProductById(2L)).thenReturn(null);

        service.add(MEMBER_A, 1L, 1);
        Map<Long, Integer> local = new HashMap<>();
        local.put(1L, 3);
        local.put(2L, 5);
        local.put(3L, -1);
        service.merge(MEMBER_A, local);

        assertEquals(1, rows.size());
        assertEquals(4, find(MEMBER_A, 1L).getQuantity());
    }

    @Test
    @DisplayName("清空选中项只删已勾选条目，未勾选保留")
    void clearSelectedKeepsUnselected()
    {
        service.clearSelected(MEMBER_A);
        ArgumentCaptor<Long> captor = ArgumentCaptor.forClass(Long.class);
        verify(cartRepo).deleteSelected(captor.capture());
        assertEquals(MEMBER_A, captor.getValue());
    }

    @Test
    @DisplayName("数量必须大于 0")
    void updateQuantityRejectsZero()
    {
        assertThrows(MallException.class, () -> service.updateQuantity(MEMBER_A, PRODUCT, 0));
    }
}
