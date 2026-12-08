CREATE DATABASE  IF NOT EXISTS `medicore_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;
USE `medicore_db`;
-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: medicore_db
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `auditoria_roles`
--

DROP TABLE IF EXISTS `auditoria_roles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `auditoria_roles` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_usuario_modificado` int NOT NULL,
  `nombre_usuario_modificado` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL,
  `rol_anterior` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL,
  `rol_nuevo` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL,
  `usuario_responsable` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL,
  `motivo` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `fecha_cambio` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_auditoria_usuario` (`id_usuario_modificado`),
  KEY `idx_auditoria_fecha` (`fecha_cambio`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `auditoria_roles`
--

LOCK TABLES `auditoria_roles` WRITE;
/*!40000 ALTER TABLE `auditoria_roles` DISABLE KEYS */;
INSERT INTO `auditoria_roles` VALUES (1,7,'Daniel Torres','Administrador','Recepción','Administrador Maestro','pruebas','2026-12-04 16:20:54'),(2,7,'Daniel Torres','Recepción','Administrador','Administrador Maestro','pruebas','2026-12-04 16:21:40');
/*!40000 ALTER TABLE `auditoria_roles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `citas`
--

DROP TABLE IF EXISTS `citas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `citas` (
  `id` int NOT NULL AUTO_INCREMENT,
  `expediente_paciente` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL,
  `id_medico` int NOT NULL DEFAULT '2',
  `fecha` date NOT NULL,
  `hora` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL,
  `motivo` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `motivo_cancelacion` varchar(255) COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `estado` enum('Programada','Atendida','Cancelada') CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci DEFAULT 'Programada',
  `creado_en` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `expediente_paciente` (`expediente_paciente`),
  KEY `id_medico` (`id_medico`),
  CONSTRAINT `citas_ibfk_1` FOREIGN KEY (`expediente_paciente`) REFERENCES `pacientes` (`expediente`),
  CONSTRAINT `citas_ibfk_2` FOREIGN KEY (`id_medico`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `citas`
--

LOCK TABLES `citas` WRITE;
/*!40000 ALTER TABLE `citas` DISABLE KEYS */;
INSERT INTO `citas` VALUES (1,'EXP-0012',2,'2026-11-08','09:00','Seguimiento por rinitis alérgica',NULL,'Programada','2026-11-08 22:47:29'),(2,'EXP-0013',2,'2026-11-08','11:00','Consulta médica general',NULL,'Cancelada','2026-11-08 22:47:29'),(4,'EXP-0015',2,'2026-11-09','11:00','Consulta médica general',NULL,'Programada','2026-11-09 06:43:13'),(5,'EXP-0024',2,'2026-11-12','11:30','Consulta médica general',NULL,'Programada','2026-11-12 15:51:39'),(6,'EXP-0021',2,'2026-11-12','12:00','consulta','cambio de planes','Cancelada','2026-11-12 15:52:07'),(7,'EXP-0015',2,'2026-11-18','10:00','Consulta médica general',NULL,'Programada','2026-11-18 21:36:27'),(8,'EXP-0020',2,'2026-11-18','10:30','Consulta médica general','cambio de planes','Cancelada','2026-11-18 21:36:39'),(9,'EXP-0013',2,'2026-11-19','11:30','consulta',NULL,'Programada','2026-11-19 16:31:04'),(10,'EXP-0020',2,'2026-11-23','11:30','consulta',NULL,'Programada','2026-11-23 03:58:18'),(11,'EXP-0024',2,'2026-11-23','09:00','Consulta médica general',NULL,'Programada','2026-11-23 03:58:33');
/*!40000 ALTER TABLE `citas` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `consultas`
--

DROP TABLE IF EXISTS `consultas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `consultas` (
  `id` int NOT NULL AUTO_INCREMENT,
  `expediente_paciente` varchar(20) COLLATE utf8mb4_spanish_ci NOT NULL,
  `id_medico` int NOT NULL,
  `temperatura` decimal(4,2) DEFAULT NULL,
  `presion` varchar(15) COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `peso` decimal(5,2) DEFAULT NULL,
  `pulso` int DEFAULT NULL,
  `diagnostico` text COLLATE utf8mb4_spanish_ci NOT NULL,
  `tratamiento` text COLLATE utf8mb4_spanish_ci,
  `estado` enum('Atendida','Cancelada') COLLATE utf8mb4_spanish_ci DEFAULT 'Atendida',
  `fecha` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `expediente_paciente` (`expediente_paciente`),
  KEY `id_medico` (`id_medico`),
  CONSTRAINT `consultas_ibfk_1` FOREIGN KEY (`expediente_paciente`) REFERENCES `pacientes` (`expediente`),
  CONSTRAINT `consultas_ibfk_2` FOREIGN KEY (`id_medico`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `consultas`
--

LOCK TABLES `consultas` WRITE;
/*!40000 ALTER TABLE `consultas` DISABLE KEYS */;
INSERT INTO `consultas` VALUES (1,'EXP-0012',2,36.80,'120/80',62.00,76,'Rinitis alérgica','Antihistamínico por 5 días','Atendida','2026-10-23 20:34:42'),(2,'EXP-0013',2,37.10,'125/85',78.50,80,'Faringitis bacteriana aguda','Amoxicilina 500mg cada 8 horas por 7 días','Atendida','2026-10-30 19:32:45'),(3,'EXP-0014',2,36.50,'110/70',54.00,72,'Cefalea tensional','Ibuprofeno 400mg cada 8 horas','Atendida','2026-10-30 19:32:45'),(4,'EXP-0015',2,38.20,'130/90',84.00,88,'Bronquitis aguda','Reposo y broncodilatador por 3 días','Atendida','2026-10-30 19:32:45'),(5,'EXP-0024',2,35.00,'120/80',1.00,80,'alergia al latex','a pelo','Atendida','2026-11-18 21:45:19'),(6,'EXP-0024',2,35.00,'120/80',80.00,80,'alergia al latex','','Atendida','2026-11-18 21:46:10'),(7,'EXP-0024',2,35.00,'120/80',80.00,80,'alergia al latex','a pelo','Atendida','2026-11-18 21:46:19'),(8,'EXP-0024',2,35.00,'120/80',62.00,76,'alergia al latex','a pelo','Atendida','2026-11-18 21:51:28'),(9,'EXP-0023',2,36.00,'120/80',62.00,76,'Alergia','','Atendida','2026-11-19 15:42:16'),(10,'EXP-0022',2,35.00,'120/80',80.00,76,'Alergia','','Atendida','2026-11-19 16:25:32'),(11,'EXP-0013',2,36.00,'120/80',62.00,76,'Alergia','','Atendida','2026-11-23 02:37:00'),(12,'EXP-0013',2,36.00,'120/80',62.00,76,'Alergia','','Atendida','2026-11-23 03:05:43'),(13,'EXP-0013',2,36.00,'120/80',85.00,80,'Alergia','','Atendida','2026-11-23 04:04:40'),(14,'EXP-0024',2,36.00,'120/80',62.00,80,'Alergia','','Atendida','2026-12-07 02:34:20');
/*!40000 ALTER TABLE `consultas` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `despachos_receta`
--

DROP TABLE IF EXISTS `despachos_receta`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `despachos_receta` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_receta` int NOT NULL,
  `id_receta_detalle` int NOT NULL,
  `id_medicamento` int NOT NULL,
  `id_lote` int DEFAULT NULL,
  `cantidad_despachada` int NOT NULL,
  `tipo_despacho` enum('TOTAL','PARCIAL') CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'TOTAL',
  `usuario_despacho` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Farmacia',
  `fecha_despacho` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_despacho_receta` (`id_receta`),
  KEY `idx_despacho_detalle` (`id_receta_detalle`),
  KEY `idx_despacho_lote` (`id_lote`),
  CONSTRAINT `fk_despacho_detalle` FOREIGN KEY (`id_receta_detalle`) REFERENCES `receta_detalles` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_despacho_receta` FOREIGN KEY (`id_receta`) REFERENCES `recetas` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `despachos_receta`
--

LOCK TABLES `despachos_receta` WRITE;
/*!40000 ALTER TABLE `despachos_receta` DISABLE KEYS */;
INSERT INTO `despachos_receta` VALUES (1,11,15,4,4,1,'TOTAL','Farmacia Central','2026-12-07 02:38:12'),(2,11,16,3,16,1,'TOTAL','Farmacia Central','2026-12-07 02:38:12');
/*!40000 ALTER TABLE `despachos_receta` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_dispensacion`
--

DROP TABLE IF EXISTS `detalle_dispensacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_dispensacion` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_dispensacion` int NOT NULL,
  `id_medicamento` int NOT NULL,
  `id_lote` int DEFAULT NULL,
  `id_receta_detalle` int DEFAULT NULL,
  `cantidad` int NOT NULL,
  `precio_unitario` decimal(10,2) NOT NULL DEFAULT '0.00',
  `subtotal` decimal(10,2) NOT NULL DEFAULT '0.00',
  PRIMARY KEY (`id`),
  KEY `idx_det_disp_dispensacion` (`id_dispensacion`),
  KEY `idx_det_disp_medicamento` (`id_medicamento`),
  CONSTRAINT `fk_det_disp_dispensacion` FOREIGN KEY (`id_dispensacion`) REFERENCES `dispensaciones` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_det_disp_medicamento` FOREIGN KEY (`id_medicamento`) REFERENCES `medicamentos` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_dispensacion`
--

LOCK TABLES `detalle_dispensacion` WRITE;
/*!40000 ALTER TABLE `detalle_dispensacion` DISABLE KEYS */;
INSERT INTO `detalle_dispensacion` VALUES (1,1,3,16,NULL,5,250.00,1250.00),(2,2,4,4,15,1,110.00,110.00),(3,2,3,16,16,1,250.00,250.00),(4,3,3,17,NULL,10,250.00,2500.00),(5,3,9,9,NULL,10,42.00,420.00);
/*!40000 ALTER TABLE `detalle_dispensacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `detalle_factura`
--

DROP TABLE IF EXISTS `detalle_factura`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_factura` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_factura` int NOT NULL,
  `tipo_concepto` enum('CONSULTA','MEDICAMENTO','SERVICIO') COLLATE utf8mb4_spanish_ci NOT NULL,
  `id_referencia` int NOT NULL,
  `descripcion` varchar(255) COLLATE utf8mb4_spanish_ci NOT NULL,
  `cantidad` int NOT NULL DEFAULT '1',
  `precio_unitario` decimal(10,2) NOT NULL,
  `importe` decimal(10,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_det_factura` (`id_factura`),
  CONSTRAINT `fk_det_factura` FOREIGN KEY (`id_factura`) REFERENCES `facturas` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `detalle_factura`
--

LOCK TABLES `detalle_factura` WRITE;
/*!40000 ALTER TABLE `detalle_factura` DISABLE KEYS */;
INSERT INTO `detalle_factura` VALUES (1,5,'CONSULTA',13,'Consulta médica (Alergia)',1,600.00,600.00),(2,5,'MEDICAMENTO',13,'Medicamentos prescritos / dispensados',1,550.00,550.00),(3,6,'CONSULTA',1,'Consulta médica (Rinitis alérgica)',1,600.00,600.00),(4,6,'MEDICAMENTO',1,'Medicamentos prescritos / dispensados',1,300.00,300.00),(5,10,'CONSULTA',14,'Consulta médica (Alergia)',1,600.00,600.00),(6,10,'MEDICAMENTO',14,'Medicamentos prescritos / dispensados',1,360.00,360.00),(7,11,'CONSULTA',14,'Consulta médica (Alergia)',1,600.00,600.00),(8,11,'MEDICAMENTO',14,'Medicamentos prescritos / dispensados',1,360.00,360.00);
/*!40000 ALTER TABLE `detalle_factura` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `dispensaciones`
--

DROP TABLE IF EXISTS `dispensaciones`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `dispensaciones` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_receta` int DEFAULT NULL,
  `expediente_paciente` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `tipo_dispensacion` enum('RECETA','VENTA_DIRECTA') CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'RECETA',
  `modo` enum('TOTAL','PARCIAL') CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'TOTAL',
  `total_unidades` int NOT NULL DEFAULT '0',
  `monto_total` decimal(10,2) NOT NULL DEFAULT '0.00',
  `usuario_despacho` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Farmacia',
  `fecha_dispensacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_dispensacion_receta` (`id_receta`),
  KEY `idx_dispensacion_fecha` (`fecha_dispensacion`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `dispensaciones`
--

LOCK TABLES `dispensaciones` WRITE;
/*!40000 ALTER TABLE `dispensaciones` DISABLE KEYS */;
INSERT INTO `dispensaciones` VALUES (1,NULL,NULL,'VENTA_DIRECTA','TOTAL',5,1250.00,'Farmacia Central','2026-12-07 02:30:38'),(2,11,'EXP-0024','RECETA','TOTAL',2,360.00,'Farmacia Central','2026-12-07 02:38:12'),(3,NULL,NULL,'VENTA_DIRECTA','TOTAL',20,2920.00,'Farmacia Central','2026-12-07 03:02:51');
/*!40000 ALTER TABLE `dispensaciones` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `facturas`
--

DROP TABLE IF EXISTS `facturas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `facturas` (
  `id` int NOT NULL AUTO_INCREMENT,
  `folio` varchar(30) COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `id_consulta` int DEFAULT NULL,
  `expediente_paciente` varchar(20) COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `monto_consulta` decimal(10,2) DEFAULT '0.00',
  `monto_medicamentos` decimal(10,2) DEFAULT '0.00',
  `subtotal` decimal(10,2) NOT NULL DEFAULT '0.00',
  `impuestos` decimal(10,2) NOT NULL DEFAULT '0.00',
  `total` decimal(10,2) DEFAULT '0.00',
  `saldo` decimal(10,2) DEFAULT '0.00',
  `estado` enum('Pendiente de pago','Parcial','Pagada') COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Pendiente de pago',
  `fecha` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `id_consulta` (`id_consulta`),
  CONSTRAINT `facturas_ibfk_1` FOREIGN KEY (`id_consulta`) REFERENCES `consultas` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `facturas`
--

LOCK TABLES `facturas` WRITE;
/*!40000 ALTER TABLE `facturas` DISABLE KEYS */;
INSERT INTO `facturas` VALUES (1,'FAC-0001',1,'EXP-0012',600.00,90.00,690.00,0.00,690.00,0.00,'Pagada','2026-10-23 20:44:51'),(2,'FAC-0002',2,'EXP-0013',650.00,270.00,920.00,0.00,920.00,0.00,'Pagada','2026-10-30 19:32:45'),(3,'FAC-0003',3,'EXP-0014',500.00,110.00,610.00,0.00,610.00,0.00,'Pagada','2026-10-30 19:32:45'),(4,'FAC-0004',4,'EXP-0015',800.00,0.00,800.00,0.00,800.00,0.00,'Pagada','2026-10-30 19:32:45'),(5,'FAC-0005',13,'EXP-0013',600.00,550.00,1150.00,184.00,1334.00,0.00,'Pagada','2026-12-04 15:51:38'),(6,'FAC-0006',1,'EXP-0012',600.00,300.00,900.00,144.00,1044.00,0.00,'Pagada','2026-12-04 16:15:02'),(10,'FAC-0010',14,'EXP-0024',600.00,360.00,960.00,153.60,1113.60,0.00,'Pagada','2026-12-07 03:04:28'),(11,'FAC-0011',14,'EXP-0024',600.00,360.00,960.00,153.60,1113.60,1013.59,'Parcial','2026-12-07 03:17:03');
/*!40000 ALTER TABLE `facturas` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `lotes_medicamentos`
--

DROP TABLE IF EXISTS `lotes_medicamentos`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `lotes_medicamentos` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_medicamento` int NOT NULL,
  `numero_lote` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL,
  `proveedor` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Proveedor General',
  `cantidad_inicial` int NOT NULL,
  `cantidad_actual` int NOT NULL,
  `fecha_caducidad` date NOT NULL,
  `fecha_registro` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `estado` enum('ACTIVO','AGOTADO','CADUCADO') CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci DEFAULT 'ACTIVO',
  PRIMARY KEY (`id`),
  KEY `idx_lote_medicamento` (`id_medicamento`),
  KEY `idx_lote_caducidad` (`fecha_caducidad`),
  CONSTRAINT `fk_lotes_medicamento` FOREIGN KEY (`id_medicamento`) REFERENCES `medicamentos` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=19 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `lotes_medicamentos`
--

LOCK TABLES `lotes_medicamentos` WRITE;
/*!40000 ALTER TABLE `lotes_medicamentos` DISABLE KEYS */;
INSERT INTO `lotes_medicamentos` VALUES (1,1,'L-1001','Distribuidora Médica Central',14,14,'2027-12-01','2026-12-01 16:16:24','ACTIVO'),(2,2,'L-1002','Distribuidora Médica Central',0,0,'2027-12-31','2026-12-01 16:16:24','AGOTADO'),(3,3,'L-1003','Distribuidora Médica Central',56,56,'2028-05-20','2026-12-01 16:16:24','ACTIVO'),(4,4,'L-2402','Distribuidora Médica Central',50,49,'2028-06-30','2026-12-01 16:16:24','ACTIVO'),(5,5,'L-7532','Distribuidora Médica Central',50,50,'2027-10-10','2026-12-01 16:16:24','ACTIVO'),(6,6,'LOT-2026-001','Distribuidora Médica Central',120,120,'2028-06-30','2026-12-01 16:16:24','ACTIVO'),(7,7,'LOT-2026-002','Distribuidora Médica Central',200,200,'2028-09-15','2026-12-01 16:16:24','ACTIVO'),(8,8,'LOT-2026-003','Distribuidora Médica Central',150,150,'2028-05-20','2026-12-01 16:16:24','ACTIVO'),(9,9,'LOT-2026-004','Distribuidora Médica Central',90,80,'2028-11-10','2026-12-01 16:16:24','ACTIVO'),(10,10,'LOT-2026-005','Distribuidora Médica Central',110,110,'2028-08-01','2026-12-01 16:16:24','ACTIVO'),(11,11,'LOT-2026-006','Distribuidora Médica Central',100,100,'2029-01-15','2026-12-01 16:16:24','ACTIVO'),(12,12,'LOT-2026-007','Distribuidora Médica Central',80,80,'2028-12-20','2026-12-01 16:16:24','ACTIVO'),(13,13,'LOT-2026-008','Distribuidora Médica Central',40,40,'2027-10-30','2026-12-01 16:16:24','ACTIVO'),(14,14,'LOT-2026-009','Distribuidora Médica Central',60,60,'2028-03-18','2026-12-01 16:16:24','ACTIVO'),(15,15,'LOT-2026-010','Distribuidora Médica Central',85,85,'2028-07-22','2026-12-01 16:16:24','ACTIVO'),(16,3,'L-2026-88','Similares',20,14,'2027-08-04','2026-12-04 16:29:58','ACTIVO'),(17,3,'L-2026-88','Similares',30,20,'2026-12-31','2026-12-07 02:45:14','ACTIVO'),(18,16,'LOT-2025-EXP','Distribuidora Médica Central',25,25,'2026-08-15','2026-12-07 02:59:44','CADUCADO');
/*!40000 ALTER TABLE `lotes_medicamentos` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `medicamentos`
--

DROP TABLE IF EXISTS `medicamentos`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `medicamentos` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(150) COLLATE utf8mb4_spanish_ci NOT NULL,
  `existencia` int DEFAULT '0',
  `stock_minimo` int DEFAULT '20',
  `lote` varchar(50) COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `caducidad` date DEFAULT NULL,
  `precio` decimal(10,2) DEFAULT '0.00',
  `fecha_registro` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `medicamentos`
--

LOCK TABLES `medicamentos` WRITE;
/*!40000 ALTER TABLE `medicamentos` DISABLE KEYS */;
INSERT INTO `medicamentos` VALUES (1,'Paracetamol 500 mg',14,20,'L-1001','2027-12-01',90.00,'2026-12-01 09:13:39'),(2,'Loratadina 10 mg',0,15,'L-1002','2027-12-31',120.00,'2026-12-01 09:13:39'),(3,'Amoxicilina 500 mg',90,20,'L-2026-88','2026-12-31',250.00,'2026-12-01 09:13:39'),(4,'Ibuprofeno 400 mg',49,20,'L-2402','2028-06-30',110.00,'2026-12-01 09:13:39'),(5,'Loratadina 10 mg',50,20,'L-7532','2027-10-10',110.00,'2026-12-01 09:13:39'),(6,'Amoxicilina 500mg (Cápsulas)',120,20,'LOT-2026-001','2028-06-30',85.50,'2026-12-01 09:13:39'),(7,'Paracetamol 500mg (Tabletas)',200,30,'LOT-2026-002','2028-09-15',35.00,'2026-12-01 09:13:39'),(8,'Ibuprofeno 400mg (Tabletas)',150,25,'LOT-2026-003','2028-05-20',48.00,'2026-12-01 09:13:39'),(9,'Loratadina 10mg (Tabletas)',80,15,'LOT-2026-004','2028-11-10',42.00,'2026-12-01 09:13:39'),(10,'Omeprazol 20mg (Cápsulas)',110,20,'LOT-2026-005','2028-08-01',65.00,'2026-12-01 09:13:39'),(11,'Metformina 850mg (Tabletas)',100,20,'LOT-2026-006','2029-01-15',75.00,'2026-12-01 09:13:39'),(12,'Losartán 50mg (Tabletas)',80,15,'LOT-2026-007','2028-12-20',95.00,'2026-12-01 09:13:39'),(13,'Salbutamol 100mcg (Aerosol)',40,10,'LOT-2026-008','2027-10-30',145.00,'2026-12-01 09:13:39'),(14,'Diclofenaco 75mg/3ml (Inyectable)',60,15,'LOT-2026-009','2028-03-18',60.00,'2026-12-01 09:13:39'),(15,'Ketorolaco 30mg (Sublingual)',85,15,'LOT-2026-010','2028-07-22',55.00,'2026-12-01 09:13:39'),(16,'Amoxicilina 500mg (Prueba Caducado)',25,10,'LOT-2025-EXP','2026-08-15',145.00,'2026-12-06 19:41:05');
/*!40000 ALTER TABLE `medicamentos` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `pacientes`
--

DROP TABLE IF EXISTS `pacientes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pacientes` (
  `expediente` varchar(20) COLLATE utf8mb4_spanish_ci NOT NULL,
  `nombres` varchar(100) COLLATE utf8mb4_spanish_ci NOT NULL,
  `apellidos` varchar(100) COLLATE utf8mb4_spanish_ci NOT NULL,
  `fecha_nacimiento` date NOT NULL,
  `telefono` varchar(15) COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `correo` varchar(100) COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `seguro_medico` varchar(50) COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `creado_en` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`expediente`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `pacientes`
--

LOCK TABLES `pacientes` WRITE;
/*!40000 ALTER TABLE `pacientes` DISABLE KEYS */;
INSERT INTO `pacientes` VALUES ('EXP-0012','Ana','Torres Núñez','1992-03-14','6421002030','ana.torres@correo.mx','GNP','2026-10-23 19:04:09'),('EXP-0013','Daniel Jose','Torres Caupicio','1992-02-02','6421566643','dannytorres0292@gmail.com','Particular','2026-10-30 19:05:38'),('EXP-0014','Lucía','Morales Vega','1998-11-05','6429887711','lucia.m@correo.mx','Particular','2026-10-30 19:32:45'),('EXP-0015','Roberto','Silva Duarte','1976-02-18','6423332211','roberto.s@correo.mx','GNP','2026-10-30 19:32:45'),('EXP-0020','Juan Manuel','López García','1985-04-12','6421234567','juan.lopez@correo.mx','IMSS','2026-11-09 06:25:33'),('EXP-0021','María Fernanda','Ruiz Valdez','1992-08-25','6429876543','maria.ruiz@correo.mx','GNP','2026-11-09 06:25:33'),('EXP-0022','Carlos','Valenzuela Castro','1978-11-03','6423456789','carlos.val@correo.mx','Particular','2026-11-09 06:25:33'),('EXP-0023','Laura Elena','Soto Quintero','2001-02-15','6425678901','laura.soto@correo.mx','ISSSTE','2026-11-09 06:25:33'),('EXP-0024','Luis Armando','Mendívil Rochín','1965-09-30','6421112233','luis.mendivil@correo.mx','Particular','2026-11-09 06:25:33'),('EXP-0025','Blanca Berenise','Aragon Mendoza','2000-10-10','6421566643','dany@gmail.com','Particular','2026-11-09 06:48:01');
/*!40000 ALTER TABLE `pacientes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `pagos`
--

DROP TABLE IF EXISTS `pagos`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pagos` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_factura` int NOT NULL,
  `monto` decimal(10,2) NOT NULL,
  `metodo` enum('Efectivo','Tarjeta') COLLATE utf8mb4_spanish_ci NOT NULL,
  `usuario_registro` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `fecha` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `id_factura` (`id_factura`),
  KEY `fk_pago_usuario` (`usuario_registro`),
  CONSTRAINT `pagos_ibfk_1` FOREIGN KEY (`id_factura`) REFERENCES `facturas` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `pagos`
--

LOCK TABLES `pagos` WRITE;
/*!40000 ALTER TABLE `pagos` DISABLE KEYS */;
INSERT INTO `pagos` VALUES (2,1,300.00,'Efectivo','1','2026-10-23 20:45:00'),(3,1,390.00,'Efectivo','1','2026-10-30 19:17:06'),(4,3,310.00,'Efectivo','1','2026-10-30 19:32:45'),(5,4,800.00,'Tarjeta','1','2026-10-30 19:32:45'),(6,3,100.00,'Efectivo','1','2026-10-30 19:33:27'),(7,3,200.00,'Efectivo','1','2026-10-30 19:38:40'),(8,6,1044.00,'Efectivo','Caja / Cobros','2026-12-07 02:51:58'),(9,5,1334.00,'Efectivo','Caja / Cobros','2026-12-07 03:00:03'),(10,2,920.00,'Efectivo','Caja / Cobros','2026-12-07 03:02:10'),(11,10,1113.60,'Efectivo','Caja / Cobros','2026-12-07 03:16:41'),(12,11,0.01,'Efectivo','Caja / Cobros','2026-12-07 03:17:24'),(13,11,100.00,'Efectivo','Caja / Cobros','2026-12-07 03:17:57');
/*!40000 ALTER TABLE `pagos` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `receta_detalles`
--

DROP TABLE IF EXISTS `receta_detalles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `receta_detalles` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_receta` int NOT NULL,
  `id_medicamento` int NOT NULL,
  `dosis` varchar(100) COLLATE utf8mb4_spanish_ci DEFAULT NULL,
  `dias` int DEFAULT NULL,
  `cantidad_solicitada` int NOT NULL,
  `cantidad_entregada` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `id_receta` (`id_receta`),
  KEY `id_medicamento` (`id_medicamento`),
  CONSTRAINT `receta_detalles_ibfk_1` FOREIGN KEY (`id_receta`) REFERENCES `recetas` (`id`),
  CONSTRAINT `receta_detalles_ibfk_2` FOREIGN KEY (`id_medicamento`) REFERENCES `medicamentos` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `receta_detalles`
--

LOCK TABLES `receta_detalles` WRITE;
/*!40000 ALTER TABLE `receta_detalles` DISABLE KEYS */;
INSERT INTO `receta_detalles` VALUES (1,1,1,'1 cada 8 horas',3,2,2),(2,1,2,'1 cada 24 horas',5,1,1),(3,2,3,'1 tableta cada 8 horas',7,2,2),(4,2,1,'1 tableta cada 8 horas si hay dolor o fiebre',3,1,1),(5,3,2,'1 tableta diaria por 25 días',25,25,0),(6,4,4,'1 cápsula cada 8 horas con alimentos',5,1,1),(7,5,3,'1 tableta cada 8 horas',5,1,1),(8,6,1,'1 tableta cada 8 horas',5,1,1),(9,6,2,'5 tableta cada 8 horas',5,16,0),(10,7,2,'1 tableta cada 8 horas',5,1,0),(11,7,3,'1 tableta cada 8 horas',5,1,1),(12,8,2,'1 tableta cada 8 horas',5,20,0),(13,9,2,'1 tableta cada 8 horas',5,15,13),(14,10,5,'1 tableta cada 8 horas',5,5,0),(15,11,4,'1 tableta cada 8 horas',5,1,1),(16,11,3,'1 tableta cada 8 horas',5,1,1);
/*!40000 ALTER TABLE `receta_detalles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `recetas`
--

DROP TABLE IF EXISTS `recetas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `recetas` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_consulta` int NOT NULL,
  `estado` enum('Pendiente','Parcial','Surtida','Expirada') COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Pendiente',
  `fecha` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `id_consulta` (`id_consulta`),
  CONSTRAINT `recetas_ibfk_1` FOREIGN KEY (`id_consulta`) REFERENCES `consultas` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `recetas`
--

LOCK TABLES `recetas` WRITE;
/*!40000 ALTER TABLE `recetas` DISABLE KEYS */;
INSERT INTO `recetas` VALUES (1,1,'Surtida','2026-10-23 20:35:38'),(2,2,'Surtida','2026-10-30 19:54:58'),(3,3,'Expirada','2026-10-30 19:54:58'),(4,4,'Surtida','2026-10-30 19:54:58'),(5,8,'Surtida','2026-11-18 21:51:34'),(6,9,'Expirada','2026-11-19 15:43:04'),(7,10,'Expirada','2026-11-19 16:25:59'),(8,11,'Expirada','2026-11-23 02:37:17'),(9,12,'Expirada','2026-11-23 03:06:10'),(10,13,'Expirada','2026-11-23 04:04:56'),(11,14,'Surtida','2026-12-07 02:34:47');
/*!40000 ALTER TABLE `recetas` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `usuarios`
--

DROP TABLE IF EXISTS `usuarios`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuarios` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) COLLATE utf8mb4_spanish_ci NOT NULL,
  `correo` varchar(100) COLLATE utf8mb4_spanish_ci NOT NULL,
  `password` varchar(255) COLLATE utf8mb4_spanish_ci NOT NULL,
  `rol` enum('Recepción','Médico','Farmacia','Facturación','Administrador') COLLATE utf8mb4_spanish_ci NOT NULL,
  `intentos_fallidos` int DEFAULT '0',
  `bloqueado` tinyint(1) DEFAULT '0',
  `creado_en` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `correo` (`correo`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `usuarios`
--

LOCK TABLES `usuarios` WRITE;
/*!40000 ALTER TABLE `usuarios` DISABLE KEYS */;
INSERT INTO `usuarios` VALUES (1,'Marta López','recepcion@medicore.com','123456','Recepción',0,0,'2026-10-23 19:04:09'),(2,'Dra. Pérez','medico@medicore.com','123456','Médico',0,0,'2026-10-23 19:04:09'),(3,'Farmacia Central','farmacia@medicore.com','123456','Farmacia',0,0,'2026-10-23 19:04:09'),(4,'Caja / Cobros','facturacion@medicore.com','123456','Facturación',0,0,'2026-10-23 19:04:09'),(5,'Administrador Maestro','admin@medicore.mx','admin123','Administrador',0,0,'2026-10-23 21:04:43'),(7,'Daniel Torres','daniel.torres@medicore.com','admin123','Administrador',0,0,'2026-12-04 16:19:52');
/*!40000 ALTER TABLE `usuarios` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-08  9:12:37
