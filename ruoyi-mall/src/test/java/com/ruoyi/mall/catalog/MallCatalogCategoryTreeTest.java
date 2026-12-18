package com.ruoyi.mall.catalog;

import com.ruoyi.mall.domain.MallCategory;
import com.ruoyi.mall.mapper.MallCategoryMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * 用户端类目列表 categoryTree 单测。
 * 覆盖：正常顶级类目、全自引用脏数据、环形引用、混合脏数据、过滤非正常类目、无数据。
 */
@ExtendWith(MockitoExtension.class)
class MallCatalogCategoryTreeTest {

    @Mock
    private MallCategoryMapper categoryMapper;

    @InjectMocks
    private MallCatalogService catalogService;

    private static MallCategory cat(long id, Long parentId, int orderNum) {
        MallCategory c = new MallCategory();
        c.setCategoryId(id);
        c.setParentId(parentId);
        c.setOrderNum(orderNum);
        return c;
    }

    @Test
    @DisplayName("正常顶级类目：仅返回 parent_id=0 的类目，按 order_num/category_id 升序")
    void normalTopLevelCategories() {
        when(categoryMapper.selectCategoryAll()).thenReturn(Arrays.asList(
                cat(1L, 0L, 2), cat(2L, 0L, 1), cat(3L, 1L, 0))); // 3 为子类目，不应返回

        List<MallCategory> result = catalogService.categoryTree();

        assertEquals(2, result.size(), "只返回顶级类目");
        assertEquals(2L, result.get(0).getCategoryId(), "order_num 小的排前面");
        assertEquals(1L, result.get(1).getCategoryId());
    }

    @Test
    @DisplayName("全自引用脏数据（复现线上 bug）：parent_id=category_id 均视为顶级，绝不返回空")
    void allSelfReferenced() {
        when(categoryMapper.selectCategoryAll()).thenReturn(Arrays.asList(
                cat(1L, 1L, 0), cat(2L, 2L, 2), cat(3L, 3L, 3), cat(4L, 4L, 4)));

        List<MallCategory> result = catalogService.categoryTree();

        assertEquals(4, result.size(), "自引用类目应作为顶级返回，不能为空");
        assertEquals(Arrays.asList(1L, 2L, 3L, 4L),
                result.stream().map(MallCategory::getCategoryId).toList());
    }

    @Test
    @DisplayName("环形引用：不死循环，二次兜底返回全部类目")
    void circularReference() {
        when(categoryMapper.selectCategoryAll()).thenReturn(Arrays.asList(
                cat(1L, 2L, 0), cat(2L, 1L, 1))); // A.parent=B, B.parent=A

        List<MallCategory> result = catalogService.categoryTree();

        assertEquals(2, result.size(), "环且无顶级时兜底返回全部，保证非空");
    }

    @Test
    @DisplayName("混合脏数据：自引用/指向不存在父节点均视为顶级，正常子类目被过滤")
    void mixedDirtyData() {
        when(categoryMapper.selectCategoryAll()).thenReturn(Arrays.asList(
                cat(1L, 0L, 0),        // 正常顶级
                cat(2L, 2L, 1),        // 自引用 -> 顶级
                cat(3L, 999L, 2),      // 父不存在 -> 顶级
                cat(4L, 1L, 3)));      // 正常子类目 -> 过滤

        List<MallCategory> result = catalogService.categoryTree();

        assertEquals(3, result.size());
        assertEquals(Arrays.asList(1L, 2L, 3L),
                result.stream().map(MallCategory::getCategoryId).toList());
    }

    @Test
    @DisplayName("无数据：返回空列表（合法空结果）")
    void noData() {
        when(categoryMapper.selectCategoryAll()).thenReturn(Collections.emptyList());
        assertTrue(catalogService.categoryTree().isEmpty());

        when(categoryMapper.selectCategoryAll()).thenReturn(null);
        assertNotNull(catalogService.categoryTree());
        assertTrue(catalogService.categoryTree().isEmpty());
    }

    @Test
    @DisplayName("null parent_id 视为顶级")
    void nullParentIdAsTop() {
        when(categoryMapper.selectCategoryAll()).thenReturn(new ArrayList<>(Collections.singletonList(
                cat(1L, null, 0))));
        assertEquals(1, catalogService.categoryTree().size());
    }
}
