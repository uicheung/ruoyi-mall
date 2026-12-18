package com.ruoyi.mall.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.mall.catalog.MallCatalogService;
import com.ruoyi.mall.vo.ProductVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端商品浏览（匿名）：类目树、上架商品列表、商品详情。
 */
@RestController
@RequestMapping("/mall/app/catalog")
public class MallCatalogAppController extends BaseController
{
    @Autowired
    private MallCatalogService catalogService;

    @GetMapping("/categories")
    public TableDataInfo categories()
    {
        return getDataTable(catalogService.categoryTree());
    }

    @GetMapping("/products")
    public TableDataInfo products(@RequestParam(required = false) Long categoryId)
    {
        startPage();
        return getDataTable(catalogService.listOnSaleProducts(categoryId));
    }

    @GetMapping("/products/{productId}")
    public ProductVO product(@PathVariable Long productId)
    {
        return catalogService.getOnSaleProduct(productId);
    }
}
