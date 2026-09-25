SET MODE MySQL;

CREATE TABLE t_window_group (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_name VARCHAR(100) NOT NULL,
    group_code VARCHAR(50) UNIQUE NOT NULL,
    description VARCHAR(500),
    hall_name VARCHAR(100),
    sort_order INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE t_device (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_code VARCHAR(100) UNIQUE NOT NULL,
    device_name VARCHAR(200),
    screen_spec VARCHAR(100),
    hall_name VARCHAR(100),
    window_group_id BIGINT,
    hardware_spec CLOB,
    status TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE t_business_tag (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tag_name VARCHAR(100) NOT NULL,
    tag_code VARCHAR(50) UNIQUE NOT NULL,
    tag_color VARCHAR(20) DEFAULT '#409EFF',
    description VARCHAR(500),
    sort_order INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE t_device_tag (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_device_tag (device_id, tag_id)
);

CREATE TABLE t_window_change_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT NOT NULL,
    device_code VARCHAR(100) NOT NULL,
    old_window_group_id BIGINT,
    old_window_group_name VARCHAR(100),
    new_window_group_id BIGINT,
    new_window_group_name VARCHAR(100),
    change_reason VARCHAR(500),
    operator VARCHAR(100),
    change_type VARCHAR(32) NOT NULL DEFAULT 'NORMAL',
    emergency_event_id BIGINT,
    emergency_event_no VARCHAR(50),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE t_emergency_event (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_no VARCHAR(50) NOT NULL,
    stop_window_group_id BIGINT NOT NULL,
    stop_window_group_name VARCHAR(100) NOT NULL,
    backup_window_group_id BIGINT NOT NULL,
    backup_window_group_name VARCHAR(100) NOT NULL,
    start_reason VARCHAR(500),
    operator VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    takeover_count INT NOT NULL DEFAULT 0,
    not_takeover_count INT NOT NULL DEFAULT 0,
    restored_count INT NOT NULL DEFAULT 0,
    conflict_count INT NOT NULL DEFAULT 0,
    retain_manual_confirmed TINYINT NOT NULL DEFAULT 0,
    activated_at DATETIME,
    rolled_back_at DATETIME,
    completed_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_event_no (event_no)
);

CREATE TABLE t_emergency_device (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    emergency_event_id BIGINT NOT NULL,
    device_id BIGINT NOT NULL,
    device_code VARCHAR(100) NOT NULL,
    device_name VARCHAR(200),
    origin_group_id BIGINT,
    origin_group_name VARCHAR(100),
    backup_group_id BIGINT NOT NULL,
    backup_group_name VARCHAR(100),
    current_group_id BIGINT,
    current_group_name VARCHAR(100),
    result VARCHAR(20) NOT NULL,
    remark VARCHAR(500),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_event_device (emergency_event_id, device_id)
);
