-- 高校选课系统实验数据库初始化脚本（MySQL 5.7+ / 8.0+）
-- 执行说明：
--   1. 使用具有建库建表权限的 MySQL 账号执行本脚本，例如：
--      mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < db/init.sql
--   2. 本脚本支持重复执行：不会删除数据库中的其他库或非实验数据表，
--      并通过 ON DUPLICATE KEY UPDATE 恢复实验要求的 2 条学生账号和 4 门课程数据。
--   3. 数据库连接专用账号请在执行本脚本后参考 db/README.md 单独创建，
--      本脚本不包含任何真实连接密码。

CREATE DATABASE IF NOT EXISTS `course_system`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `course_system`;

CREATE TABLE IF NOT EXISTS `students` (
    `student_id`   VARCHAR(32)  CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '学号（区分大小写及尾部空格）',
    `student_name` VARCHAR(64)  NOT NULL COMMENT '学生姓名',
    `password`     VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '实验密码（仅用于教学演示）',
    PRIMARY KEY (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='实验学生账号表';

CREATE TABLE IF NOT EXISTS `courses` (
    `course_id`    VARCHAR(32)  CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '课程编号',
    `course_name`  VARCHAR(128) NOT NULL COMMENT '课程名称',
    `teacher_name` VARCHAR(64)  NOT NULL COMMENT '教师姓名',
    `credits`      INT          NOT NULL COMMENT '学分',
    `capacity`     INT          NOT NULL COMMENT '课程容量',
    `remaining`    INT          NOT NULL COMMENT '剩余名额',
    PRIMARY KEY (`course_id`),
    CONSTRAINT `chk_courses_credits` CHECK (`credits` >= 0),
    CONSTRAINT `chk_courses_capacity` CHECK (`capacity` >= 0),
    CONSTRAINT `chk_courses_remaining` CHECK (`remaining` >= 0 AND `remaining` <= `capacity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='实验课程表';

-- 写入/恢复统一实验学生数据
INSERT INTO `students` (`student_id`, `student_name`, `password`) VALUES
    ('20260001', '张三', 'demo123'),
    ('20260002', '李四', 'demo456')
ON DUPLICATE KEY UPDATE
    `student_name` = VALUES(`student_name`),
    `password`     = VALUES(`password`);

-- 写入/恢复统一实验课程数据（包含已满课程 CS003）
INSERT INTO `courses` (`course_id`, `course_name`, `teacher_name`, `credits`, `capacity`, `remaining`) VALUES
    ('CS001', 'Web应用开发', '王老师', 3, 40, 15),
    ('CS002', '计算机网络',  '李老师', 4, 50, 8),
    ('CS003', '数据库原理',  '张老师', 3, 40, 0),
    ('CS004', '操作系统',    '刘老师', 4, 60, 20)
ON DUPLICATE KEY UPDATE
    `course_name`  = VALUES(`course_name`),
    `teacher_name` = VALUES(`teacher_name`),
    `credits`      = VALUES(`credits`),
    `capacity`     = VALUES(`capacity`),
    `remaining`    = VALUES(`remaining`);
