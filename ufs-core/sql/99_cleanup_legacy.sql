-- =====================================================================
-- 配置中心 · 历史遗留对象清理（在配置中心库执行，可选）
-- 说明：
--   本阶段只落地 配置中心 + 产品中心，以下为旧 IAM 骨架与未纳入范围的表，
--   执行后会删除，请确认无历史数据依赖后再运行。
-- =====================================================================

-- 旧 IAM 用户骨架
DROP TABLE IF EXISTS sys_user CASCADE;

-- 旧配置中心草稿中未纳入本期范围的表
DROP TABLE IF EXISTS aurum_user_session CASCADE;
DROP TABLE IF EXISTS aurum_user_permission_exception CASCADE;
DROP TABLE IF EXISTS aurum_user_org CASCADE;
DROP TABLE IF EXISTS aurum_role_data_scope CASCADE;
DROP TABLE IF EXISTS aurum_role_field_permission CASCADE;
DROP TABLE IF EXISTS aurum_role_mutex CASCADE;
DROP TABLE IF EXISTS aurum_role_template CASCADE;
DROP TABLE IF EXISTS aurum_permission_reference CASCADE;
DROP TABLE IF EXISTS aurum_permission_resource_version CASCADE;
DROP TABLE IF EXISTS aurum_permission_resource CASCADE;
DROP TABLE IF EXISTS aurum_dict_mapping CASCADE;
DROP TABLE IF EXISTS aurum_field_meta CASCADE;
DROP TABLE IF EXISTS aurum_file_access_log CASCADE;
DROP TABLE IF EXISTS aurum_file_link CASCADE;
DROP TABLE IF EXISTS aurum_file CASCADE;
DROP TABLE IF EXISTS aurum_message_send_record CASCADE;
DROP TABLE IF EXISTS aurum_message_template_version CASCADE;
DROP TABLE IF EXISTS aurum_message_template CASCADE;
DROP TABLE IF EXISTS aurum_remind_rule CASCADE;
