package com.ruoyi.mall.catalog;

import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.mall.common.MallException;
import com.ruoyi.mall.common.MallStatusEnum;
import com.ruoyi.mall.domain.MallCategory;
import com.ruoyi.mall.domain.MallProduct;
import com.ruoyi.mall.domain.MallStock;
import com.ruoyi.mall.mapper.MallCategoryMapper;
import com.ruoyi.mall.mapper.MallProductMapper;
import com.ruoyi.mall.mapper.MallStockMapper;
import com.ruoyi.mall.vo.ProductVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品/类目领域服务（BE-06）：类目 CRUD、引用拒删、商品上下架、仅上架可见、库存只读投影。
 */
@Service
public class MallCatalogService
{
    @Autowired
    private MallCategoryMapper categoryMapper;

    @Autowired
    private MallProductMapper productMapper;

    @Autowired
    private MallStockMapper stockMapper;

    // ===== 类目 =====

    public List<MallCategory> listCategories(MallCategory query)
    {
        return categoryMapper.selectCategoryList(query);
    }

    /** 用户端类目树：按 parent_id 组装（仅正常状态） */
    public List<MallCategory> categoryTree()
    {
        List<MallCategory> all = categoryMapper.selectCategoryAll();
        return buildTree(all, 0L);
    }

    private List<MallCategory> buildTree(List<MallCategory> all, long parentId)
    {
        List<MallCategory> children = new ArrayList<>();
        for (MallCategory c : all)
        {
            long p = c.getParentId() == null ? 0L : c.getParentId();
            if (p == parentId) children.add(c);
        }
        return children;
    }

    public MallCategory getCategory(Long categoryId)
    {
        return categoryMapper.selectCategoryById(categoryId);
    }

    public int addCategory(MallCategory category)
    {
        normalizeCategory(category);
        category.setStatus(StringUtils.isEmpty(category.getStatus()) ? "0" : category.getStatus());
        return categoryMapper.insertCategory(category);
    }

    public int updateCategory(MallCategory category)
    {
        if (category.getCategoryId() == null) throw new MallException("类目ID不能为空");
        return categoryMapper.updateCategory(category);
    }

    @Transactional(rollbackFor = Exception.class)
    public int removeCategory(Long categoryId)
    {
        if (categoryMapper.countProductsByCategory(categoryId) > 0)
        {
            throw new MallException("请先转移或下架商品");
        }
        return categoryMapper.deleteCategoryById(categoryId);
    }

    private void normalizeCategory(MallCategory category)
    {
        if (category.getParentId() == null) category.setParentId(0L);
        if (category.getOrderNum() == null) category.setOrderNum(0);
    }

    // ===== 商品 =====

    public List<ProductVO> listProducts(MallProduct query)
    {
        List<MallProduct> products = productMapper.selectProductList(query);
        // 管理端列表也走 toVO，注入库存只读投影 quantity（来自 mall_stock 权威账）
        List<ProductVO> result = new ArrayList<>();
        for (MallProduct p : products) result.add(toVO(p));
        return result;
    }

    public List<ProductVO> listOnSaleProducts(Long categoryId)
    {
        MallProduct query = new MallProduct();
        query.setCategoryId(categoryId);
        List<MallProduct> products = productMapper.selectOnSaleProductList(query);
        List<ProductVO> result = new ArrayList<>();
        for (MallProduct p : products) result.add(toVO(p));
        return result;
    }

    /** 用户端详情：仅上架商品可见 */
    public ProductVO getOnSaleProduct(Long productId)
    {
        MallProduct p = productMapper.selectProductById(productId);
        if (p == null || !MallStatusEnum.Product.ON_SALE.equals(p.getStatus()))
        {
            throw new MallException("商品不存在或已下架");
        }
        return toVO(p);
    }

    public MallProduct getProduct(Long productId)
    {
        return productMapper.selectProductById(productId);
    }

    public ProductVO getProductVO(Long productId)
    {
        MallProduct p = productMapper.selectProductById(productId);
        if (p == null) throw new MallException("商品不存在");
        return toVO(p);
    }

    @Transactional
    public int addProduct(MallProduct product)
    {
        validateProduct(product);
        // 新建商品强制下架（status=1）
        product.setStatus(MallStatusEnum.Product.OFF_SALE);
        int rows = productMapper.insertProduct(product);
        // 新增商品同步初始化库存记录（quantity=0），否则库存管理页查不到该商品
        if (rows > 0 && product.getProductId() != null)
        {
            MallStock stock = new MallStock();
            stock.setProductId(product.getProductId());
            stock.setQuantity(0);
            stockMapper.insertStock(stock);
        }
        return rows;
    }

    public int updateProduct(MallProduct product)
    {
        if (product.getProductId() == null) throw new MallException("商品ID不能为空");
        validateProduct(product);
        return productMapper.updateProduct(product);
    }

    public int changeStatus(Long productId, String status)
    {
        if (!MallStatusEnum.Product.ON_SALE.equals(status) && !MallStatusEnum.Product.OFF_SALE.equals(status))
        {
            throw new MallException("status 只能为 0 或 1");
        }
        return productMapper.updateProductStatus(productId, status);
    }

    private void validateProduct(MallProduct product)
    {
        if (product.getCategoryId() == null) throw new MallException("类目不能为空");
        if (StringUtils.isEmpty(product.getProductName())) throw new MallException("商品名称不能为空");
        if (product.getPrice() == null || product.getPrice().compareTo(java.math.BigDecimal.ZERO) <= 0)
        {
            throw new MallException("单价必须大于 0");
        }
        if (categoryMapper.selectCategoryById(product.getCategoryId()) == null)
        {
            throw new MallException("类目不存在");
        }
    }

    private ProductVO toVO(MallProduct p)
    {
        ProductVO vo = new ProductVO();
        vo.setProductId(p.getProductId());
        vo.setCategoryId(p.getCategoryId());
        vo.setProductName(p.getProductName());
        vo.setSubTitle(p.getSubTitle());
        vo.setPrice(p.getPrice());
        vo.setImage(p.getImage());
        vo.setDescription(p.getDescription());
        vo.setStatus(p.getStatus());
        vo.setCreateTime(p.getCreateTime());
        Integer q = 0;
        MallStock stock = p.getProductId() == null ? null : stockMapper.selectStockByProductId(p.getProductId());
        if (stock != null && stock.getQuantity() != null) q = stock.getQuantity();
        vo.setQuantity(q);
        return vo;
    }
}
