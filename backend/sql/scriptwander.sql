-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: scriptwander
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `scriptwander`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `scriptwander` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `scriptwander`;

--
-- Table structure for table `app_user`
--

DROP TABLE IF EXISTS `app_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `app_user` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `username` varchar(32) COLLATE utf8mb4_general_ci NOT NULL,
  `password` varchar(100) COLLATE utf8mb4_general_ci NOT NULL,
  `email` varchar(128) COLLATE utf8mb4_general_ci NOT NULL,
  `avatar_url` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `role` varchar(16) COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'READER',
  `status` tinyint NOT NULL DEFAULT '1',
  `last_login_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`),
  UNIQUE KEY `uk_user_email` (`email`),
  KEY `idx_user_role` (`role`),
  KEY `idx_user_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `app_user`
--

LOCK TABLES `app_user` WRITE;
/*!40000 ALTER TABLE `app_user` DISABLE KEYS */;
INSERT INTO `app_user` VALUES (1,'admin','$2a$10$fGu378n1w7PgREmPRCvJxOuAOlj4z8jz3wII8KH0WICGxQDTBJZXW','admin@scriptwander.cn',NULL,'ADMIN',1,'2026-12-17 10:14:24','2026-12-17 10:06:02','2026-12-17 10:06:02'),(2,'reader','$2a$10$XgvRnPTMAIC3L8eoqHIySuXP.75AhNzFDgxvR/k2IOC0IFPkY7kKG','reader@scriptwander.cn',NULL,'READER',1,'2026-12-17 10:17:09','2026-12-17 10:06:02','2026-12-17 10:06:02'),(3,'linxiaoyu','$2a$10$Evg/C8jZfXgB3fYnIL9UFOTgy6a8F53.Dq0.uaO3ov9l9BzfOhfRa','lin@scriptwander.cn',NULL,'READER',1,NULL,'2026-12-17 10:06:02','2026-12-17 10:06:02');
/*!40000 ALTER TABLE `app_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `checkin`
--

DROP TABLE IF EXISTS `checkin`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `checkin` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL,
  `location_id` bigint unsigned NOT NULL,
  `content` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '1',
  `checkin_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_checkin_user` (`user_id`),
  KEY `fk_checkin_location` (`location_id`),
  KEY `idx_checkin_location_time` (`location_id`,`checkin_time`),
  KEY `idx_checkin_user_time` (`user_id`,`checkin_time`),
  CONSTRAINT `fk_checkin_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`),
  CONSTRAINT `fk_checkin_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `ck_checkin_status` CHECK ((`status` in (0,1)))
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `checkin`
--

LOCK TABLES `checkin` WRITE;
/*!40000 ALTER TABLE `checkin` DISABLE KEYS */;
INSERT INTO `checkin` VALUES (1,2,1,'雪没等到，风倒是和书里一样冷。',1,'2026-12-14 10:06:03','2026-12-17 10:06:02'),(2,2,2,'湖面很静，正好读到第四章。',1,'2026-12-15 10:06:03','2026-12-17 10:06:02'),(3,3,1,'傍晚来的，断桥上的人比想象中少。',1,'2026-12-16 10:06:03','2026-12-17 10:06:02'),(4,3,3,'走完苏堤天已经黑了。',1,'2026-12-17 10:06:03','2026-12-17 10:06:02'),(5,3,13,'武康大楼的转角果然适合拍照。',1,'2026-12-14 10:06:03','2026-12-17 10:06:02');
/*!40000 ALTER TABLE `checkin` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `checkin_image`
--

DROP TABLE IF EXISTS `checkin_image`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `checkin_image` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `checkin_id` bigint unsigned NOT NULL,
  `url` varchar(255) COLLATE utf8mb4_general_ci NOT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_cimg_checkin` (`checkin_id`),
  CONSTRAINT `fk_cimg_checkin` FOREIGN KEY (`checkin_id`) REFERENCES `checkin` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `checkin_image`
--

LOCK TABLES `checkin_image` WRITE;
/*!40000 ALTER TABLE `checkin_image` DISABLE KEYS */;
INSERT INTO `checkin_image` VALUES (1,1,'/uploads/demo/checkin-1.svg',0,'2026-12-17 10:06:02'),(2,2,'/uploads/demo/checkin-2.svg',0,'2026-12-17 10:06:02'),(3,3,'/uploads/demo/checkin-3.svg',0,'2026-12-17 10:06:02'),(4,5,'/uploads/demo/checkin-4.svg',0,'2026-12-17 10:06:02');
/*!40000 ALTER TABLE `checkin_image` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `location`
--

DROP TABLE IF EXISTS `location`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `location` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `name` varchar(64) COLLATE utf8mb4_general_ci NOT NULL,
  `latitude` decimal(10,7) NOT NULL,
  `longitude` decimal(10,7) NOT NULL,
  `reason` varchar(500) COLLATE utf8mb4_general_ci NOT NULL,
  `description` text COLLATE utf8mb4_general_ci,
  `cover_url` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `source_type` tinyint NOT NULL DEFAULT '1',
  `submitter_id` bigint unsigned DEFAULT NULL,
  `submission_id` bigint unsigned DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '1',
  `checkin_count` int unsigned NOT NULL DEFAULT '0',
  `hotness` int unsigned NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_location_submission` (`submission_id`),
  KEY `fk_location_submitter` (`submitter_id`),
  KEY `idx_location_status` (`status`),
  KEY `idx_location_geo` (`latitude`,`longitude`),
  KEY `idx_location_name` (`name`),
  KEY `idx_location_hotness` (`hotness`),
  CONSTRAINT `fk_location_submission` FOREIGN KEY (`submission_id`) REFERENCES `submission` (`id`),
  CONSTRAINT `fk_location_submitter` FOREIGN KEY (`submitter_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `ck_location_lat` CHECK ((`latitude` between -(90) and 90)),
  CONSTRAINT `ck_location_lng` CHECK ((`longitude` between -(180) and 180)),
  CONSTRAINT `ck_location_status` CHECK ((`status` in (0,1)))
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `location`
--

LOCK TABLES `location` WRITE;
/*!40000 ALTER TABLE `location` DISABLE KEYS */;
INSERT INTO `location` VALUES (1,'断桥残雪',30.2587000,120.1515000,'开篇第一句就写在断桥边上等雪。','开篇第一句就写在断桥边上等雪。',NULL,2,NULL,NULL,1,2,2,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(2,'平湖秋月',30.2545000,120.1400000,'主角与友人对坐赏月的临湖平台。','主角与友人对坐赏月的临湖平台。',NULL,2,NULL,NULL,1,1,1,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(3,'苏堤春晓',30.2410000,120.1350000,'第四章两人沿堤走了整整一夜。','第四章两人沿堤走了整整一夜。',NULL,2,NULL,NULL,1,1,2,'2026-12-17 10:06:02','2026-12-17 10:15:01'),(4,'雷峰塔',30.2318000,120.1485000,'小说结尾处的远望塔影。','小说结尾处的远望塔影。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(5,'河坊街',30.2402000,120.1700000,'女主角家传茶铺所在的老街。','女主角家传茶铺所在的老街。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(6,'柳浪闻莺',30.2416000,120.1567000,'第八章午后散步的园子。','第八章午后散步的园子。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(7,'中国茶叶博物馆',30.2265000,120.1180000,'书中关于炒茶工艺的段落实地取材于此。','书中关于炒茶工艺的段落实地取材于此。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(8,'灵隐寺',30.2408000,120.1020000,'番外里一次雨中的上山。','番外里一次雨中的上山。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(9,'外白渡桥',31.2455000,121.4900000,'雾夜列车的起点，桥上有全书的第一次相遇。','雾夜列车的起点，桥上有全书的第一次相遇。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(10,'和平饭店',31.2390000,121.4900000,'爵士乐与密谈发生的大堂。','爵士乐与密谈发生的大堂。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(11,'十六铺码头',31.2300000,121.5000000,'角色别离的码头。','角色别离的码头。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(12,'苏州河畔仓库',31.2470000,121.4700000,'旧仓库里藏着列车时刻表。','旧仓库里藏着列车时刻表。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(13,'武康大楼',31.2050000,121.4380000,'女二号的公寓窗台。','女二号的公寓窗台。',NULL,2,NULL,NULL,1,1,1,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(14,'田子坊',31.2080000,121.4690000,'弄堂里的小报摊。','弄堂里的小报摊。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(15,'老弄堂',31.2230000,121.4560000,'主角童年居住的里弄。','主角童年居住的里弄。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(16,'中山陵',32.0600000,118.8480000,'少年第一次远行的终点。','少年第一次远行的终点。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(17,'夫子庙',32.0200000,118.7880000,'元宵灯会的主场景。','元宵灯会的主场景。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(18,'总统府',32.0450000,118.7930000,'祖父工作过的地方。','祖父工作过的地方。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(19,'颐和路',32.0640000,118.7700000,'梧桐树下的两排老宅。','梧桐树下的两排老宅。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(20,'玄武湖',32.0700000,118.7950000,'结尾处的一整个夏天。','结尾处的一整个夏天。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(21,'城南老街',32.0150000,118.7830000,'书中反复出现的小吃摊。','书中反复出现的小吃摊。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(22,'浦口火车站',32.0900000,118.7300000,'离别与重逢的站台。','离别与重逢的站台。',NULL,2,NULL,NULL,1,0,0,'2026-12-17 10:06:02','2026-12-17 10:06:02');
/*!40000 ALTER TABLE `location` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `location_tag`
--

DROP TABLE IF EXISTS `location_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `location_tag` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `location_id` bigint unsigned NOT NULL,
  `tag_id` bigint unsigned NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lt_location_tag` (`location_id`,`tag_id`),
  KEY `fk_lt_tag` (`tag_id`),
  CONSTRAINT `fk_lt_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_lt_tag` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `location_tag`
--

LOCK TABLES `location_tag` WRITE;
/*!40000 ALTER TABLE `location_tag` DISABLE KEYS */;
/*!40000 ALTER TABLE `location_tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `location_work`
--

DROP TABLE IF EXISTS `location_work`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `location_work` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `location_id` bigint unsigned NOT NULL,
  `work_id` bigint unsigned NOT NULL,
  `is_primary` tinyint NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lw_location_work` (`location_id`,`work_id`),
  KEY `fk_lw_work` (`work_id`),
  CONSTRAINT `fk_lw_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_lw_work` FOREIGN KEY (`work_id`) REFERENCES `work` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `location_work`
--

LOCK TABLES `location_work` WRITE;
/*!40000 ALTER TABLE `location_work` DISABLE KEYS */;
INSERT INTO `location_work` VALUES (1,1,1,1,'2026-12-17 10:06:02'),(2,2,1,1,'2026-12-17 10:06:02'),(3,3,1,1,'2026-12-17 10:06:02'),(4,4,1,1,'2026-12-17 10:06:02'),(5,5,1,1,'2026-12-17 10:06:02'),(6,6,1,1,'2026-12-17 10:06:02'),(7,7,1,1,'2026-12-17 10:06:02'),(8,8,1,1,'2026-12-17 10:06:02'),(9,9,2,1,'2026-12-17 10:06:02'),(10,10,2,1,'2026-12-17 10:06:02'),(11,11,2,1,'2026-12-17 10:06:02'),(12,12,2,1,'2026-12-17 10:06:02'),(13,13,2,1,'2026-12-17 10:06:02'),(14,14,2,1,'2026-12-17 10:06:02'),(15,15,2,1,'2026-12-17 10:06:02'),(16,16,3,1,'2026-12-17 10:06:02'),(17,17,3,1,'2026-12-17 10:06:02'),(18,18,3,1,'2026-12-17 10:06:02'),(19,19,3,1,'2026-12-17 10:06:02'),(20,20,3,1,'2026-12-17 10:06:02'),(21,21,3,1,'2026-12-17 10:06:02'),(22,22,3,1,'2026-12-17 10:06:02');
/*!40000 ALTER TABLE `location_work` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `operation_log`
--

DROP TABLE IF EXISTS `operation_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `operation_log` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned DEFAULT NULL,
  `action` varchar(32) COLLATE utf8mb4_general_ci NOT NULL,
  `target_type` varchar(32) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `target_id` bigint unsigned DEFAULT NULL,
  `detail` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `ip` varchar(45) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_log_user` (`user_id`),
  KEY `idx_log_action` (`action`),
  KEY `idx_log_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `operation_log`
--

LOCK TABLES `operation_log` WRITE;
/*!40000 ALTER TABLE `operation_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `operation_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `route`
--

DROP TABLE IF EXISTS `route`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `route` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `name` varchar(128) COLLATE utf8mb4_general_ci NOT NULL,
  `work_id` bigint unsigned NOT NULL,
  `summary` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `cover_url` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `source_type` tinyint NOT NULL DEFAULT '1',
  `creator_id` bigint unsigned DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '0',
  `stop_count` int unsigned NOT NULL DEFAULT '0',
  `review_comment` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `reviewer_id` bigint unsigned DEFAULT NULL,
  `reviewed_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_route_work` (`work_id`),
  KEY `fk_route_creator` (`creator_id`),
  KEY `fk_route_reviewer` (`reviewer_id`),
  KEY `idx_route_status` (`status`),
  KEY `idx_route_work_status` (`work_id`,`status`),
  KEY `idx_route_creator_status` (`creator_id`,`status`),
  KEY `idx_route_name` (`name`),
  CONSTRAINT `fk_route_creator` FOREIGN KEY (`creator_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_route_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_route_work` FOREIGN KEY (`work_id`) REFERENCES `work` (`id`),
  CONSTRAINT `ck_route_source` CHECK ((`source_type` in (1,2))),
  CONSTRAINT `ck_route_status` CHECK ((`status` in (0,1,2,3,4,5)))
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `route`
--

LOCK TABLES `route` WRITE;
/*!40000 ALTER TABLE `route` DISABLE KEYS */;
INSERT INTO `route` VALUES (1,'西湖夜读线',1,'从断桥出发沿湖慢走，最后在雷峰塔看灯，适合傍晚起行。',NULL,1,1,2,4,NULL,NULL,NULL,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(2,'旧城茶香线',1,'走进书中女主角的生活半径：老街、园子、茶博馆与山寺。',NULL,1,1,2,4,NULL,NULL,NULL,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(3,'外滩寻踪线',2,'沿着黄浦江把《雾都列车》的关键场景串成一条夜行线。',NULL,1,1,2,4,NULL,NULL,NULL,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(4,'我的西湖手账线',1,'按我自己的脚程把三个喜欢的点位串起来。',NULL,2,2,0,3,NULL,NULL,NULL,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(5,'南岸旧梦打卡线',3,'从夫子庙走到玄武湖，一路都是书里提过的地方。',NULL,2,3,1,3,NULL,NULL,NULL,'2026-12-17 10:06:02','2026-12-17 10:06:02');
/*!40000 ALTER TABLE `route` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `route_stop`
--

DROP TABLE IF EXISTS `route_stop`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `route_stop` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `route_id` bigint unsigned NOT NULL,
  `location_id` bigint unsigned NOT NULL,
  `stop_order` int NOT NULL,
  `note` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stop_route_order` (`route_id`,`stop_order`),
  UNIQUE KEY `uk_stop_route_location` (`route_id`,`location_id`),
  KEY `idx_stop_location` (`location_id`),
  CONSTRAINT `fk_stop_location` FOREIGN KEY (`location_id`) REFERENCES `location` (`id`),
  CONSTRAINT `fk_stop_route` FOREIGN KEY (`route_id`) REFERENCES `route` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `route_stop`
--

LOCK TABLES `route_stop` WRITE;
/*!40000 ALTER TABLE `route_stop` DISABLE KEYS */;
INSERT INTO `route_stop` VALUES (1,1,1,1,NULL,'2026-12-17 10:06:02'),(2,1,2,2,NULL,'2026-12-17 10:06:02'),(3,1,3,3,NULL,'2026-12-17 10:06:02'),(4,1,4,4,NULL,'2026-12-17 10:06:02'),(5,2,5,1,NULL,'2026-12-17 10:06:02'),(6,2,6,2,NULL,'2026-12-17 10:06:02'),(7,2,7,3,NULL,'2026-12-17 10:06:02'),(8,2,8,4,NULL,'2026-12-17 10:06:02'),(9,3,9,1,NULL,'2026-12-17 10:06:02'),(10,3,10,2,NULL,'2026-12-17 10:06:02'),(11,3,11,3,NULL,'2026-12-17 10:06:02'),(12,3,12,4,NULL,'2026-12-17 10:06:02'),(13,4,1,1,NULL,'2026-12-17 10:06:02'),(14,4,3,2,NULL,'2026-12-17 10:06:02'),(15,4,6,3,NULL,'2026-12-17 10:06:02'),(16,5,17,1,NULL,'2026-12-17 10:06:02'),(17,5,19,2,NULL,'2026-12-17 10:06:02'),(18,5,20,3,NULL,'2026-12-17 10:06:02');
/*!40000 ALTER TABLE `route_stop` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `submission`
--

DROP TABLE IF EXISTS `submission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `submission` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL,
  `work_id` bigint unsigned NOT NULL,
  `name` varchar(64) COLLATE utf8mb4_general_ci NOT NULL,
  `latitude` decimal(10,7) NOT NULL,
  `longitude` decimal(10,7) NOT NULL,
  `reason` varchar(500) COLLATE utf8mb4_general_ci NOT NULL,
  `description` text COLLATE utf8mb4_general_ci,
  `status` tinyint NOT NULL DEFAULT '0',
  `review_comment` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `reviewer_id` bigint unsigned DEFAULT NULL,
  `reviewed_at` datetime DEFAULT NULL,
  `idempotency_token` varchar(64) COLLATE utf8mb4_general_ci NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_submission_token` (`idempotency_token`),
  KEY `fk_submission_user` (`user_id`),
  KEY `fk_submission_work` (`work_id`),
  KEY `fk_submission_reviewer` (`reviewer_id`),
  KEY `idx_submission_user_status` (`user_id`,`status`),
  KEY `idx_submission_status_created` (`status`,`created_at`),
  KEY `idx_submission_geo` (`latitude`,`longitude`),
  CONSTRAINT `fk_submission_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_submission_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_submission_work` FOREIGN KEY (`work_id`) REFERENCES `work` (`id`),
  CONSTRAINT `ck_submission_lat` CHECK ((`latitude` between -(90) and 90)),
  CONSTRAINT `ck_submission_lng` CHECK ((`longitude` between -(180) and 180)),
  CONSTRAINT `ck_submission_status` CHECK ((`status` in (0,1,2,3)))
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `submission`
--

LOCK TABLES `submission` WRITE;
/*!40000 ALTER TABLE `submission` DISABLE KEYS */;
INSERT INTO `submission` VALUES (1,3,1,'老城茶馆',30.2596000,120.1302000,'书中第三章主角与友人在此喝茶长谈，现实中对应西湖边的这间茶馆。','木质二层小楼，门前有石阶，午后光线很好。',0,NULL,NULL,NULL,'f4790e4fb14d4fc7a0cf0e14703c49e6','2026-12-17 10:06:02','2026-12-17 10:06:02'),(3,2,1,'孤山放鹤亭',30.2530000,120.1400000,'书中主人公在孤山脚下避雨，亭子就在放鹤亭附近。','石亭临湖，清晨人少。',0,NULL,NULL,NULL,'seed-reader-sub-0001','2026-12-17 10:16:34','2026-12-17 10:16:34');
/*!40000 ALTER TABLE `submission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `submission_image`
--

DROP TABLE IF EXISTS `submission_image`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `submission_image` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `submission_id` bigint unsigned NOT NULL,
  `url` varchar(255) COLLATE utf8mb4_general_ci NOT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_subimg_submission` (`submission_id`),
  CONSTRAINT `fk_subimg_submission` FOREIGN KEY (`submission_id`) REFERENCES `submission` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `submission_image`
--

LOCK TABLES `submission_image` WRITE;
/*!40000 ALTER TABLE `submission_image` DISABLE KEYS */;
INSERT INTO `submission_image` VALUES (1,1,'/uploads/demo/submission-1.svg',0,'2026-12-17 10:06:02'),(3,3,'/uploads/demo/submission-1.svg',0,'2026-12-17 10:16:34');
/*!40000 ALTER TABLE `submission_image` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tag`
--

DROP TABLE IF EXISTS `tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tag` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `name` varchar(32) COLLATE utf8mb4_general_ci NOT NULL,
  `category` varchar(16) COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'theme',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tag`
--

LOCK TABLES `tag` WRITE;
/*!40000 ALTER TABLE `tag` DISABLE KEYS */;
/*!40000 ALTER TABLE `tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `work`
--

DROP TABLE IF EXISTS `work`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `work` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `title` varchar(128) COLLATE utf8mb4_general_ci NOT NULL,
  `author` varchar(64) COLLATE utf8mb4_general_ci NOT NULL,
  `cover_url` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `summary` text COLLATE utf8mb4_general_ci,
  `status` tinyint NOT NULL DEFAULT '1',
  `created_by` bigint unsigned NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_work_created_by` (`created_by`),
  KEY `idx_work_title` (`title`),
  KEY `idx_work_author` (`author`),
  KEY `idx_work_status` (`status`),
  CONSTRAINT `fk_work_created_by` FOREIGN KEY (`created_by`) REFERENCES `app_user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `work`
--

LOCK TABLES `work` WRITE;
/*!40000 ALTER TABLE `work` DISABLE KEYS */;
INSERT INTO `work` VALUES (1,'江南旧事','沈砚秋',NULL,'一部以西湖为背景的连载小说，主角往返于湖畔旧宅与茶肆之间。',1,1,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(2,'雾都列车','陈屿',NULL,'一九三零年代上海，一列只在雾夜出现的列车串起六个人的命运。',1,1,'2026-12-17 10:06:02','2026-12-17 10:06:02'),(3,'北城旧梦','顾长宁',NULL,'以南京城南为舞台的成长小说，旧街巷里藏着三代人的记忆。',1,1,'2026-12-17 10:06:02','2026-12-17 10:06:02');
/*!40000 ALTER TABLE `work` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-17 10:21:32
