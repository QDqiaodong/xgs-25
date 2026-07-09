SET NAMES utf8mb4;

INSERT INTO t_window_group (group_name, group_code, description, hall_name, sort_order, status) VALUES
('社保窗口', 'SOCIAL_SECURITY', '社会保险业务办理窗口', '政务服务中心', 1, 1),
('不动产窗口', 'REAL_ESTATE', '不动产登记业务办理窗口', '政务服务中心', 2, 1),
('综合业务窗口', 'GENERAL', '综合业务办理窗口', '政务服务中心', 3, 1),
('税务窗口', 'TAX', '税务业务办理窗口', '政务服务中心', 4, 1),
('公安窗口', 'POLICE', '公安业务办理窗口', '政务服务中心', 5, 1);

INSERT INTO t_business_tag (tag_name, tag_code, tag_color, description, sort_order, status) VALUES
('社保窗口', 'SOCIAL_SECURITY', '#409EFF', '社会保险相关业务', 1, 1),
('不动产窗口', 'REAL_ESTATE', '#67C23A', '不动产登记相关业务', 2, 1),
('综合业务', 'GENERAL', '#E6A23C', '综合业务办理', 3, 1),
('税务业务', 'TAX', '#F56C6C', '税务申报缴纳业务', 4, 1),
('公安业务', 'POLICE', '#909399', '户籍身份证业务', 5, 1),
('公积金业务', 'HOUSING_FUND', '#B37FEB', '公积金业务办理', 6, 1);

INSERT INTO t_device (device_code, device_name, screen_spec, hall_name, window_group_id, hardware_spec, status) VALUES
('DEV-001', '自助填表机A01', '27寸触控屏', '政务服务中心', 1, '{"cpu":"i5-10400","memory":"8GB","storage":"256GB SSD"}', 1),
('DEV-002', '自助填表机A02', '27寸触控屏', '政务服务中心', 1, '{"cpu":"i5-10400","memory":"8GB","storage":"256GB SSD"}', 1),
('DEV-003', '自助填表机B01', '32寸触控屏', '政务服务中心', 2, '{"cpu":"i5-10400","memory":"16GB","storage":"512GB SSD"}', 1),
('DEV-004', '自助填表机B02', '32寸触控屏', '政务服务中心', 2, '{"cpu":"i5-10400","memory":"16GB","storage":"512GB SSD"}', 1),
('DEV-005', '自助填表机C01', '27寸触控屏', '政务服务中心', 3, '{"cpu":"i5-10400","memory":"8GB","storage":"256GB SSD"}', 1),
('DEV-006', '自助填表机C02', '27寸触控屏', '政务服务中心', 3, '{"cpu":"i5-10400","memory":"8GB","storage":"256GB SSD"}', 1),
('DEV-007', '自助填表机D01', '24寸触控屏', '政务服务中心', 4, '{"cpu":"i3-10100","memory":"8GB","storage":"256GB SSD"}', 1),
('DEV-008', '自助填表机E01', '27寸触控屏', '政务服务中心', 5, '{"cpu":"i5-10400","memory":"8GB","storage":"256GB SSD"}', 1);

INSERT INTO t_device_tag (device_id, tag_id) VALUES
(1, 1), (1, 6),
(2, 1),
(3, 2),
(4, 2),
(5, 3), (5, 1),
(6, 3),
(7, 4),
(8, 5);

INSERT INTO t_window_change_log (device_id, device_code, old_window_group_id, old_window_group_name, new_window_group_id, new_window_group_name, change_reason, operator) VALUES
(5, 'DEV-005', 1, '社保窗口', 3, '综合业务窗口', '业务调整', 'admin'),
(7, 'DEV-007', 3, '综合业务窗口', 4, '税务窗口', '窗口优化', 'admin');
