-- =============================================================
-- ScriptWander｜纸间行迹
-- 文件：01_create_database.sql
-- 作用：创建业务数据库，统一字符集与排序规则
-- 语法：MySQL 8.0（InnoDB / utf8mb4）
-- 执行顺序：第 1 个（共 5 个）
-- 说明：可重复执行；不会删除已有数据
-- =============================================================

-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS `scriptwander`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

-- 2. 库已存在时 CREATE 不会修改字符集，这里显式对齐
ALTER DATABASE `scriptwander`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

-- 3. 切换到业务库
USE `scriptwander`;
