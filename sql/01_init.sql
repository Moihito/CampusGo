-- ============================================================
-- CampusGo: 校园活动报名与智能验票平台
-- 第一版数据库初始化脚本
-- ============================================================

DROP DATABASE IF EXISTS campusgo;

CREATE DATABASE campusgo
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE campusgo;

-- ============================================================
-- 1. 用户与权限模块
-- ============================================================

CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(50) NOT NULL COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码，存储BCrypt加密结果',
    real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
    student_no VARCHAR(30) DEFAULT NULL COMMENT '学号/工号',
    phone VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    avatar VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    last_login_time DATETIME DEFAULT NULL COMMENT '最后登录时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_student_no (student_no),
    UNIQUE KEY uk_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '角色ID',
    role_code VARCHAR(50) NOT NULL COMMENT '角色编码',
    role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
    description VARCHAR(255) DEFAULT NULL COMMENT '角色说明',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_role_id (role_id),

    CONSTRAINT fk_user_role_user
        FOREIGN KEY (user_id) REFERENCES sys_user(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_user_role_role
        FOREIGN KEY (role_id) REFERENCES sys_role(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- ============================================================
-- 2. 活动模块
-- ============================================================

CREATE TABLE activity_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '分类ID',
    category_name VARCHAR(50) NOT NULL COMMENT '分类名称',
    description VARCHAR(255) DEFAULT NULL COMMENT '分类说明',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-停用，1-启用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    UNIQUE KEY uk_category_name (category_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动分类表';

CREATE TABLE activity (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '活动ID',
    title VARCHAR(150) NOT NULL COMMENT '活动标题',
    summary VARCHAR(300) DEFAULT NULL COMMENT '活动简介',
    content TEXT DEFAULT NULL COMMENT '活动详情',
    cover_image VARCHAR(255) DEFAULT NULL COMMENT '封面图片地址',

    category_id BIGINT NOT NULL COMMENT '活动分类ID',
    organizer_id BIGINT NOT NULL COMMENT '主办方用户ID',
    organizer_name VARCHAR(100) DEFAULT NULL COMMENT '主办组织名称',

    location VARCHAR(200) NOT NULL COMMENT '活动地点',
    registration_start_time DATETIME NOT NULL COMMENT '报名开始时间',
    registration_end_time DATETIME NOT NULL COMMENT '报名截止时间',
    activity_start_time DATETIME NOT NULL COMMENT '活动开始时间',
    activity_end_time DATETIME NOT NULL COMMENT '活动结束时间',

    max_participants INT NOT NULL DEFAULT 0 COMMENT '报名上限，0表示不限制',
    registration_count INT NOT NULL DEFAULT 0 COMMENT '当前有效报名人数',
    check_in_count INT NOT NULL DEFAULT 0 COMMENT '当前签到人数',

    status TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-草稿，1-待审核，2-已发布，3-报名截止，4-进行中，5-已结束，6-已取消，7-审核驳回',
    audit_remark VARCHAR(255) DEFAULT NULL COMMENT '审核备注',
    publish_time DATETIME DEFAULT NULL COMMENT '发布时间',

    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    KEY idx_category_id (category_id),
    KEY idx_organizer_id (organizer_id),
    KEY idx_status (status),
    KEY idx_activity_start_time (activity_start_time),

    CONSTRAINT fk_activity_category
        FOREIGN KEY (category_id) REFERENCES activity_category(id),

    CONSTRAINT fk_activity_organizer
        FOREIGN KEY (organizer_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动表';

-- ============================================================
-- 3. 报名与验票模块
-- ============================================================

CREATE TABLE activity_registration (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '报名记录ID',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    user_id BIGINT NOT NULL COMMENT '报名用户ID',

    qr_token VARCHAR(100) NOT NULL COMMENT '二维码唯一凭证',
    registration_no VARCHAR(50) NOT NULL COMMENT '报名编号',

    status TINYINT NOT NULL DEFAULT 1 COMMENT '报名状态：0-已取消，1-报名成功，2-候补中，3-已失效',
    cancel_reason VARCHAR(255) DEFAULT NULL COMMENT '取消原因',
    cancel_time DATETIME DEFAULT NULL COMMENT '取消时间',

    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    UNIQUE KEY uk_activity_user (activity_id, user_id),
    UNIQUE KEY uk_qr_token (qr_token),
    UNIQUE KEY uk_registration_no (registration_no),

    KEY idx_user_id (user_id),
    KEY idx_activity_id (activity_id),
    KEY idx_status (status),

    CONSTRAINT fk_registration_activity
        FOREIGN KEY (activity_id) REFERENCES activity(id),

    CONSTRAINT fk_registration_user
        FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动报名表';

CREATE TABLE check_in_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '签到记录ID',
    registration_id BIGINT NOT NULL COMMENT '报名记录ID',
    activity_id BIGINT NOT NULL COMMENT '活动ID',
    user_id BIGINT NOT NULL COMMENT '签到学生ID',
    operator_id BIGINT DEFAULT NULL COMMENT '验票操作人ID',

    check_in_type TINYINT NOT NULL DEFAULT 1 COMMENT '签到方式：1-扫码签到，2-手动签到',
    check_in_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '签到时间',
    remark VARCHAR(255) DEFAULT NULL COMMENT '备注',

    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    UNIQUE KEY uk_registration_id (registration_id),
    KEY idx_activity_id (activity_id),
    KEY idx_user_id (user_id),
    KEY idx_operator_id (operator_id),

    CONSTRAINT fk_checkin_registration
        FOREIGN KEY (registration_id) REFERENCES activity_registration(id),

    CONSTRAINT fk_checkin_activity
        FOREIGN KEY (activity_id) REFERENCES activity(id),

    CONSTRAINT fk_checkin_user
        FOREIGN KEY (user_id) REFERENCES sys_user(id),

    CONSTRAINT fk_checkin_operator
        FOREIGN KEY (operator_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签到记录表';

-- ============================================================
-- 4. 初始化角色与活动分类
-- ============================================================

INSERT INTO sys_role (role_code, role_name, description) VALUES
('STUDENT', '学生', '可浏览、报名活动并查看签到状态'),
('ORGANIZER', '主办方', '可发布活动、查看报名名单、现场验票'),
('ADMIN', '管理员', '可审核活动并管理平台用户与分类');

INSERT INTO activity_category (category_name, description, sort_order) VALUES
('学术讲座', '学术分享、专业讲座、经验交流等活动', 1),
('文体活动', '体育比赛、文艺演出、兴趣活动等', 2),
('志愿服务', '志愿者招募、公益服务等活动', 3),
('社团活动', '社团招新、社团日常活动等', 4),
('创新创业', '创新竞赛、创业分享、项目路演等', 5),
('比赛竞赛', '校内外竞赛、选拔赛、挑战赛等', 6);

-- ============================================================
-- 5. 初始化管理员账号
-- 密码为 123456 的 BCrypt 哈希，仅用于本地演示，部署时必须更换管理员密码。
-- ============================================================

INSERT INTO sys_user (
    username,
    password,
    real_name,
    student_no,
    email
) VALUES (
    'admin',
    '$2a$10$.CGTzfpvKgY1FlpiaIQQ0.ie2cR/C7s1fHDlI8CleQ0/rDsirzg5i',
    '系统管理员',
    'ADMIN001',
    'admin@campusgo.com'
);

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u, sys_role r
WHERE u.username = 'admin'
  AND r.role_code = 'ADMIN';
