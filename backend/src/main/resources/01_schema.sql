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
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '变更时间',
    INDEX idx_device_id (device_id),
    INDEX idx_created_at (created_at),
    FOREIGN KEY (device_id) REFERENCES t_device(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='窗口变更台账表';
