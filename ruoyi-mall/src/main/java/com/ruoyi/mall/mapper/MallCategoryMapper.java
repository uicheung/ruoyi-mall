package com.ruoyi.mall.mapper;

import com.ruoyi.mall.domain.MallCategory;
import java.util.List;

/**
 * 商品类目 数据层
 */
public interface MallCategoryMapper
{
    List<MallCategory> selectCategoryList(MallCategory category);

    List<MallCategory> selectCategoryAll();

    MallCategory selectCategoryById(Long categoryId);

    int insertCategory(MallCategory category);

    int updateCategory(MallCategory category);

    /** 逻辑删除（del_flag=2） */
    int deleteCategoryById(Long categoryId);

    /** 该类目下是否仍有正常商品引用 */
    int countProductsByCategory(Long categoryId);
}
