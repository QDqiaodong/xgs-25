SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS t_window_group (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_name VARCHAR(100) NOT NULL COMMENT '窗口分组名称',
    group_code VARCHAR(50) UNIQUE NOT NULL COMMENT '分组编码',
    description VARCHAR(500) DEFAULT NULL COMMENT '分组描述',
    hall_name VARCHAR(100) DEFAULT NULL COMMENT '所属政务大厅',
    sort_order INT DEFAULT 0 COMMENT '排序号',
    status TINYINT DEFAULT 1 COMMENT '状态：0禁用，1启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_group_code (group_code),
    INDEX idx_hall_name (hall_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='窗口分组表';

CREATE TABLE IF NOT EXISTS t_device (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_code VARCHAR(100) UNIQUE NOT NULL COMMENT '设备编号',
    device_name VARCHAR(200) DEFAULT NULL COMMENT '设备名称',
    screen_spec VARCHAR(100) DEFAULT NULL COMMENT '屏幕规格',
    hall_name VARCHAR(100) DEFAULT NULL COMMENT '所属政务大厅',
    window_group_id BIGINT DEFAULT NULL COMMENT '所属窗口分组ID',
    hardware_spec TEXT DEFAULT NULL COMMENT '硬件规格JSON',
    status TINYINT DEFAULT 1 COMMENT '状态：0离线，1在线',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_device_code (device_code),
    INDEX idx_window_group_id (window_group_id),
    INDEX idx_hall_name (hall_name),
    FOREIGN KEY (window_group_id) REFERENCES t_window_group(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备表';

CREATE TABLE IF NOT EXISTS t_business_tag (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tag_name VARCHAR(100) NOT NULL COMMENT '标签名称',
    tag_code VARCHAR(50) UNIQUE NOT NULL COMMENT '标签编码',
    tag_color VARCHAR(20) DEFAULT '#409EFF' COMMENT '标签颜色',
    description VARCHAR(500) DEFAULT NULL COMMENT '标签描述',
    sort_order INT DEFAULT 0 COMMENT '排序号',
    status TINYINT DEFAULT 1 COMMENT '状态：0禁用，1启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_tag_code (tag_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务备注标签表';

CREATE TABLE IF NOT EXISTS t_device_tag (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT NOT NULL COMMENT '设备ID',
    tag_id BIGINT NOT NULL COMMENT '标签ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_device_tag (device_id, tag_id),
    INDEX idx_device_id (device_id),
    INDEX idx_tag_id (tag_id),
    FOREIGN KEY (device_id) REFERENCES t_device(id) ON DELETE CASCADE,
    FOREIGN KEY (tag_id) REFERENCES t_business_tag(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备标签关联表';

CREATE TABLE IF NOT EXISTS t_window_change_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT NOT NULL COMMENT '设备ID',
    device_code VARCHAR(100) NOT NULL COMMENT '设备编号',
    old_window_group_id BIGINT DEFAULT NULL COMMENT '变更前窗口分组ID',
    old_window_group_name VARCHAR(100) DEFAULT NULL COMMENT '变更前窗口分组名称',
    new_window_group_id BIGINT DEFAULT NULL COMMENT '变更后窗口分组ID',
    new_window_group_name VARCHAR(100) DEFAULT NULL COMMENT '变更后窗口分组名称',
    change_reason VARCHAR(500) DEFAULT NULL COMMENT '变更原因',
    operator VARCHAR(100) DEFAULT NULL COMMENT '操作人',
    change_type VARCHAR(32) NOT NULL DEFAULT 'NORMAL' COMMENT '变更类型：NORMAL普通变更，EMERGENCY_TAKEOVER应急接管，EMERGENCY_ROLLBACK应急回切，MANUAL_EVENT事件期间人工调整',
    emergency_event_id BIGINT DEFAULT NULL COMMENT '关联应急事件ID',
    emergency_event_no VARCHAR(50) DEFAULT NULL COMMENT '关联应急事件编号',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '变更时间',
    INDEX idx_device_id (device_id),
    INDEX idx_created_at (created_at),
    INDEX idx_change_type (change_type),
    INDEX idx_emergency_event_id (emergency_event_id),
    FOREIGN KEY (device_id) REFERENCES t_device(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='窗口变更台账表';

CREATE TABLE IF NOT EXISTS t_emergency_event (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_no VARCHAR(50) NOT NULL COMMENT '应急事件编号',
    stop_window_group_id BIGINT NOT NULL COMMENT '停办窗口分组ID',
    stop_window_group_name VARCHAR(100) NOT NULL COMMENT '停办分组名称（启用时快照）',
    backup_window_group_id BIGINT NOT NULL COMMENT '备用窗口分组ID',
    backup_window_group_name VARCHAR(100) NOT NULL COMMENT '备用分组名称（启用时快照）',
    start_reason VARCHAR(500) DEFAULT NULL COMMENT '开始原因：装修、断电、临时管控等',
    operator VARCHAR(100) DEFAULT NULL COMMENT '创建/操作人',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING待启用，ACTIVE进行中，CONFIRMING待确认冲突，COMPLETED已完成',
    takeover_count INT NOT NULL DEFAULT 0 COMMENT '成功接管台数',
    not_takeover_count INT NOT NULL DEFAULT 0 COMMENT '未接管（离线等）台数',
    restored_count INT NOT NULL DEFAULT 0 COMMENT '回切已恢复台数',
    conflict_count INT NOT NULL DEFAULT 0 COMMENT '冲突保留台数',
    retain_manual_confirmed TINYINT NOT NULL DEFAULT 0 COMMENT '是否已确认保留人工调整：0否，1是',
    activated_at DATETIME DEFAULT NULL COMMENT '启用时间',
    rolled_back_at DATETIME DEFAULT NULL COMMENT '回切时间',
    completed_at DATETIME DEFAULT NULL COMMENT '完成时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_event_no (event_no),
    INDEX idx_status (status),
    INDEX idx_stop_group (stop_window_group_id),
    INDEX idx_backup_group (backup_window_group_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='窗口停办应急接管事件表';

CREATE TABLE IF NOT EXISTS t_emergency_device (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    emergency_event_id BIGINT NOT NULL COMMENT '应急事件ID',
    device_id BIGINT NOT NULL COMMENT '设备ID',
    device_code VARCHAR(100) NOT NULL COMMENT '设备编号快照',
    device_name VARCHAR(200) DEFAULT NULL COMMENT '设备名称快照',
    origin_group_id BIGINT DEFAULT NULL COMMENT '接管前分组ID快照',
    origin_group_name VARCHAR(100) DEFAULT NULL COMMENT '接管前分组名称快照',
    backup_group_id BIGINT NOT NULL COMMENT '备用分组ID快照',
    backup_group_name VARCHAR(100) DEFAULT NULL COMMENT '备用分组名称快照',
    current_group_id BIGINT DEFAULT NULL COMMENT '结果确认时设备所在分组ID',
    current_group_name VARCHAR(100) DEFAULT NULL COMMENT '结果确认时设备所在分组名称',
    result VARCHAR(20) NOT NULL COMMENT '逐台结果：NOT_TAKEOVER未接管，TAKEOVER接管成功，RESTORED已恢复，CONFLICT冲突保留',
    remark VARCHAR(500) DEFAULT NULL COMMENT '备注（离线未接管/人工调整保留等）',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_event_device (emergency_event_id, device_id),
    INDEX idx_device_id (device_id),
    INDEX idx_emergency_event_id (emergency_event_id),
    INDEX idx_result (result)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应急接管逐台设备快照与结果表';
