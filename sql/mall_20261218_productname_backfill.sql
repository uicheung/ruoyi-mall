-- ----------------------------
-- H5 商城 · 存量订单明细商品快照回填（B6 productName 为空修复）
-- 日期：2026-12-18
-- 依据：design/backend.md §3.4「存量数据回填 SQL」+ §0 契约 B6 四项修正
--
-- 背景：
--   历史 save() 先删后插，把读回为 null 的 product_name 写成 ''、price 写成 0，
--   导致管理端 GET /mall/admin/order/{id} 的 items[].productName 为空。
--   代码侧（MallAssembler.toOrder 回填 productName/price）只修复新数据，存量需本脚本回填。
--
-- 口径与四项修正：
--   1) 去掉不存在的列：mall_order_item 无 del_flag 列，本脚本不引用该列（原示意条件
--      "AND i.del_flag IS NULL" 已移除，否则 SQL 报错）。已核 sql/mall_20261217.sql:120-131。
--   2) 已删除商品兜底：LEFT JOIN 只关联未删除商品(p.del_flag='0')，关联不到（含
--      mall_product.del_flag='2' 已删除、或商品记录缺失）时 product_name 填占位名 '[商品已下架]'。
--   3) price 用订单快照价口径：mall_order_item.price 本身即下单快照价；price 为空的行，
--      从同订单同商品的其它明细行取快照价回填。不取 mall_product.price 当前价，避免金额失真。
--      局限：price 列 NOT NULL，COALESCE 仅兜逻辑空；若同订单无其它快照行可回填，则无法
--      从本表恢复快照，需业务核对（此情形不作臆造，保持数据库原值）。
--   4) 限定订单状态范围：仅回填 mall_order.status IN (3,4,5)（已完成/售后退货中/已退货）
--      这些会展示给用户的订单明细，避免误改其它状态订单。
--
-- 过滤条件：仅处理 product_name IS NULL 或 product_name = '' 的明细行（price 空由 COALESCE 兜底）。
-- 执行前请备份 mall_order_item，并在业务低峰执行。
-- ----------------------------

UPDATE mall_order_item i
JOIN mall_order o ON o.order_id = i.order_id
LEFT JOIN mall_product p
       ON p.product_id = i.product_id
      AND p.del_flag = '0'                        -- 已删除商品(p.del_flag='2')关联不到，走占位兜底
SET i.product_name = CASE
        WHEN p.product_id IS NULL THEN '[商品已下架]'
        ELSE p.product_name
    END,
    i.price = COALESCE(i.price, (
        SELECT i2.price FROM mall_order_item i2
        WHERE i2.order_id = i.order_id
          AND i2.product_id = i.product_id
          AND i2.price IS NOT NULL
          AND i2.item_id <> i.item_id
        LIMIT 1
    ))                                             -- 快照价口径，不取 mall_product.price 当前价
WHERE o.status IN (3, 4, 5)                        -- 限定订单状态范围：已完成/售后退货中/已退货
  AND (i.product_name IS NULL OR i.product_name = '');
