CREATE TABLE IF NOT EXISTS platform_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    seat_limit INT NOT NULL DEFAULT 5,
    store_limit INT NOT NULL DEFAULT 1,
    storage_gb INT NOT NULL DEFAULT 2,
    sms_quota INT NOT NULL DEFAULT 200,
    api_quota INT NOT NULL DEFAULT 10000,
    price_month DECIMAL(12,2) NOT NULL DEFAULT 0,
    price_year DECIMAL(12,2) NOT NULL DEFAULT 0,
    trial_days INT NOT NULL DEFAULT 14,
    status TINYINT NOT NULL DEFAULT 1,
    is_default TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台套餐';

CREATE TABLE IF NOT EXISTS platform_tenant (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_code VARCHAR(32) NOT NULL,
    name VARCHAR(100) NOT NULL,
    industry VARCHAR(32) NOT NULL DEFAULT '综合回收',
    contact VARCHAR(50),
    phone VARCHAR(20),
    plan_id BIGINT,
    status VARCHAR(16) NOT NULL DEFAULT 'TRIAL',
    expire_at DATETIME,
    seat_limit INT NOT NULL DEFAULT 5,
    store_limit INT NOT NULL DEFAULT 1,
    storage_gb INT NOT NULL DEFAULT 2,
    sms_quota INT NOT NULL DEFAULT 200,
    api_quota INT NOT NULL DEFAULT 10000,
    used_seat INT NOT NULL DEFAULT 1,
    used_store INT NOT NULL DEFAULT 0,
    used_storage INT NOT NULL DEFAULT 0,
    used_sms INT NOT NULL DEFAULT 0,
    used_api INT NOT NULL DEFAULT 0,
    admin_username VARCHAR(50),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_code (tenant_code),
    KEY idx_status_expire (status, expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租户';

CREATE TABLE IF NOT EXISTS platform_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    role VARCHAR(20) NOT NULL DEFAULT 'PLATFORM_ADMIN',
    status TINYINT NOT NULL DEFAULT 1,
    last_login_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_platform_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台账号';

CREATE TABLE IF NOT EXISTS platform_bill (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    bill_no VARCHAR(40) NOT NULL,
    tenant_id BIGINT NOT NULL,
    tenant_name VARCHAR(100),
    period VARCHAR(7) NOT NULL,
    plan_name VARCHAR(50),
    amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'UNPAID',
    pay_method VARCHAR(30),
    paid_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_bill_no (bill_no),
    KEY idx_tenant_period (tenant_id, period),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台账单';

CREATE TABLE IF NOT EXISTS platform_announcement (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(120) NOT NULL,
    content TEXT,
    target_type VARCHAR(16) NOT NULL DEFAULT 'ALL',
    target_value VARCHAR(200),
    pinned TINYINT NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',
    publish_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台公告';

CREATE TABLE IF NOT EXISTS platform_audit (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    operator VARCHAR(50),
    module VARCHAR(50),
    action VARCHAR(50),
    detail VARCHAR(1000),
    ip VARCHAR(64),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_operator_time (operator, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台审计';

CREATE TABLE IF NOT EXISTS t_sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    role_code VARCHAR(30) NOT NULL DEFAULT 'TENANT_ADMIN',
    station_id BIGINT,
    status TINYINT NOT NULL DEFAULT 1,
    last_login_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_username (tenant_id, username),
    KEY idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租户账号';

CREATE TABLE IF NOT EXISTS t_station (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(80) NOT NULL,
    address VARCHAR(200),
    lng DECIMAL(10,6),
    lat DECIMAL(10,6),
    service_radius INT NOT NULL DEFAULT 5000,
    business_hours VARCHAR(50) DEFAULT '08:00-18:00',
    manager VARCHAR(50),
    phone VARCHAR(20),
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_tenant (tenant_id),
    KEY idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站点';

CREATE TABLE IF NOT EXISTS t_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    parent_id BIGINT NOT NULL DEFAULT 0,
    name VARCHAR(60) NOT NULL,
    level TINYINT NOT NULL DEFAULT 1,
    unit VARCHAR(10) NOT NULL DEFAULT 'kg',
    hazmat TINYINT NOT NULL DEFAULT 0,
    sort INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_tenant_parent (tenant_id, parent_id),
    KEY idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='品类';

CREATE TABLE IF NOT EXISTS t_price (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL DEFAULT 0,
    price DECIMAL(10,4) NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 1,
    status TINYINT NOT NULL DEFAULT 1,
    effective_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_price (tenant_id, station_id, category_id),
    KEY idx_tenant_category (tenant_id, category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='价格表';

CREATE TABLE IF NOT EXISTS t_member (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    nickname VARCHAR(50),
    phone VARCHAR(20),
    avatar VARCHAR(300),
    source VARCHAR(20) DEFAULT 'MINIAPP',
    station_id BIGINT,
    level VARCHAR(20) DEFAULT '普通',
    total_weight DECIMAL(12,2) NOT NULL DEFAULT 0,
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    points INT NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'NORMAL',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_tenant_phone (tenant_id, phone),
    KEY idx_tenant_created (tenant_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员';

CREATE TABLE IF NOT EXISTS t_collector (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    phone VARCHAR(20),
    station_id BIGINT,
    vehicle VARCHAR(30),
    categories VARCHAR(300),
    status TINYINT NOT NULL DEFAULT 1,
    credit_score INT NOT NULL DEFAULT 100,
    total_orders INT NOT NULL DEFAULT 0,
    total_weight DECIMAL(12,2) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_tenant_station (tenant_id, station_id),
    KEY idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='回收员';

CREATE TABLE IF NOT EXISTS t_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    order_no VARCHAR(32) NOT NULL,
    type VARCHAR(16) NOT NULL DEFAULT 'HOME',
    member_id BIGINT,
    station_id BIGINT,
    collector_id BIGINT,
    contact VARCHAR(50),
    phone VARCHAR(20),
    address VARCHAR(300),
    appointment_start DATETIME,
    appointment_end DATETIME,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING_ASSIGN',
    item_count INT NOT NULL DEFAULT 0,
    est_weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    total_weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    price_snapshot LONGTEXT,
    remark VARCHAR(500),
    source VARCHAR(20) DEFAULT 'ADMIN',
    cancel_reason VARCHAR(200),
    version INT NOT NULL DEFAULT 0,
    accepted_at DATETIME,
    completed_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_tenant_status (tenant_id, status),
    KEY idx_tenant_created (tenant_id, created_at),
    KEY idx_tenant_collector (tenant_id, collector_id),
    KEY idx_tenant_phone (tenant_id, phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单';

CREATE TABLE IF NOT EXISTS t_order_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    category_name VARCHAR(60),
    unit VARCHAR(10) DEFAULT 'kg',
    price DECIMAL(10,4) NOT NULL DEFAULT 0,
    estimated_weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    tare_weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    net_weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    deduct_rate DECIMAL(6,4) NOT NULL DEFAULT 0,
    amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    status VARCHAR(16) DEFAULT 'PENDING',
    KEY idx_tenant_order (tenant_id, order_id),
    KEY idx_tenant_category (tenant_id, category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单品类明细';

CREATE TABLE IF NOT EXISTS t_weighing (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    item_id BIGINT,
    order_no VARCHAR(32),
    category_name VARCHAR(60),
    gross_weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    tare_weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    net_weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    deduct_rate DECIMAL(6,4) NOT NULL DEFAULT 0,
    unit_price DECIMAL(10,4) NOT NULL DEFAULT 0,
    amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    source VARCHAR(16) DEFAULT 'MANUAL',
    photos VARCHAR(1000),
    signature VARCHAR(500),
    operator VARCHAR(50),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_tenant_order (tenant_id, order_id),
    KEY idx_tenant_created (tenant_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='称重记录';

CREATE TABLE IF NOT EXISTS t_wallet (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    owner_type VARCHAR(16) NOT NULL,
    owner_id BIGINT NOT NULL,
    owner_name VARCHAR(50),
    balance DECIMAL(12,2) NOT NULL DEFAULT 0,
    frozen DECIMAL(12,2) NOT NULL DEFAULT 0,
    total_income DECIMAL(12,2) NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wallet (tenant_id, owner_type, owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='钱包';

CREATE TABLE IF NOT EXISTS t_wallet_txn (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    wallet_id BIGINT NOT NULL,
    txn_no VARCHAR(40) NOT NULL,
    type VARCHAR(20) NOT NULL,
    amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    balance_after DECIMAL(12,2) NOT NULL DEFAULT 0,
    ref_type VARCHAR(20),
    ref_id BIGINT,
    remark VARCHAR(200),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_tenant_wallet (tenant_id, wallet_id),
    KEY idx_tenant_created (tenant_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='钱包流水';

CREATE TABLE IF NOT EXISTS t_withdraw (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    withdraw_no VARCHAR(40) NOT NULL,
    owner_type VARCHAR(16) NOT NULL,
    owner_id BIGINT NOT NULL,
    owner_name VARCHAR(50),
    amount DECIMAL(12,2) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    account_info VARCHAR(200),
    reject_reason VARCHAR(200),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at DATETIME,
    KEY idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='提现单';

CREATE TABLE IF NOT EXISTS t_stock (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    category_name VARCHAR(60),
    in_weight DECIMAL(12,2) NOT NULL DEFAULT 0,
    packed_weight DECIMAL(12,2) NOT NULL DEFAULT 0,
    out_weight DECIMAL(12,2) NOT NULL DEFAULT 0,
    available_weight DECIMAL(12,2) NOT NULL DEFAULT 0,
    in_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    avg_cost DECIMAL(12,4) NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_stock (tenant_id, station_id, category_id),
    KEY idx_tenant_station (tenant_id, station_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='库存台账';

CREATE TABLE IF NOT EXISTS t_inbound (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    inbound_no VARCHAR(32) NOT NULL,
    station_id BIGINT,
    category_id BIGINT,
    category_name VARCHAR(60),
    source_type VARCHAR(20),
    source_no VARCHAR(32),
    weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    unit_price DECIMAL(10,4) NOT NULL DEFAULT 0,
    amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'NORMAL',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_tenant_created (tenant_id, created_at),
    KEY idx_tenant_source (tenant_id, source_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='入库单';

CREATE TABLE IF NOT EXISTS t_batch (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    batch_no VARCHAR(32) NOT NULL,
    station_id BIGINT,
    category_id BIGINT,
    category_name VARCHAR(60),
    weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    sold_weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    avg_cost DECIMAL(12,4) NOT NULL DEFAULT 0,
    cost_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    profit_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    packer VARCHAR(50),
    photos VARCHAR(1000),
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_batch_no (batch_no),
    KEY idx_tenant_status (tenant_id, status),
    KEY idx_tenant_station (tenant_id, station_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='打包批次';

CREATE TABLE IF NOT EXISTS t_customer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(16) NOT NULL DEFAULT 'SCRAP',
    credit_code VARCHAR(40),
    contact VARCHAR(50),
    phone VARCHAR(20),
    address VARCHAR(200),
    settle_type VARCHAR(16) DEFAULT 'CASH',
    credit_days INT NOT NULL DEFAULT 0,
    credit_limit DECIMAL(14,2) NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_tenant_type (tenant_id, type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客户/供应商/渠道商';

CREATE TABLE IF NOT EXISTS t_sales (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    sales_no VARCHAR(32) NOT NULL,
    customer_id BIGINT,
    customer_name VARCHAR(100),
    station_id BIGINT,
    batch_id BIGINT,
    batch_no VARCHAR(32),
    category_name VARCHAR(60),
    weight DECIMAL(10,2) NOT NULL DEFAULT 0,
    price DECIMAL(10,4) NOT NULL DEFAULT 0,
    amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    freight DECIMAL(12,2) NOT NULL DEFAULT 0,
    cost_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    profit DECIMAL(14,2) NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'CREATED',
    sold_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sales_no (sales_no),
    KEY idx_tenant_created (tenant_id, created_at),
    KEY idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='销售单';

CREATE TABLE IF NOT EXISTS t_sys_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    config_key VARCHAR(80) NOT NULL,
    config_value TEXT,
    group_name VARCHAR(30) DEFAULT '基础设置',
    remark VARCHAR(200),
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_config (tenant_id, config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统参数';

CREATE TABLE IF NOT EXISTS t_audit (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    operator VARCHAR(50),
    module VARCHAR(50),
    action VARCHAR(50),
    detail VARCHAR(1000),
    ip VARCHAR(64),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_tenant_time (tenant_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租户审计';
