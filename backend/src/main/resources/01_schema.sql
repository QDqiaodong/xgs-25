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
    active_emergency_event_id BIGINT DEFAULT NULL COMMENT '当前接管该设备的应急事件ID（NULL表示未被接管）',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_device_code (device_code),
    INDEX idx_window_group_id (window_group_id),
    INDEX idx_hall_name (hall_name),
    INDEX idx_active_emergency_event_id (active_emergency_event_id),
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
    change_type VARCHAR(20) NOT NULL DEFAULT 'MANUAL' COMMENT '变更类型：MANUAL人工变更，EMERGENCY_TAKEOVER应急接管，EMERGENCY_ROLLBACK应急回切',
    emergency_event_id BIGINT DEFAULT NULL COMMENT '关联应急事件ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '变更时间',
    INDEX idx_device_id (device_id),
    INDEX idx_created_at (created_at),
    INDEX idx_emergency_event_id (emergency_event_id),
    FOREIGN KEY (device_id) REFERENCES t_device(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='窗口变更台账表';

CREATE TABLE IF NOT EXISTS t_emergency_event (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_name VARCHAR(200) NOT NULL COMMENT '事件名称',
    suspended_group_id BIGINT NOT NULL COMMENT '停办分组ID',
    suspended_group_name VARCHAR(100) NOT NULL COMMENT '停办分组名称快照',
    backup_group_id BIGINT NOT NULL COMMENT '备用分组ID',
    backup_group_name VARCHAR(100) NOT NULL COMMENT '备用分组名称快照',
    reason VARCHAR(500) NOT NULL COMMENT '停办原因',
    operator VARCHAR(100) NOT NULL COMMENT '操作人',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT待启用，ACTIVE进行中，ROLLED_BACK已回切，COMPLETED已完成',
    conflict_confirmed TINYINT NOT NULL DEFAULT 0 COMMENT '冲突保留已确认：0否，1是',
    taken_count INT NOT NULL DEFAULT 0 COMMENT '成功接管设备数',
    not_taken_count INT NOT NULL DEFAULT 0 COMMENT '未接管设备数（离线）',
    restored_count INT NOT NULL DEFAULT 0 COMMENT '回切已恢复设备数',
    conflict_count INT NOT NULL DEFAULT 0 COMMENT '回切冲突保留设备数',
    activated_at DATETIME DEFAULT NULL COMMENT '启用时间',
    rolled_back_at DATETIME DEFAULT NULL COMMENT '回切时间',
    completed_at DATETIME DEFAULT NULL COMMENT '完成时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_status (status),
    INDEX idx_suspended_group_id (suspended_group_id),
    INDEX idx_backup_group_id (backup_group_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='窗口停办应急事件表';

CREATE TABLE IF NOT EXISTS t_emergency_event_device (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL COMMENT '应急事件ID',
    device_id BIGINT NOT NULL COMMENT '设备ID',
    device_code VARCHAR(100) NOT NULL COMMENT '设备编号快照',
    device_name VARCHAR(200) DEFAULT NULL COMMENT '设备名称快照',
    original_window_group_id BIGINT DEFAULT NULL COMMENT '接管前窗口分组ID快照',
    original_window_group_name VARCHAR(100) DEFAULT NULL COMMENT '接管前窗口分组名称快照',
    target_window_group_id BIGINT DEFAULT NULL COMMENT '接管目标分组ID快照',
    target_window_group_name VARCHAR(100) DEFAULT NULL COMMENT '接管目标分组名称快照',
    device_status TINYINT DEFAULT 1 COMMENT '启用时设备状态：0离线，1在线',
    takeover_result VARCHAR(20) NOT NULL COMMENT '逐台结果：TAKEN_OVER已接管，NOT_TAKEN_OFFLINE离线未接管，RESTORED已恢复，CONFLICT_KEPT冲突保留',
    restored_at DATETIME DEFAULT NULL COMMENT '恢复时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    active_takeover_device_id BIGINT GENERATED ALWAYS AS (IF(takeover_result = 'TAKEN_OVER', device_id, NULL)) STORED COMMENT '进行中接管占用标记（保证同一设备仅被一个进行中事件接管）',
    UNIQUE KEY uk_active_takeover (active_takeover_device_id),
    INDEX idx_event_id (event_id),
    INDEX idx_device_id (device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应急事件设备逐台快照表';
