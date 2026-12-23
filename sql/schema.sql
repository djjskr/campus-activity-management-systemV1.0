SET NAMES utf8mb4;
USE db_campus_activity;

DROP TABLE IF EXISTS activity_checkin;
DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS activity_registration;
DROP TABLE IF EXISTS activity_favorite;
DROP TABLE IF EXISTS activity;
DROP TABLE IF EXISTS announcement;
DROP TABLE IF EXISTS organizer_application;
DROP TABLE IF EXISTS operation_log;
DROP TABLE IF EXISTS activity_category;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户主键',
    username VARCHAR(50) NOT NULL COMMENT '登录用户名',
    password VARCHAR(100) NOT NULL COMMENT 'BCrypt密码哈希',
    real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
    student_id VARCHAR(30) NOT NULL COMMENT '学号/工号',
    college_club VARCHAR(100) DEFAULT NULL COMMENT '学院或社团',
    contact VARCHAR(50) NOT NULL COMMENT '联系方式',
    avatar_url VARCHAR(500) DEFAULT NULL COMMENT '头像访问地址',
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT/ORGANIZER/ADMIN',
    account_status VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '账号状态：NORMAL/DISABLED',
    token_version INT NOT NULL DEFAULT 0 COMMENT 'Token版本，修改密码或退出登录后递增',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    UNIQUE KEY uk_user_student_id (student_id),
    KEY idx_user_role (role),
    KEY idx_user_status (account_status),
    CONSTRAINT chk_user_role CHECK (role IN ('STUDENT', 'ORGANIZER', 'ADMIN')),
    CONSTRAINT chk_user_status CHECK (account_status IN ('NORMAL', 'DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统用户表';

CREATE TABLE organizer_application (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '申请主键',
    user_id BIGINT NOT NULL COMMENT '申请人用户ID',
    college_club VARCHAR(100) NOT NULL COMMENT '申请所属学院/社团',
    contact VARCHAR(50) NOT NULL COMMENT '申请联系方式',
    reason VARCHAR(500) NOT NULL COMMENT '申请理由',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '申请状态：PENDING/APPROVED/REJECTED',
    reject_reason VARCHAR(255) DEFAULT NULL COMMENT '驳回原因',
    reviewer_id BIGINT DEFAULT NULL COMMENT '审批人用户ID',
    reviewed_at DATETIME DEFAULT NULL COMMENT '审批时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_application_user (user_id, status),
    KEY idx_application_status (status, created_at),
    CONSTRAINT fk_application_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_application_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user (id),
    CONSTRAINT chk_application_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='组织者资格申请表';

CREATE TABLE activity_category (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类主键',
    name VARCHAR(50) NOT NULL COMMENT '分类名称',
    description VARCHAR(255) DEFAULT NULL COMMENT '分类说明',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_name (name),
    KEY idx_category_enabled (enabled, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='活动分类表';

CREATE TABLE activity (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '活动主键',
    title VARCHAR(50) NOT NULL COMMENT '活动标题',
    category_id BIGINT NOT NULL COMMENT '活动分类ID',
    organizer_id BIGINT NOT NULL COMMENT '发布组织者用户ID',
    description TEXT NOT NULL COMMENT '活动详情',
    location VARCHAR(100) NOT NULL COMMENT '活动地点',
    cover_url VARCHAR(500) DEFAULT NULL COMMENT '活动封面访问地址',
    start_time DATETIME NOT NULL COMMENT '活动开始时间',
    end_time DATETIME NOT NULL COMMENT '活动结束时间',
    capacity INT NOT NULL COMMENT '报名限额',
    status VARCHAR(20) NOT NULL DEFAULT 'REGISTRATION' COMMENT '状态：REGISTRATION/ONGOING/ENDED/CANCELED',
    cancel_reason VARCHAR(255) DEFAULT NULL COMMENT '取消原因',
    checkin_code VARCHAR(64) DEFAULT NULL COMMENT '当前有效签到码',
    checkin_code_expires_at DATETIME DEFAULT NULL COMMENT '签到码失效时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity_checkin_code (checkin_code),
    KEY idx_activity_category (category_id),
    KEY idx_activity_organizer (organizer_id, status),
    KEY idx_activity_status_time (status, start_time),
    CONSTRAINT fk_activity_category FOREIGN KEY (category_id) REFERENCES activity_category (id),
    CONSTRAINT fk_activity_organizer FOREIGN KEY (organizer_id) REFERENCES sys_user (id),
    CONSTRAINT chk_activity_status CHECK (status IN ('REGISTRATION', 'ONGOING', 'ENDED', 'CANCELED')),
    CONSTRAINT chk_activity_capacity CHECK (capacity BETWEEN 1 AND 5000),
    CONSTRAINT chk_activity_time CHECK (start_time < end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='活动表';

CREATE TABLE activity_registration (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '报名主键',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    user_id BIGINT NOT NULL COMMENT '报名用户ID',
    sign_name VARCHAR(50) NOT NULL COMMENT '报名姓名快照',
    student_id VARCHAR(30) NOT NULL COMMENT '学号快照',
    contact VARCHAR(50) NOT NULL COMMENT '报名联系方式',
    remark VARCHAR(255) DEFAULT NULL COMMENT '报名备注',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/APPROVED/REJECTED/CANCELED',
    reject_reason VARCHAR(255) DEFAULT NULL COMMENT '审核拒绝原因',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_registration_activity_user (activity_id, user_id),
    KEY idx_registration_activity_status (activity_id, status),
    KEY idx_registration_user_status (user_id, status),
    CONSTRAINT fk_registration_activity FOREIGN KEY (activity_id) REFERENCES activity (id),
    CONSTRAINT fk_registration_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT chk_registration_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='活动报名表';

CREATE TABLE activity_favorite (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '收藏主键',
    user_id BIGINT NOT NULL COMMENT '收藏用户ID',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_favorite_user_activity (user_id, activity_id),
    KEY idx_favorite_activity (activity_id),
    CONSTRAINT fk_favorite_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_favorite_activity FOREIGN KEY (activity_id) REFERENCES activity (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='活动收藏表';

CREATE TABLE activity_checkin (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '签到主键',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    registration_id BIGINT NOT NULL COMMENT '报名记录ID',
    user_id BIGINT NOT NULL COMMENT '签到用户ID',
    status VARCHAR(20) NOT NULL COMMENT '签到状态：CHECKED_IN/ABSENT',
    method VARCHAR(20) NOT NULL COMMENT '签到方式：CODE/MANUAL/ABSENT',
    operator_id BIGINT DEFAULT NULL COMMENT '操作人用户ID',
    checkin_time DATETIME DEFAULT NULL COMMENT '签到时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_checkin_registration (registration_id),
    KEY idx_checkin_activity_status (activity_id, status),
    KEY idx_checkin_user (user_id, status),
    CONSTRAINT fk_checkin_activity FOREIGN KEY (activity_id) REFERENCES activity (id),
    CONSTRAINT fk_checkin_registration FOREIGN KEY (registration_id) REFERENCES activity_registration (id),
    CONSTRAINT fk_checkin_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_checkin_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id),
    CONSTRAINT chk_checkin_status CHECK (status IN ('CHECKED_IN', 'ABSENT')),
    CONSTRAINT chk_checkin_method CHECK (method IN ('CODE', 'MANUAL', 'ABSENT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='活动签到表';

CREATE TABLE notification (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '通知主键',
    user_id BIGINT NOT NULL COMMENT '接收用户ID',
    type VARCHAR(40) NOT NULL COMMENT '通知类型',
    title VARCHAR(100) NOT NULL COMMENT '通知标题',
    content VARCHAR(1000) NOT NULL COMMENT '通知内容',
    activity_id BIGINT DEFAULT NULL COMMENT '关联活动ID',
    biz_id BIGINT DEFAULT NULL COMMENT '关联业务记录ID',
    read_flag TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已读',
    dedup_key VARCHAR(100) DEFAULT NULL COMMENT '幂等键',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_notification_dedup (dedup_key),
    KEY idx_notification_user_read (user_id, read_flag, created_at),
    KEY idx_notification_activity (activity_id),
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_notification_activity FOREIGN KEY (activity_id) REFERENCES activity (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='个人通知表';

CREATE TABLE announcement (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '公告主键',
    title VARCHAR(50) NOT NULL COMMENT '公告标题',
    content TEXT NOT NULL COMMENT '公告内容',
    type VARCHAR(30) NOT NULL COMMENT '公告类型',
    pinned TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否置顶',
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' COMMENT '状态：PUBLISHED/HIDDEN',
    valid_from DATETIME DEFAULT NULL COMMENT '生效时间',
    valid_until DATETIME DEFAULT NULL COMMENT '失效时间',
    created_by BIGINT NOT NULL COMMENT '发布人用户ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_announcement_status (status, pinned, created_at),
    CONSTRAINT fk_announcement_creator FOREIGN KEY (created_by) REFERENCES sys_user (id),
    CONSTRAINT chk_announcement_status CHECK (status IN ('PUBLISHED', 'HIDDEN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统公告表';

CREATE TABLE operation_log (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '日志主键',
    operator_id BIGINT DEFAULT NULL COMMENT '操作人用户ID',
    operator_name VARCHAR(50) DEFAULT NULL COMMENT '操作人名称快照',
    role VARCHAR(20) DEFAULT NULL COMMENT '操作人角色',
    request_method VARCHAR(10) DEFAULT NULL COMMENT 'HTTP方法',
    module VARCHAR(50) NOT NULL COMMENT '功能模块',
    action VARCHAR(100) NOT NULL COMMENT '操作动作',
    request_uri VARCHAR(255) DEFAULT NULL COMMENT '请求路径',
    ip VARCHAR(64) DEFAULT NULL COMMENT '客户端IP',
    result VARCHAR(10) NOT NULL DEFAULT 'SUCCESS' COMMENT '执行结果：SUCCESS/FAIL',
    error_message VARCHAR(500) DEFAULT NULL COMMENT '失败原因',
    duration_ms BIGINT DEFAULT NULL COMMENT '耗时毫秒',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
    PRIMARY KEY (id),
    KEY idx_log_operator (operator_id, created_at),
    KEY idx_log_module (module, created_at),
    KEY idx_log_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='操作日志表';
