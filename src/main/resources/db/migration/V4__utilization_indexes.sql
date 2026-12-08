-- speed up the utilization lookups
CREATE INDEX idx_utilization_operator ON utilization_record (operator_name);
CREATE INDEX idx_asset_status ON asset (status);
