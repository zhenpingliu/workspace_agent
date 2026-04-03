CREATE TABLE IF NOT EXISTS wf_execution (
    request_id VARCHAR(64) NOT NULL,
    request_key VARCHAR(128) NULL,
    trace_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    current_stage VARCHAR(32) NOT NULL,
    failure_reason VARCHAR(1024) NULL,
    approval_deadline TIMESTAMP NULL,
    result_payload TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (request_id),
    UNIQUE KEY uk_wf_execution_request_key (request_key),
    KEY idx_wf_execution_status_updated (status, updated_at),
    KEY idx_wf_execution_trace (trace_id)
);

CREATE TABLE IF NOT EXISTS wf_stage_event (
    id BIGINT NOT NULL AUTO_INCREMENT,
    request_id VARCHAR(64) NOT NULL,
    trace_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(32) NOT NULL,
    stage VARCHAR(32) NOT NULL,
    attempt INT NOT NULL DEFAULT 1,
    status VARCHAR(32) NULL,
    error_code VARCHAR(64) NULL,
    error_message VARCHAR(1024) NULL,
    duration_ms BIGINT NULL,
    event_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    meta_json TEXT NULL,
    PRIMARY KEY (id),
    KEY idx_wf_stage_event_req_time (request_id, event_time),
    KEY idx_wf_stage_event_stage_time (stage, event_time)
);
