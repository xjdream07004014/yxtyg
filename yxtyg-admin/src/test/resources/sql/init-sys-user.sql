-- 测试环境初始化：系统用户相关表

DROP TABLE IF EXISTS t_workload_reminder;
DROP TABLE IF EXISTS t_workload_demand;
DROP TABLE IF EXISTS t_sys_user;

CREATE TABLE t_sys_user (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    username VARCHAR(50) NOT NULL COMMENT '登录账号',
    real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
    password VARCHAR(100) NOT NULL COMMENT '密码（明文，培训项目简化）',
    role VARCHAR(30) NOT NULL COMMENT '角色：product_manager/dev_admin/sys_admin',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用,1-启用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_role (role),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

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
    product_manager VARCHAR(50) NOT NULL COMMENT '被催办的产品经理',
    operator VARCHAR(50) DEFAULT NULL COMMENT '催办人',
    reminder_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '催办时间',
    PRIMARY KEY (id),
    KEY idx_demand_id (demand_id),
    KEY idx_product_manager (product_manager)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='催办记录表';

-- 初始化演示数据
INSERT INTO t_sys_user (username, real_name, password, role, status) VALUES
('pm_zhangsan', '张三', '123456', 'product_manager', 1),
('dev_admin', '开发管理员', '123456', 'dev_admin', 1),
('sys_admin', '系统管理员', '123456', 'sys_admin', 1);
