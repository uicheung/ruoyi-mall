-- ------------------------------------------------------------
-- 需求3：收货后退款（仅退款 / 退货退款）— mall_aftersale 表结构升级
-- 变更：增加 type / refund_amount / refund_status，增加 idx_order_status
--       索引，以及防重复申请的生成列 active_flag + 唯一索引 uk_order_active。
--
-- 【幂等安全版】本脚本可重复执行：
--   - 列/索引已存在则自动跳过，不报错；
--   - 若存在「同一订单多条未删除售后单」的脏数据，自动跳过唯一索引并
--     输出提示（不会让整个脚本失败），清理脏数据后重跑本脚本即可补建；
--   - MySQL < 5.7 不支持生成列，自动跳过 active_flag/唯一索引并输出提示
--     （此时防重复走应用层 Redis 分布式锁，见 backend.md §4.7 / plan.md §3）。
--
-- 口径与约束：
--   1) type 默认 RETURN_REFUND，兼容历史退货单；老客户端不传 type 亦按退货退款处理。
--   2) refund_amount 可空，NULL 表示按订单实付（pay_amount）全额退款。
--   3) refund_status 资金状态（0未退/1成功/2失败），与订单 status 解耦；
--      审核同意写 1，拒绝保持 0；2 保留供支付渠道失败回填。
--   4) 防重复（B3）：生成列 active_flag 在 del_flag='0'（未删除）时为 1，
--      否则为 NULL；MySQL 唯一索引允许多个 NULL，故软删单可多次存在，
--      但未删除售后单每订单至多一条，DB 层硬阻断并发双申请。
--   5) 执行前请备份 mall_aftersale；建议在业务低峰执行。
-- ------------------------------------------------------------

DELIMITER $$

DROP PROCEDURE IF EXISTS `proc_upgrade_mall_aftersale` $$
CREATE PROCEDURE `proc_upgrade_mall_aftersale`()
BEGIN
    DECLARE v_col   INT DEFAULT 0;
    DECLARE v_idx   INT DEFAULT 0;
    DECLARE v_dup   INT DEFAULT 0;
    DECLARE v_ver   VARCHAR(20);
    DECLARE v_major INT DEFAULT 0;
    DECLARE v_minor INT DEFAULT 0;

    SELECT VERSION() INTO v_ver;
    -- 取主/次版本号做数值比较，避免 '10.x' 与 '5.7' 字符串比较误判
    SET v_major = CAST(SUBSTRING_INDEX(v_ver, '.', 1) AS UNSIGNED);
    SET v_minor = CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(v_ver, '.', 2), '.', -1) AS UNSIGNED);

    -- ---------- 1. type ----------
    SELECT COUNT(*) INTO v_col
      FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE()
       AND TABLE_NAME = 'mall_aftersale' AND COLUMN_NAME = 'type';
    IF v_col = 0 THEN
        ALTER TABLE mall_aftersale
          ADD COLUMN type char(16) NOT NULL DEFAULT 'RETURN_REFUND'
              COMMENT '退款类型 ONLY_REFUND仅退款 RETURN_REFUND退货退款' AFTER reason;
        SELECT 'ADDED column type' AS msg;
    ELSE
        SELECT 'SKIP column type (exists)' AS msg;
    END IF;

    -- ---------- 2. refund_amount ----------
    SELECT COUNT(*) INTO v_col
      FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE()
       AND TABLE_NAME = 'mall_aftersale' AND COLUMN_NAME = 'refund_amount';
    IF v_col = 0 THEN
        ALTER TABLE mall_aftersale
          ADD COLUMN refund_amount decimal(10,2) DEFAULT NULL
              COMMENT '退款金额（NULL表示按订单实付全额）' AFTER type;
        SELECT 'ADDED column refund_amount' AS msg;
    ELSE
        SELECT 'SKIP column refund_amount (exists)' AS msg;
    END IF;

    -- ---------- 3. refund_status ----------
    SELECT COUNT(*) INTO v_col
      FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE()
       AND TABLE_NAME = 'mall_aftersale' AND COLUMN_NAME = 'refund_status';
    IF v_col = 0 THEN
        ALTER TABLE mall_aftersale
          ADD COLUMN refund_status tinyint NOT NULL DEFAULT 0
              COMMENT '资金状态 0未退款 1退款成功 2退款失败' AFTER refund_amount;
        SELECT 'ADDED column refund_status' AS msg;
    ELSE
        SELECT 'SKIP column refund_status (exists)' AS msg;
    END IF;

    -- ---------- 4. 普通索引 idx_order_status ----------
    SELECT COUNT(*) INTO v_idx
      FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE()
       AND TABLE_NAME = 'mall_aftersale' AND INDEX_NAME = 'idx_order_status';
    IF v_idx = 0 THEN
        ALTER TABLE mall_aftersale ADD KEY idx_order_status (order_id, status);
        SELECT 'ADDED index idx_order_status' AS msg;
    ELSE
        SELECT 'SKIP index idx_order_status (exists)' AS msg;
    END IF;

    -- ---------- 5. 生成列 active_flag（MySQL 5.7+）与唯一索引 ----------
    -- 版本检查：仅 5.7 及以上支持 GENERATED ALWAYS ... STORED
    IF v_major > 5 OR (v_major = 5 AND v_minor >= 7) THEN
        SELECT COUNT(*) INTO v_col
          FROM information_schema.COLUMNS
         WHERE TABLE_SCHEMA = DATABASE()
           AND TABLE_NAME = 'mall_aftersale' AND COLUMN_NAME = 'active_flag';
        IF v_col = 0 THEN
            ALTER TABLE mall_aftersale
              ADD COLUMN active_flag tinyint GENERATED ALWAYS AS (
                    CASE WHEN del_flag = '0' THEN 1 ELSE NULL END
                  ) STORED COMMENT '未删除售后单标记（防重复申请，1=有效 NULL=已删）' AFTER remark;
            SELECT 'ADDED generated column active_flag' AS msg;
        ELSE
            SELECT 'SKIP generated column active_flag (exists)' AS msg;
        END IF;

        -- 唯一索引前先自检重复脏数据：同一订单多条未删除售后单
        SELECT COUNT(*) INTO v_dup FROM (
            SELECT order_id FROM mall_aftersale
             WHERE del_flag = '0'
             GROUP BY order_id HAVING COUNT(*) > 1
        ) d;
        IF v_dup > 0 THEN
            SELECT CONCAT('WARN: 发现 ', v_dup,
                          ' 个订单存在多条未删除售后单，已跳过唯一索引 uk_order_active；'
                          '请清理脏数据后重跑本脚本。') AS msg;
        ELSE
            SELECT COUNT(*) INTO v_idx
              FROM information_schema.STATISTICS
             WHERE TABLE_SCHEMA = DATABASE()
               AND TABLE_NAME = 'mall_aftersale' AND INDEX_NAME = 'uk_order_active';
            IF v_idx = 0 THEN
                ALTER TABLE mall_aftersale ADD UNIQUE KEY uk_order_active (order_id, active_flag);
                SELECT 'ADDED unique index uk_order_active' AS msg;
            ELSE
                SELECT 'SKIP unique index uk_order_active (exists)' AS msg;
            END IF;
        END IF;
    ELSE
        SELECT CONCAT('WARN: MySQL 版本 ', v_ver,
                      ' < 5.7，已跳过生成列与唯一索引；防重复请走 Redis 分布式锁方案。') AS msg;
    END IF;

END $$

DELIMITER ;

-- 执行升级过程
CALL proc_upgrade_mall_aftersale();

-- 清理过程（保留不影响，重复执行会先 DROP）
DROP PROCEDURE IF EXISTS `proc_upgrade_mall_aftersale`;

-- ---------- 执行后自检：回显最终列结构 ----------
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, EXTRA
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE()
   AND TABLE_NAME = 'mall_aftersale'
 ORDER BY ORDINAL_POSITION;
