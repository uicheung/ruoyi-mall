-- ------------------------------------------------------------
-- 客户端购物车 — 新建 mall_cart 表
-- 日期：2026-12-23
--
-- 口径与约束：
--   1) 一个会员同一商品仅一条记录，唯一索引 uk_member_product (member_id, product_id)。
--   2) 商品名/单价/主图不落库，列表查询时实时 JOIN mall_product，避免价格快照过期。
--   3) 物理删除（无业务删除态），清空选中项即删除 selected='1' 的记录。
--   4) 所有读写均以 member_id 为强制过滤维度，防止越权。
--   5) 建议执行前备份；本脚本可重复执行（先 DROP 再 CREATE）。
-- ------------------------------------------------------------

drop table if exists mall_cart;
create table mall_cart (
  cart_id       bigint(20)     not null auto_increment    comment '购物车ID',
  member_id     bigint(20)     not null                   comment '归属会员ID（强制过滤维度）',
  product_id    bigint(20)     not null                   comment '商品ID',
  quantity      int(11)        not null default 1         comment '数量（>=1）',
  selected      char(1)        not null default '1'       comment '是否勾选（0否 1是）',
  create_time   datetime                                  comment '创建时间',
  update_time   datetime                                  comment '更新时间',
  primary key (cart_id),
  unique key uk_member_product (member_id, product_id),
  key idx_member (member_id)
) engine=innodb default charset=utf8mb4 comment = '商城会员购物车表';

-- 执行后自检
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mall_cart'
 ORDER BY ORDINAL_POSITION;
