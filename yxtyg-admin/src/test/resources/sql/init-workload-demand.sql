-- 测试环境初始化：工作量核定需求表 + 催办记录表

DROP TABLE IF EXISTS t_workload_reminder;
DROP TABLE IF EXISTS t_workload_demand;

CREATE TABLE t_workload_demand (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    demand_name VARCHAR(200) NOT NULL COMMENT '需求名称',
    demand_desc TEXT COMMENT '需求描述',
    product_manager VARCHAR(50) NOT NULL COMMENT '产品经理',
    system_name VARCHAR(100) NOT NULL COMMENT '归属系统',
    initial_workload DECIMAL(10,2) NOT NULL COMMENT '初核工作量（人天）',
    initial_amount DECIMAL(12,2) NOT NULL COMMENT '初核金额（元）',
    final_workload DECIMAL(10,2) DEFAULT NULL COMMENT '最终核定工作量（人天）',
    reduced_workload DECIMAL(10,2) DEFAULT NULL COMMENT '核减工作量（人天）',
    status VARCHAR(20) DEFAULT '待填写' COMMENT '状态：待填写/已填写/已核定',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_status (status),
    KEY idx_product_manager (product_manager),
    KEY idx_system_name (system_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作量核定需求主表';

CREATE TABLE t_workload_reminder (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    demand_id BIGINT NOT NULL COMMENT '需求ID',
    product_manager VARCHAR(50) NOT NULL COMMENT '产品经理',
    operator VARCHAR(50) NOT NULL COMMENT '催办人',
    reminder_time DATETIME NOT NULL COMMENT '催办时间',
    PRIMARY KEY (id),
    KEY idx_demand_id (demand_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作量核定催办记录表';

-- 插入演示数据（三种状态各至少1条）
INSERT INTO t_workload_demand (id, demand_name, demand_desc, product_manager, system_name, initial_workload, initial_amount, final_workload, reduced_workload, status, create_time) VALUES
(1, 'AI智能分析模块', '基于AI的工单智能分析功能', '张三', '一线体验官系统', 15.00, 15000.00, NULL, NULL, '待填写', '2026-05-01 10:00:00'),
(2, '数据看板优化', '优化数据看板的交互体验', '张三', '一线体验官系统', 10.00, 8000.00, 20.00, -10.00, '已填写', '2026-05-02 10:00:00'),
(3, '评审流程线上化', '将评审流程改为线上化操作', '李四', '工单管理系统', 8.00, 6000.00, 8.00, 0.00, '已核定', '2026-05-03 10:00:00'),
(4, '批量导出功能', '支持批量导出评审数据', '李四', '工单管理系统', 5.00, 4000.00, NULL, NULL, '待填写', '2026-05-04 10:00:00'),
(5, '消息通知中心', '统一的消息推送服务', '王五', '转培上报系统', 12.00, 12000.00, NULL, NULL, '待填写', '2026-05-05 10:00:00');
