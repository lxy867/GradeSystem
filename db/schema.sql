-- ============================================================
-- 班级学生成绩管理系统 - 数据库脚本（MySQL 5.7 / 8.0）
-- 数据库：grade_db
-- 执行方式：命令行 mysql -uroot -p < db/schema.sql
--          或在 Navicat / SQLyog 中直接运行
-- 注意：脚本包含 DROP DATABASE，会清空同名库，执行前请确认并备份
-- ============================================================

DROP DATABASE IF EXISTS grade_db;
CREATE DATABASE grade_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE grade_db;

-- ------------------------------------------------------------
-- 教师表
-- password 存 PBKDF2 加盐哈希（格式：算法$迭代次数$盐$摘要），
-- 长度预留 200，避免历史明文时代 VARCHAR(50) 的容量问题
-- ------------------------------------------------------------
CREATE TABLE teacher (
    id       INT          PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    username VARCHAR(50)  NOT NULL UNIQUE COMMENT '工号(登录账号)',
    password VARCHAR(200) NOT NULL COMMENT '密码(PBKDF2 加盐哈希)',
    realname VARCHAR(50)  DEFAULT NULL COMMENT '姓名'
) COMMENT = '教师表';

-- ------------------------------------------------------------
-- 学生表（语文/数学/英语三科成绩作为列）
-- updated_by / updated_at 为成绩审计字段，记录最后修改人与时间
-- ------------------------------------------------------------
CREATE TABLE student (
    id         INT          PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    sno        VARCHAR(50)  NOT NULL UNIQUE COMMENT '学号(登录账号)',
    name       VARCHAR(50)  NOT NULL COMMENT '姓名',
    password   VARCHAR(200) NOT NULL COMMENT '密码(PBKDF2 加盐哈希)',
    class_name VARCHAR(50)  DEFAULT NULL COMMENT '班级',
    chinese    DECIMAL(5,1) DEFAULT NULL COMMENT '语文',
    math       DECIMAL(5,1) DEFAULT NULL COMMENT '数学',
    english    DECIMAL(5,1) DEFAULT NULL COMMENT '英语',
    updated_by VARCHAR(50)  DEFAULT NULL COMMENT '最后修改成绩的教师工号',
    updated_at DATETIME     DEFAULT NULL COMMENT '最后修改成绩的时间',
    KEY idx_student_name (name),
    KEY idx_student_class (class_name),
    CONSTRAINT ck_student_chinese CHECK (chinese IS NULL OR (chinese >= 0 AND chinese <= 100)),
    CONSTRAINT ck_student_math    CHECK (math    IS NULL OR (math    >= 0 AND math    <= 100)),
    CONSTRAINT ck_student_english CHECK (english IS NULL OR (english >= 0 AND english <= 100))
) COMMENT = '学生表';

-- ============ 示例数据 ============
-- 初始密码统一为 123456，但库中保存的是各自独立的加盐哈希，
-- 因此同一密码在表中呈现为完全不同的字符串（防撞库、防彩虹表）
INSERT INTO teacher (username, password, realname) VALUES
('t001', 'PBKDF2WithHmacSHA256$120000$HYBYSkw3U6CdKlc1iq8iGw==$9+O23eZrrQBpe3x3lZ84CoR+Y75xe2OzEcrzY8a8usg=', '张老师');

INSERT INTO student (sno, name, password, class_name, chinese, math, english) VALUES
('2021001', '张三', 'PBKDF2WithHmacSHA256$120000$71vhAQmOpLlFYqQItvOecA==$m8W9ITBPzzCudmE33GZxUUTyYLsLSvhk6NCE189vgIk=', '计算机2101', 88.0, 92.0, 85.0),
('2021002', '李四', 'PBKDF2WithHmacSHA256$120000$Jz6hTriRUoVdYQxNzwdWjg==$HyarhiX0XHeAi2wQa71IC3T8ubw1drgnO+bxMo88U1s=', '计算机2101', 75.0, 80.0, 78.0),
('2021003', '王五', 'PBKDF2WithHmacSHA256$120000$NMUXeftfTAu/uo8gCpfs1w==$30aU6gk98YrCP7uQGFqxubsaVPZWii5nzD44KmFiz/M=', '计算机2101', 90.0, 95.0, 91.0),
('2021004', '赵六', 'PBKDF2WithHmacSHA256$120000$8E2y/7tuhmSgu19OBpLZFg==$5OaI6VO2wBsowf1NJRXvfY/Dr+FZYBBHv5mh3rRfeDw=', '计算机2102', 68.0, 72.0, 70.0),
('2021005', '孙七', 'PBKDF2WithHmacSHA256$120000$tUk9noTpCje5PpL3rxl2YA==$DnDXuv15pHMsu7sa863/EIBW8cSAq6vjcCXBvUHmxjQ=', '计算机2102', 82.0, 78.0, 86.0),
('2021006', '周八', 'PBKDF2WithHmacSHA256$120000$fK1EXnFJvCYc5yNVXFkr1A==$SsJM4VUN5uW1rIn3yFZg7bgqEWH2nB0yKWhEpUMT8fI=', '计算机2102', NULL, NULL, NULL),
('2021007', '吴九', 'PBKDF2WithHmacSHA256$120000$vn0lL2jI5ME1reVudgyFLw==$essGbr6xXVdaSivP7/t8WlPtet5QBnuH6B/0N1I5FS8=', '计算机2101', 59.5, 61.0, NULL);
