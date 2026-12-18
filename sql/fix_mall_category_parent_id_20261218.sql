-- ============================================================
-- 修复用户端类目树接口 /mall/app/catalog/categories 返回空数组
-- 根因：存量类目 parent_id 错误地等于自身 category_id（自引用），
--       且无 parent_id=0 的根节点，导致 categoryTree 组装后为空。
-- 策略：将「正常、且 parent_id 自引用」的类目 parent_id 纠正为 0（顶级类目）。
-- 幂等：WHERE parent_id = category_id 限定只更新自引用行，重复执行影响行数为 0。
-- 日期：2026-12-18
-- ============================================================

-- 1) 修复前预览：确认将被修正的行（应仅包含自引用且正常的类目）
SELECT category_id,
       category_name,
       parent_id AS old_parent_id,
       0         AS new_parent_id,
       del_flag,
       status
FROM mall_category
WHERE del_flag = '0'
  AND parent_id = category_id;

-- 2) 备份原值（便于回滚）：仅记录本次会变更的行
DROP TABLE IF EXISTS bak_mall_category_parent_20261218;
CREATE TABLE bak_mall_category_parent_20261218 AS
SELECT category_id, parent_id, category_name, del_flag, status
FROM mall_category
WHERE del_flag = '0'
  AND parent_id = category_id;

-- 3) 幂等修复：自引用的正常类目置为顶级（parent_id = 0）
UPDATE mall_category
SET parent_id   = 0,
    update_time = SYSDATE()
WHERE del_flag = '0'
  AND parent_id = category_id;

-- 4) 修复后复核：应返回 0 行（表示已无自引用正常类目）；并列出全部顶级类目
SELECT 'REMAIN_SELF_REF' AS chk, COUNT(*) AS cnt
FROM mall_category
WHERE del_flag = '0'
  AND parent_id = category_id;

SELECT category_id, category_name, parent_id, order_num, status, del_flag
FROM mall_category
WHERE del_flag = '0'
  AND status = '0'
ORDER BY order_num ASC, category_id ASC;

-- 5) 回滚脚本（如需）：取消下方注释执行
-- UPDATE mall_category mc
-- JOIN bak_mall_category_parent_20261218 b ON mc.category_id = b.category_id
-- SET mc.parent_id = b.parent_id;
