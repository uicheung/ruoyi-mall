package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.mall.catalog.MallCatalogService;
import com.ruoyi.mall.domain.MallCategory;
import com.ruoyi.mall.domain.MallProduct;
import com.ruoyi.mall.vo.ProductVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端商品/类目：CRUD、上下架。
 */
@RestController
@RequestMapping("/mall/admin/catalog")
public class MallCatalogAdminController extends BaseController
{
    @Autowired
    private MallCatalogService catalogService;

    // ===== 类目 =====
    @GetMapping("/category/list")
    @PreAuthorize("@ss.hasPermi('mall:category:list')")
    public TableDataInfo categoryList(MallCategory query)
    {
        startPage();
        return getDataTable(catalogService.listCategories(query));
    }

    @PostMapping("/category")
    @PreAuthorize("@ss.hasPermi('mall:category:add')")
    public AjaxResult addCategory(@RequestBody MallCategory category)
    {
        return toAjax(catalogService.addCategory(category));
    }

    @PutMapping("/category")
    @PreAuthorize("@ss.hasPermi('mall:category:edit')")
    public AjaxResult editCategory(@RequestBody MallCategory category)
    {
        return toAjax(catalogService.updateCategory(category));
    }

    @DeleteMapping("/category/{categoryId}")
    @PreAuthorize("@ss.hasPermi('mall:category:remove')")
    public AjaxResult removeCategory(@PathVariable Long categoryId)
    {
        return toAjax(catalogService.removeCategory(categoryId));
    }

    // ===== 商品 =====
    @GetMapping("/product/list")
    @PreAuthorize("@ss.hasPermi('mall:product:list')")
    public TableDataInfo productList(MallProduct query)
    {
        startPage();
        return getDataTable(catalogService.listProducts(query));
    }

    @GetMapping("/product/{productId}")
    @PreAuthorize("@ss.hasPermi('mall:product:list')")
    public ProductVO product(@PathVariable Long productId)
    {
        return catalogService.getProductVO(productId);
    }

    @PostMapping("/product")
    @PreAuthorize("@ss.hasPermi('mall:product:add')")
    public AjaxResult addProduct(@RequestBody MallProduct product)
    {
        return toAjax(catalogService.addProduct(product));
    }

    @PutMapping("/product")
    @PreAuthorize("@ss.hasPermi('mall:product:edit')")
    public AjaxResult editProduct(@RequestBody MallProduct product)
    {
        return toAjax(catalogService.updateProduct(product));
    }

    @PutMapping("/product/{productId}/status")
    @PreAuthorize("@ss.hasPermi('mall:product:edit')")
    public AjaxResult changeStatus(@PathVariable Long productId, @RequestParam String status)
    {
        return toAjax(catalogService.changeStatus(productId, status));
    }
}
