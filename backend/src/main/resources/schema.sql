-- ScriptWander 数据库结构（MySQL 8.0 / InnoDB / utf8mb4）
-- 与 docs/02-design/database-design.md v1.2 保持一致

CREATE TABLE IF NOT EXISTS app_user (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username      VARCHAR(32)     NOT NULL,
    password      VARCHAR(100)    NOT NULL,
    email         VARCHAR(128)    NOT NULL,
    avatar_url    VARCHAR(255)             DEFAULT NULL,
    role          VARCHAR(16)     NOT NULL DEFAULT 'READER',
    status        TINYINT         NOT NULL DEFAULT 1,
    last_login_at DATETIME                 DEFAULT NULL,
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    UNIQUE KEY uk_user_email (email),
    KEY idx_user_role (role),
    KEY idx_user_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS work (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    title      VARCHAR(128)    NOT NULL,
    author     VARCHAR(64)     NOT NULL,
    cover_url  VARCHAR(255)             DEFAULT NULL,
    summary    TEXT,
    status     TINYINT         NOT NULL DEFAULT 1,
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY fk_work_created_by (created_by),
    KEY idx_work_title (title),
    KEY idx_work_author (author),
    KEY idx_work_status (status),
    CONSTRAINT fk_work_created_by FOREIGN KEY (created_by) REFERENCES app_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS submission (
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id           BIGINT UNSIGNED NOT NULL,
    work_id           BIGINT UNSIGNED NOT NULL,
    name              VARCHAR(64)     NOT NULL,
    latitude          DECIMAL(10, 7)  NOT NULL,
    longitude         DECIMAL(10, 7)  NOT NULL,
    reason            VARCHAR(500)    NOT NULL,
    description       TEXT,
    status            TINYINT         NOT NULL DEFAULT 0,
    review_comment    VARCHAR(500)             DEFAULT NULL,
    reviewer_id       BIGINT UNSIGNED          DEFAULT NULL,
    reviewed_at       DATETIME                 DEFAULT NULL,
    idempotency_token VARCHAR(64)     NOT NULL,
    created_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_submission_token (idempotency_token),
    KEY fk_submission_user (user_id),
    KEY fk_submission_work (work_id),
    KEY fk_submission_reviewer (reviewer_id),
    KEY idx_submission_user_status (user_id, status),
    KEY idx_submission_status_created (status, created_at),
    KEY idx_submission_geo (latitude, longitude),
    CONSTRAINT fk_submission_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT fk_submission_work FOREIGN KEY (work_id) REFERENCES work (id),
    CONSTRAINT fk_submission_reviewer FOREIGN KEY (reviewer_id) REFERENCES app_user (id),
    CONSTRAINT ck_submission_lat CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_submission_lng CHECK (longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_submission_status CHECK (status IN (0, 1, 2, 3))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS submission_image (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    submission_id BIGINT UNSIGNED NOT NULL,
    url           VARCHAR(255)    NOT NULL,
    sort_order    INT             NOT NULL DEFAULT 0,
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_subimg_submission (submission_id),
    CONSTRAINT fk_subimg_submission FOREIGN KEY (submission_id) REFERENCES submission (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS location (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name          VARCHAR(64)     NOT NULL,
    latitude      DECIMAL(10, 7)  NOT NULL,
    longitude     DECIMAL(10, 7)  NOT NULL,
    reason        VARCHAR(500)    NOT NULL,
    description   TEXT,
    cover_url     VARCHAR(255)             DEFAULT NULL,
    source_type   TINYINT         NOT NULL DEFAULT 1,
    submitter_id  BIGINT UNSIGNED          DEFAULT NULL,
    submission_id BIGINT UNSIGNED          DEFAULT NULL,
    status        TINYINT         NOT NULL DEFAULT 1,
    checkin_count INT UNSIGNED    NOT NULL DEFAULT 0,
    hotness       INT UNSIGNED    NOT NULL DEFAULT 0,
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_location_submission (submission_id),
    KEY fk_location_submitter (submitter_id),
    KEY idx_location_status (status),
    KEY idx_location_geo (latitude, longitude),
    KEY idx_location_name (name),
    KEY idx_location_hotness (hotness),
    CONSTRAINT fk_location_submitter FOREIGN KEY (submitter_id) REFERENCES app_user (id),
    CONSTRAINT fk_location_submission FOREIGN KEY (submission_id) REFERENCES submission (id),
    CONSTRAINT ck_location_lat CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_location_lng CHECK (longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_location_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS location_work (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    location_id BIGINT UNSIGNED NOT NULL,
    work_id     BIGINT UNSIGNED NOT NULL,
    is_primary  TINYINT         NOT NULL DEFAULT 1,
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_lw_location_work (location_id, work_id),
    KEY fk_lw_work (work_id),
    CONSTRAINT fk_lw_location FOREIGN KEY (location_id) REFERENCES location (id) ON DELETE CASCADE,
    CONSTRAINT fk_lw_work FOREIGN KEY (work_id) REFERENCES work (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS checkin (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id      BIGINT UNSIGNED NOT NULL,
    location_id  BIGINT UNSIGNED NOT NULL,
    content      VARCHAR(500)             DEFAULT NULL,
    status       TINYINT         NOT NULL DEFAULT 1,
    checkin_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY fk_checkin_user (user_id),
    KEY fk_checkin_location (location_id),
    KEY idx_checkin_location_time (location_id, checkin_time),
    KEY idx_checkin_user_time (user_id, checkin_time),
    CONSTRAINT fk_checkin_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT fk_checkin_location FOREIGN KEY (location_id) REFERENCES location (id),
    CONSTRAINT ck_checkin_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS checkin_image (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    checkin_id BIGINT UNSIGNED NOT NULL,
    url        VARCHAR(255)    NOT NULL,
    sort_order INT             NOT NULL DEFAULT 0,
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_cimg_checkin (checkin_id),
    CONSTRAINT fk_cimg_checkin FOREIGN KEY (checkin_id) REFERENCES checkin (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS route (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name           VARCHAR(128)    NOT NULL,
    work_id        BIGINT UNSIGNED NOT NULL,
    summary        VARCHAR(500)             DEFAULT NULL,
    cover_url      VARCHAR(255)             DEFAULT NULL,
    source_type    TINYINT         NOT NULL DEFAULT 1,
    creator_id     BIGINT UNSIGNED          DEFAULT NULL,
    status         TINYINT         NOT NULL DEFAULT 0,
    stop_count     INT UNSIGNED    NOT NULL DEFAULT 0,
    review_comment VARCHAR(500)             DEFAULT NULL,
    reviewer_id    BIGINT UNSIGNED          DEFAULT NULL,
    reviewed_at    DATETIME                 DEFAULT NULL,
    created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY fk_route_work (work_id),
    KEY fk_route_creator (creator_id),
    KEY fk_route_reviewer (reviewer_id),
    KEY idx_route_status (status),
    KEY idx_route_work_status (work_id, status),
    KEY idx_route_creator_status (creator_id, status),
    KEY idx_route_name (name),
    CONSTRAINT fk_route_work FOREIGN KEY (work_id) REFERENCES work (id),
    CONSTRAINT fk_route_creator FOREIGN KEY (creator_id) REFERENCES app_user (id),
    CONSTRAINT fk_route_reviewer FOREIGN KEY (reviewer_id) REFERENCES app_user (id),
    CONSTRAINT ck_route_status CHECK (status IN (0, 1, 2, 3, 4, 5)),
    CONSTRAINT ck_route_source CHECK (source_type IN (1, 2))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS route_stop (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    route_id    BIGINT UNSIGNED NOT NULL,
    location_id BIGINT UNSIGNED NOT NULL,
    stop_order  INT             NOT NULL,
    note        VARCHAR(255)             DEFAULT NULL,
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_stop_route_order (route_id, stop_order),
    UNIQUE KEY uk_stop_route_location (route_id, location_id),
    KEY idx_stop_location (location_id),
    CONSTRAINT fk_stop_route FOREIGN KEY (route_id) REFERENCES route (id) ON DELETE CASCADE,
    CONSTRAINT fk_stop_location FOREIGN KEY (location_id) REFERENCES location (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS operation_log (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id     BIGINT UNSIGNED          DEFAULT NULL,
    action      VARCHAR(32)     NOT NULL,
    target_type VARCHAR(32)              DEFAULT NULL,
    target_id   BIGINT UNSIGNED          DEFAULT NULL,
    detail      VARCHAR(500)             DEFAULT NULL,
    ip          VARCHAR(45)              DEFAULT NULL,
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_log_user (user_id),
    KEY idx_log_action (action),
    KEY idx_log_created (created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS tag (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name       VARCHAR(32)     NOT NULL,
    category   VARCHAR(16)     NOT NULL DEFAULT 'theme',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_tag_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS location_tag (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    location_id BIGINT UNSIGNED NOT NULL,
    tag_id      BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_lt_location_tag (location_id, tag_id),
    KEY fk_lt_tag (tag_id),
    CONSTRAINT fk_lt_location FOREIGN KEY (location_id) REFERENCES location (id) ON DELETE CASCADE,
    CONSTRAINT fk_lt_tag FOREIGN KEY (tag_id) REFERENCES tag (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;
