-- ------------------------------------------------------------
-- 客户端收货地址管理 — 新建 mall_address 表
-- 日期：2026-12-18
-- 依据：design/address-backend.md §1 + reports/question-context.md 末节 Locked 决策
--
-- 口径与约束：
--   1) receiver_* 三字段与 mall_order.receiver_* 同类型同长度（64/20/255 NOT NULL），
--      保证下单快照可直接搬运（sql/mall_20261217.sql:95-97）。
--   2) 数量上限 10 条：应用层事务内 COUNT 校验（del_flag='0'），不设 DB 约束。
--   3) 默认唯一：应用层事务内「先全部置0、再置目标1」实现，不设 DB 唯一约束。
--   4) 软删 del_flag='0'存在/'2'删除；列表与计数均只认 del_flag='0'。
--   5) 校验口径统一 200 字符（表宽 255 安全不截断）；删默认按 create_time 最早补位。
--   6) 建议执行前备份；本脚本可重复执行（先 DROP 再 CREATE）。
-- ------------------------------------------------------------

drop table if exists mall_address;
create table mall_address (
  address_id       bigint(20)     not null auto_increment    comment '地址ID',
  member_id        bigint(20)     not null                   comment '归属会员ID（强制过滤维度）',
  receiver_name    varchar(64)    not null                   comment '收货人',
  receiver_phone   varchar(20)    not null                   comment '收货手机号',
  receiver_address varchar(255)   not null                   comment '收货地址（省市区详情合并，与订单字段一致；校验口径200字符，表宽255安全不截断）',
  is_default       char(1)        not null default '0'       comment '是否默认（0否 1是，唯一性由应用层事务保证）',
  del_flag         char(1)        default '0'                comment '删除标志（0存在 2删除）',
  create_time      datetime                                  comment '创建时间（删默认后按最早一条补位）',
  update_time      datetime                                  comment '更新时间',
  remark           varchar(500)   default null               comment '备注',
  primary key (address_id),
  key idx_member (member_id)
) engine=innodb default charset=utf8mb4 comment = '商城会员收货地址表';

-- 执行后自检
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mall_address'
 ORDER BY ORDINAL_POSITION;
