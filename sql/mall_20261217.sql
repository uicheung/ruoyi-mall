-- ----------------------------
-- H5 商城 · 后端 SQL 迁移脚本（许褚 / BE-02）
-- 依据：design/backend.md §3（八表 + 状态字典）、api.md §1~5 权限标识
-- 约定：mall_ 前缀、审计字段、del_flag(0正常/2删除)、ENGINE=InnoDB/utf8mb4
-- ----------------------------

-- ----------------------------
-- 1、商品类目表
-- ----------------------------
drop table if exists mall_category;
create table mall_category (
  category_id   bigint(20)      not null auto_increment    comment '类目ID',
  parent_id     bigint(20)      default 0                  comment '父类目ID（0=顶级）',
  category_name varchar(64)     not null                   comment '类目名称',
  order_num     int(4)          default 0                  comment '显示顺序',
  status        char(1)         default '0'                comment '状态（0正常 1停用）',
  del_flag      char(1)         default '0'                comment '删除标志（0存在 2删除）',
  create_by     varchar(64)     default ''                 comment '创建者',
  create_time   datetime                                   comment '创建时间',
  update_by     varchar(64)     default ''                 comment '更新者',
  update_time   datetime                                   comment '更新时间',
  remark        varchar(500)    default null               comment '备注',
  primary key (category_id),
  key idx_parent (parent_id),
  key idx_name (category_name)
) engine=innodb default charset=utf8mb4 comment = '商城商品类目表';

-- ----------------------------
-- 商品类目种子数据：6 个一级类目，供用户端类目展示，管理端可继续维护
-- ----------------------------
insert into mall_category(category_id, parent_id, category_name, order_num, status, del_flag, create_by, create_time, remark) values (1, 0, '数码电子', 1, '0', '0', 'admin', sysdate(), '种子数据');
insert into mall_category(category_id, parent_id, category_name, order_num, status, del_flag, create_by, create_time, remark) values (2, 0, '服饰鞋包', 2, '0', '0', 'admin', sysdate(), '种子数据');
insert into mall_category(category_id, parent_id, category_name, order_num, status, del_flag, create_by, create_time, remark) values (3, 0, '家居生活', 3, '0', '0', 'admin', sysdate(), '种子数据');
insert into mall_category(category_id, parent_id, category_name, order_num, status, del_flag, create_by, create_time, remark) values (4, 0, '食品生鲜', 4, '0', '0', 'admin', sysdate(), '种子数据');
insert into mall_category(category_id, parent_id, category_name, order_num, status, del_flag, create_by, create_time, remark) values (5, 0, '美妆个护', 5, '0', '0', 'admin', sysdate(), '种子数据');
insert into mall_category(category_id, parent_id, category_name, order_num, status, del_flag, create_by, create_time, remark) values (6, 0, '图书文娱', 6, '0', '0', 'admin', sysdate(), '种子数据');

-- ----------------------------
-- 2、商品表（新建默认下架，库存独立在 mall_stock）
-- ----------------------------
drop table if exists mall_product;
create table mall_product (
  product_id    bigint(20)      not null auto_increment    comment '商品ID',
  category_id   bigint(20)      not null                   comment '类目ID',
  product_name  varchar(128)    not null                   comment '商品名称',
  sub_title     varchar(255)    default null               comment '副标题',
  price         decimal(10,2)   not null default 0.00      comment '单价',
  image         varchar(255)    default null               comment '主图URL',
  description   text                                       comment '商品描述',
  status        char(1)         default '1'                comment '状态（0上架 1下架，新建默认下架）',
  del_flag      char(1)         default '0'                comment '删除标志（0存在 2删除）',
  create_by     varchar(64)     default ''                 comment '创建者',
  create_time   datetime                                   comment '创建时间',
  update_by     varchar(64)     default ''                 comment '更新者',
  update_time   datetime                                   comment '更新时间',
  remark        varchar(500)    default null               comment '备注',
  primary key (product_id),
  key idx_category (category_id),
  key idx_status (status),
  key idx_name (product_name)
) engine=innodb default charset=utf8mb4 comment = '商城商品表';

-- ----------------------------
-- 3、会员表（与 sys_user 零外键、零数据共享）
-- ----------------------------
drop table if exists mall_member;
create table mall_member (
  member_id     bigint(20)      not null auto_increment    comment '会员ID',
  phone         varchar(20)     not null                   comment '手机号（登录账号）',
  password      varchar(100)    not null                   comment 'BCrypt 密码哈希',
  nick_name     varchar(64)     default null               comment '昵称',
  avatar        varchar(255)    default null               comment '头像',
  status        char(1)         default '0'                comment '状态（0正常 1停用）',
  login_ip      varchar(64)     default null               comment '最后登录IP',
  login_date    datetime                                   comment '最后登录时间',
  del_flag      char(1)         default '0'                comment '删除标志（0存在 2删除）',
  create_time   datetime                                   comment '创建时间',
  update_time   datetime                                   comment '更新时间',
  remark        varchar(500)    default null               comment '备注',
  primary key (member_id),
  unique key uk_phone (phone),
  key idx_status (status)
) engine=innodb default charset=utf8mb4 comment = '商城会员表';

-- ----------------------------
-- 4、订单主表
-- ----------------------------
drop table if exists mall_order;
create table mall_order (
  order_id          bigint(20)     not null auto_increment    comment '订单ID',
  order_no          varchar(32)    not null                   comment '订单号',
  member_id         bigint(20)     not null                   comment '归属会员ID',
  total_amount      decimal(10,2)  not null                   comment '订单总额',
  pay_amount        decimal(10,2)  not null                   comment '实付金额',
  receiver_name     varchar(64)    not null                   comment '收货人',
  receiver_phone    varchar(20)    not null                   comment '收货手机号',
  receiver_address  varchar(255)   not null                   comment '收货地址',
  status            char(1)        not null default '0'       comment '状态（0待支付 1待发货 2待收货 3已完成 4售后退货中 5已退货 6已取消/支付失败）',
  pay_time          datetime                                  comment '支付时间',
  deliver_time      datetime                                  comment '发货时间（计时起点）',
  receive_time      datetime                                  comment '收货时间',
  close_time        datetime                                  comment '关闭/取消时间',
  del_flag          char(1)        default '0'                comment '删除标志（0存在 2删除）',
  create_by         varchar(64)    default ''                 comment '创建者',
  create_time       datetime                                  comment '创建时间',
  update_by         varchar(64)    default ''                 comment '更新者',
  update_time       datetime                                  comment '更新时间',
  remark            varchar(500)   default null               comment '备注',
  primary key (order_id),
  unique key uk_order_no (order_no),
  key idx_member (member_id, create_time),
  key idx_status (status),
  key idx_deliver (deliver_time)
) engine=innodb default charset=utf8mb4 comment = '商城订单主表';

-- ----------------------------
-- 5、订单明细表
-- ----------------------------
drop table if exists mall_order_item;
create table mall_order_item (
  item_id       bigint(20)     not null auto_increment    comment '明细ID',
  order_id      bigint(20)     not null                   comment '订单ID',
  product_id    bigint(20)     not null                   comment '商品ID',
  product_name  varchar(128)   default null               comment '下单时商品名快照',
  price         decimal(10,2)  not null                   comment '下单时单价快照',
  quantity      int(11)        not null                   comment '数量',
  create_time   datetime                                  comment '创建时间',
  primary key (item_id),
  key idx_order (order_id),
  key idx_product (product_id)
) engine=innodb default charset=utf8mb4 comment = '商城订单明细表';

-- ----------------------------
-- 6、库存表（每商品一行，权威账；不缓存）
-- ----------------------------
drop table if exists mall_stock;
create table mall_stock (
  stock_id     bigint(20)     not null auto_increment    comment '库存ID',
  product_id   bigint(20)     not null                   comment '商品ID（1:1）',
  quantity     int(11)        not null default 0         comment '可用库存数量（>=0）',
  version      int(11)        not null default 0         comment '乐观锁版本',
  update_time  datetime                                  comment '更新时间',
  primary key (stock_id),
  unique key uk_product (product_id)
) engine=innodb default charset=utf8mb4 comment = '商城库存表';

-- ----------------------------
-- 7、库存流水表
-- ----------------------------
drop table if exists mall_stock_log;
create table mall_stock_log (
  log_id          bigint(20)     not null auto_increment    comment '流水ID',
  product_id      bigint(20)     not null                   comment '商品ID',
  order_id        bigint(20)     default null               comment '关联订单ID（手工调整可空）',
  change_type     char(1)        not null                   comment '变动类型（D扣减 R回退 M手工调整）',
  change_quantity int(11)        not null                   comment '变动数量（正/负）',
  before_quantity int(11)        not null                   comment '变动前库存',
  after_quantity  int(11)        not null                   comment '变动后库存',
  create_by       varchar(64)    default ''                 comment '创建者',
  create_time     datetime                                  comment '创建时间',
  remark          varchar(500)   default null               comment '备注',
  primary key (log_id),
  key idx_product (product_id, create_time),
  key idx_order (order_id)
) engine=innodb default charset=utf8mb4 comment = '商城库存流水表';

-- ----------------------------
-- 8、售后退货申请表（仅退货退款）
-- ----------------------------
drop table if exists mall_aftersale;
create table mall_aftersale (
  aftersale_id    bigint(20)     not null auto_increment    comment '售后ID',
  aftersale_no    varchar(32)    not null                   comment '售后单号',
  order_id        bigint(20)     not null                   comment '订单ID',
  member_id       bigint(20)     not null                   comment '申请人会员ID',
  reason          varchar(500)   not null                   comment '退货原因（必填）',
  status          char(1)        not null default '0'       comment '状态（0待审核 1同意 2不同意）',
  audit_by        varchar(64)    default null               comment '审核人（管理端 sys_user）',
  audit_time      datetime                                  comment '审核时间',
  del_flag        char(1)        default '0'                comment '删除标志（0存在 2删除）',
  create_time     datetime                                  comment '创建时间',
  update_time     datetime                                  comment '更新时间',
  remark          varchar(500)   default null               comment '备注',
  primary key (aftersale_id),
  unique key uk_aftersale_no (aftersale_no),
  key idx_order (order_id),
  key idx_member (member_id),
  key idx_status (status)
) engine=innodb default charset=utf8mb4 comment = '商城售后退货申请表';

-- ----------------------------
-- 菜单与权限：H5 商城管理（父菜单 + 子菜单 + 按钮）
-- ----------------------------
delete from sys_menu where menu_id between 2000 and 2099;
insert into sys_menu values('2000', 'H5商城', '0', '5', 'mall', null, '', '', 1, 0, 'M', '0', '0', '', 'shopping', 'admin', sysdate(), '', null, 'H5商城目录');
insert into sys_menu values('2001', '商品管理', '2000', '1', 'goods', 'mall/admin/goods/index', '', '', 1, 0, 'C', '0', '0', 'mall:product:list', 'shopping', 'admin', sysdate(), '', null, '商品管理菜单');
insert into sys_menu values('2002', '类目管理', '2000', '2', 'category', 'mall/admin/category/index', '', '', 1, 0, 'C', '0', '0', 'mall:category:list', 'shopping', 'admin', sysdate(), '', null, '类目管理菜单');
insert into sys_menu values('2003', '订单管理', '2000', '3', 'order', 'mall/admin/order/index', '', '', 1, 0, 'C', '0', '0', 'mall:order:list', 'shopping', 'admin', sysdate(), '', null, '订单管理菜单');
insert into sys_menu values('2004', '会员管理', '2000', '4', 'member', 'mall/admin/member/index', '', '', 1, 0, 'C', '0', '0', 'mall:member:list', 'shopping', 'admin', sysdate(), '', null, '会员管理菜单');
insert into sys_menu values('2005', '库存管理', '2000', '5', 'inventory', 'mall/admin/inventory/index', '', '', 1, 0, 'C', '0', '0', 'mall:stock:list', 'shopping', 'admin', sysdate(), '', null, '库存管理菜单');
insert into sys_menu values('2006', '退货审核', '2000', '6', 'aftersale', 'mall/admin/order/index', '', '', 1, 0, 'C', '0', '0', 'mall:aftersale:list', 'shopping', 'admin', sysdate(), '', null, '退货审核菜单');
-- 2007 支付开关：管理端无独立页面，支付成功/失败由用户端 Pay.vue 的 mode 开关驱动，故不建菜单。

-- 按钮权限
insert into sys_menu values('2010', '类目新增', '2002', '1', '#', '', '', '', 1, 0, 'F', '0', '0', 'mall:category:add', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2011', '类目修改', '2002', '2', '#', '', '', '', 1, 0, 'F', '0', '0', 'mall:category:edit', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2012', '类目删除', '2002', '3', '#', '', '', '', 1, 0, 'F', '0', '0', 'mall:category:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2020', '商品新增', '2001', '1', '#', '', '', '', 1, 0, 'F', '0', '0', 'mall:product:add', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2021', '商品修改', '2001', '2', '#', '', '', '', 1, 0, 'F', '0', '0', 'mall:product:edit', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2022', '商品删除', '2001', '3', '#', '', '', '', 1, 0, 'F', '0', '0', 'mall:product:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2030', '订单发货', '2003', '1', '#', '', '', '', 1, 0, 'F', '0', '0', 'mall:order:deliver', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2050', '库存调整', '2005', '1', '#', '', '', '', 1, 0, 'F', '0', '0', 'mall:stock:adjust', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2060', '退货审核操作', '2006', '1', '#', '', '', '', 1, 0, 'F', '0', '0', 'mall:aftersale:audit', '#', 'admin', sysdate(), '', null, '');

-- 授权超级管理员角色（role_id=1）拥有全部商城菜单
delete from sys_role_menu where role_id = 1 and menu_id between 2000 and 2099;
insert into sys_role_menu(role_id, menu_id) select 1, menu_id from sys_menu where menu_id between 2000 and 2099;

-- ----------------------------
-- 字典：订单/售后/商品/库存流水状态
-- ----------------------------
delete from sys_dict_type where dict_type like 'mall_%';
delete from sys_dict_data where dict_type like 'mall_%';

insert into sys_dict_type values('3001', '商城订单状态', 'mall_order_status', '0', 'admin', sysdate(), '', null, '商城订单状态字典');
insert into sys_dict_data values('300101', 1, '待支付',   '0', 'mall_order_status', '', 'info',    'N', '0', 'admin', sysdate(), '', null, '待支付');
insert into sys_dict_data values('300102', 2, '待发货',   '1', 'mall_order_status', '', 'warning', 'N', '0', 'admin', sysdate(), '', null, '待发货');
insert into sys_dict_data values('300103', 3, '待收货',   '2', 'mall_order_status', '', 'primary', 'N', '0', 'admin', sysdate(), '', null, '待收货');
insert into sys_dict_data values('300104', 4, '已完成',   '3', 'mall_order_status', '', 'success', 'N', '0', 'admin', sysdate(), '', null, '已完成');
insert into sys_dict_data values('300105', 5, '售后退货中','4', 'mall_order_status', '', 'warning', 'N', '0', 'admin', sysdate(), '', null, '售后退货中');
insert into sys_dict_data values('300106', 6, '已退货',   '5', 'mall_order_status', '', 'info',    'N', '0', 'admin', sysdate(), '', null, '已退货');
insert into sys_dict_data values('300107', 7, '已取消',   '6', 'mall_order_status', '', 'danger',  'N', '0', 'admin', sysdate(), '', null, '已取消');

insert into sys_dict_type values('3010', '商城售后状态', 'mall_aftersale_status', '0', 'admin', sysdate(), '', null, '商城售后状态字典');
insert into sys_dict_data values('301001', 1, '待审核', '0', 'mall_aftersale_status', '', 'warning', 'N', '0', 'admin', sysdate(), '', null, '待审核');
insert into sys_dict_data values('301002', 2, '同意',   '1', 'mall_aftersale_status', '', 'success', 'N', '0', 'admin', sysdate(), '', null, '同意');
insert into sys_dict_data values('301003', 3, '不同意', '2', 'mall_aftersale_status', '', 'danger',  'N', '0', 'admin', sysdate(), '', null, '不同意');

insert into sys_dict_type values('3020', '商城商品状态', 'mall_product_status', '0', 'admin', sysdate(), '', null, '商城商品状态字典');
insert into sys_dict_data values('302001', 1, '上架', '0', 'mall_product_status', '', 'success', 'N', '0', 'admin', sysdate(), '', null, '上架');
insert into sys_dict_data values('302002', 2, '下架', '1', 'mall_product_status', '', 'info',    'N', '0', 'admin', sysdate(), '', null, '下架');

insert into sys_dict_type values('3030', '商城库存流水类型', 'mall_stock_change_type', '0', 'admin', sysdate(), '', null, '商城库存流水类型字典');
insert into sys_dict_data values('303001', 1, '扣减',     'D', 'mall_stock_change_type', '', 'danger',  'N', '0', 'admin', sysdate(), '', null, '扣减');
insert into sys_dict_data values('303002', 2, '回退',     'R', 'mall_stock_change_type', '', 'success', 'N', '0', 'admin', sysdate(), '', null, '回退');
insert into sys_dict_data values('303003', 3, '手工调整', 'M', 'mall_stock_change_type', '', 'info',    'N', '0', 'admin', sysdate(), '', null, '手工调整');
