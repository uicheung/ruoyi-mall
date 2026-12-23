package com.ruoyi.mall.cart;

import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.domain.MallCart;
import com.ruoyi.mall.domain.MallProduct;
import com.ruoyi.mall.domain.MallStock;
import com.ruoyi.mall.mapper.MallProductMapper;
import com.ruoyi.mall.mapper.MallStockMapper;
import com.ruoyi.mall.repository.CartRepository;
import com.ruoyi.mall.vo.CartVO;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 购物车核心业务规则。
 *
 * <p>memberId 一律由 Controller 从 MallMemberContext 获取并传入，所有读写以 memberId 强制隔离。
 * 商品名/单价/主图/库存不落库，列表查询时实时查 mall_product / mall_stock 投影，避免价格快照过期。</p>
 */
public class MallCartService
{
    /** 单条购物车最大数量（与前端 cart-helper 原逻辑一致） */
    private static final int MAX_QUANTITY = 999999;
    /** 单次合并的最大条目数，防止恶意大请求 */
    private static final int MAX_MERGE_ITEMS = 200;

    private final CartRepository cartRepo;
    private final MallProductMapper productMapper;
    private final MallStockMapper stockMapper;

    public MallCartService(CartRepository cartRepo,
                           MallProductMapper productMapper,
                           MallStockMapper stockMapper)
    {
        this.cartRepo = cartRepo;
        this.productMapper = productMapper;
        this.stockMapper = stockMapper;
    }

    /** 列表：按会员全部条目，商品信息实时投影 */
    public List<CartVO> list(long memberId)
    {
        List<MallCart> rows = cartRepo.selectByMemberId(memberId);
        List<CartVO> result = new ArrayList<>();
        for (MallCart row : rows)
        {
            MallProduct product = productMapper.selectProductById(row.getProductId());
            if (product == null) continue; // 商品已物理删除则跳过
            CartVO vo = new CartVO();
            vo.setProductId(row.getProductId());
            vo.setProductName(product.getProductName());
            vo.setPrice(product.getPrice() == null ? BigDecimal.ZERO : product.getPrice());
            vo.setImage(product.getImage());
            vo.setQuantity(row.getQuantity());
            vo.setSelected(!"0".equals(row.getSelected()));
            MallStock stock = stockMapper.selectStockByProductId(row.getProductId());
            vo.setStock(stock == null || stock.getQuantity() == null ? 0 : stock.getQuantity());
            result.add(vo);
        }
        return result;
    }

    /** 加购：同商品累加，数量上限校验；商品必须上架且未删除 */
    public void add(long memberId, long productId, int quantity)
    {
        requireProduct(productId);
        int qty = requireQuantity(quantity);
        MallCart exist = cartRepo.selectByMemberAndProduct(memberId, productId);
        if (exist == null)
        {
            MallCart cart = new MallCart();
            cart.setMemberId(memberId);
            cart.setProductId(productId);
            cart.setQuantity(qty);
            cart.setSelected("1");
            cartRepo.insert(cart);
        }
        else
        {
            int target = addClamped(exist.getQuantity(), qty);
            cartRepo.updateQuantity(memberId, productId, target);
        }
    }

    /** 改数量：条目不存在则忽略，越权由 memberId 条件天然隔离 */
    public void updateQuantity(long memberId, long productId, int quantity)
    {
        requireProduct(productId);
        int qty = requireQuantity(quantity);
        if (cartRepo.selectByMemberAndProduct(memberId, productId) == null)
        {
            throw new MallException("购物车中不存在该商品");
        }
        cartRepo.updateQuantity(memberId, productId, qty);
    }

    /** 勾选/取消勾选 */
    public void updateSelected(long memberId, long productId, boolean selected)
    {
        if (cartRepo.selectByMemberAndProduct(memberId, productId) == null)
        {
            throw new MallException("购物车中不存在该商品");
        }
        cartRepo.updateSelected(memberId, productId, selected ? "1" : "0");
    }

    /** 全选/全不选 */
    public void updateSelectedAll(long memberId, boolean selected)
    {
        cartRepo.updateSelectedAll(memberId, selected ? "1" : "0");
    }

    /** 删除单条 */
    public void remove(long memberId, long productId)
    {
        cartRepo.deleteByMemberAndProduct(memberId, productId);
    }

    /** 清空已勾选条目（下单成功后调用） */
    public void clearSelected(long memberId)
    {
        cartRepo.deleteSelected(memberId);
    }

    /** 清空全部 */
    public void clear(long memberId)
    {
        cartRepo.deleteByMemberId(memberId);
    }

    /**
     * 合并本地未登录购物车：按商品累加数量，已存在条目合并后默认勾选（保持用户意愿）。
     * items 为 productId -> quantity 映射，非法商品/数量直接跳过而非整批失败。
     */
    public void merge(long memberId, Map<Long, Integer> items)
    {
        if (items == null || items.isEmpty()) return;
        if (items.size() > MAX_MERGE_ITEMS) throw new MallException("合并条目过多");
        for (Map.Entry<Long, Integer> entry : items.entrySet())
        {
            Long productId = entry.getKey();
            Integer qty = entry.getValue();
            if (productId == null || productId <= 0 || qty == null || qty <= 0) continue;
            MallProduct product = productMapper.selectProductById(productId);
            if (product == null || !MallStatusEnum.Product.ON_SALE.equals(product.getStatus())) continue;
            int addQty = Math.min(qty, MAX_QUANTITY);
            MallCart exist = cartRepo.selectByMemberAndProduct(memberId, productId);
            if (exist == null)
            {
                MallCart cart = new MallCart();
                cart.setMemberId(memberId);
                cart.setProductId(productId);
                cart.setQuantity(addQty);
                cart.setSelected("1");
                cartRepo.insert(cart);
            }
            else
            {
                cartRepo.updateQuantity(memberId, productId, addClamped(exist.getQuantity(), addQty));
            }
        }
    }

    /** 生成前端 merge 接口需要的 Map（Controller 用） */
    public static Map<Long, Integer> toQuantityMap(List<Map<String, Object>> rows)
    {
        Map<Long, Integer> result = new HashMap<>();
        if (rows == null) return result;
        for (Map<String, Object> row : rows)
        {
            if (row == null) continue;
            Object pid = row.get("productId");
            Object qty = row.get("quantity");
            if (!(pid instanceof Number) || !(qty instanceof Number)) continue;
            long productId = ((Number) pid).longValue();
            int quantity = ((Number) qty).intValue();
            if (productId <= 0 || quantity <= 0) continue;
            result.merge(productId, quantity, Integer::sum);
        }
        return result;
    }

    private MallProduct requireProduct(long productId)
    {
        if (productId <= 0) throw new MallException("商品ID无效");
        MallProduct product = productMapper.selectProductById(productId);
        if (product == null || !MallStatusEnum.Product.ON_SALE.equals(product.getStatus()))
        {
            throw new MallException("商品不存在或已下架");
        }
        return product;
    }

    private int requireQuantity(int quantity)
    {
        if (quantity <= 0) throw new MallException("商品数量必须大于 0");
        return Math.min(quantity, MAX_QUANTITY);
    }

    private int addClamped(Integer current, int delta)
    {
        long sum = (current == null ? 0L : current.longValue()) + delta;
        return (int) Math.min(sum, MAX_QUANTITY);
    }
}
