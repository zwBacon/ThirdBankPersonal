-- =====================================================================
-- 产品中心 · 字典值初始化（在 pdc 库执行）
-- 说明：
--   配置中心只统一维护“字典类型”，产品中心的字典值仍存放在产品中心库（pdc）；
--   本脚本幂等，可重复执行。
-- =====================================================================

INSERT INTO aurum_dict_type (type_code, type_name, description, category, is_system, enabled_flag, sort_order)
SELECT v.type_code, v.type_name, v.description, 'BUSINESS', 'FALSE', 'TRUE', v.sort_order
FROM (VALUES
    ('PRODUCT_STATUS',    '产品状态', '产品全生命周期状态', '10'),
    ('PRODUCT_CATEGORY',  '产品分类', '产品业务分类',       '20'),
    ('PRODUCT_RISK_LEVEL','风险等级', '产品风险等级',       '30'),
    ('PRODUCT_CURRENCY',  '币种',     '产品计价币种',       '40')
) AS v(type_code, type_name, description, sort_order)
WHERE NOT EXISTS (SELECT 1 FROM aurum_dict_type t WHERE t.type_code = v.type_code AND t.deleted_flag = '0');

INSERT INTO aurum_dict_item (type_code, item_code, item_label, item_value, sort_order, enabled_flag)
SELECT v.type_code, v.item_code, v.item_label, v.item_value, v.sort_order, 'TRUE'
FROM (VALUES
    ('PRODUCT_STATUS',    'DRAFT',      '草稿',   'DRAFT',      '10'),
    ('PRODUCT_STATUS',    'APPROVING',  '审批中', 'APPROVING',  '20'),
    ('PRODUCT_STATUS',    'ON_SHELF',   '在售',   'ON_SHELF',   '30'),
    ('PRODUCT_STATUS',    'OFF_SHELF',  '停售',   'OFF_SHELF',  '40'),
    ('PRODUCT_STATUS',    'EXPIRED',    '已到期', 'EXPIRED',    '50'),
    ('PRODUCT_CATEGORY',  'DEPOSIT',    '存款类', 'DEPOSIT',    '10'),
    ('PRODUCT_CATEGORY',  'WEALTH',     '理财类', 'WEALTH',     '20'),
    ('PRODUCT_CATEGORY',  'FUND',       '基金类', 'FUND',       '30'),
    ('PRODUCT_RISK_LEVEL','R1',         'R1 低风险', 'R1',      '10'),
    ('PRODUCT_RISK_LEVEL','R2',         'R2 中低风险','R2',     '20'),
    ('PRODUCT_RISK_LEVEL','R3',         'R3 中风险', 'R3',      '30'),
    ('PRODUCT_RISK_LEVEL','R4',         'R4 中高风险','R4',     '40'),
    ('PRODUCT_RISK_LEVEL','R5',         'R5 高风险', 'R5',      '50'),
    ('PRODUCT_CURRENCY',  'CNY',        '人民币', 'CNY',        '10'),
    ('PRODUCT_CURRENCY',  'USD',        '美元',   'USD',        '20'),
    ('PRODUCT_CURRENCY',  'HKD',        '港币',   'HKD',        '30'),
    ('PRODUCT_CURRENCY',  'EUR',        '欧元',   'EUR',        '40')
) AS v(type_code, item_code, item_label, item_value, sort_order)
WHERE NOT EXISTS (
    SELECT 1 FROM aurum_dict_item i
    WHERE i.type_code = v.type_code AND i.item_code = v.item_code AND i.deleted_flag = '0'
);
