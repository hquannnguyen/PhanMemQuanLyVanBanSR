-- V8__fix_alert_config_global_unique.sql
ALTER TABLE alert_configs DROP CONSTRAINT IF EXISTS uq_global_config;
CREATE UNIQUE INDEX uq_global_config ON alert_configs (config_type) WHERE config_type = 'GLOBAL';
