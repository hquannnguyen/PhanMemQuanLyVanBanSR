-- V7__add_continuous_alert_configs.sql
ALTER TABLE alert_configs ADD COLUMN continuous_notify BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE alert_configs ADD COLUMN notify_interval VARCHAR(50) NOT NULL DEFAULT '1d';
