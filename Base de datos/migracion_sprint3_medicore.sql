-- =====================================================================
-- MEDICORE - SPRINT 3 (CIERRE DE PROYECTO)
-- Script de Migración Integral Compatible con MySQL 8.0
-- HU8, HU9, HU15, HU10, HU11, HU14
-- Base de datos: medicore_db
-- =====================================================================

USE `medicore_db`;

DELIMITER $$

DROP PROCEDURE IF EXISTS `sp_medicore_add_col`$$
CREATE PROCEDURE `sp_medicore_add_col`(
    IN p_tabla VARCHAR(64),
    IN p_columna VARCHAR(64),
    IN p_definicion VARCHAR(500)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_tabla
          AND COLUMN_NAME = p_columna
    ) THEN
        SET @sql_stmt = CONCAT('ALTER TABLE `', p_tabla, '` ADD COLUMN `', p_columna, '` ', p_definicion);
        PREPARE stmt FROM @sql_stmt;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$

DELIMITER ;

-- ---------------------------------------------------------------------
-- 1. ACTUALIZACIONES DE FARMACIA: RECETAS Y LOTES (HU8, HU9, HU15)
-- ---------------------------------------------------------------------
CALL sp_medicore_add_col('receta_detalles', 'cantidad_entregada', 'INT NOT NULL DEFAULT 0 AFTER `cantidad_solicitada`');

ALTER TABLE `recetas`
MODIFY COLUMN `estado` ENUM('Pendiente', 'Parcial', 'Surtida', 'Expirada') COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Pendiente';

CREATE TABLE IF NOT EXISTS `lotes_medicamentos` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `id_medicamento` INT NOT NULL,
    `numero_lote` VARCHAR(50) COLLATE utf8mb4_spanish_ci NOT NULL,
    `proveedor` VARCHAR(150) COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Proveedor General',
    `cantidad_inicial` INT NOT NULL,
    `cantidad_actual` INT NOT NULL,
    `fecha_caducidad` DATE NOT NULL,
    `fecha_registro` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `estado` ENUM('ACTIVO', 'AGOTADO', 'CADUCADO') COLLATE utf8mb4_spanish_ci DEFAULT 'ACTIVO',
    PRIMARY KEY (`id`),
    KEY `idx_lote_medicamento` (`id_medicamento`),
    KEY `idx_lote_caducidad` (`fecha_caducidad`),
    CONSTRAINT `fk_lotes_medicamento` FOREIGN KEY (`id_medicamento`) REFERENCES `medicamentos` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;

CALL sp_medicore_add_col('lotes_medicamentos', 'proveedor', 'VARCHAR(150) COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT ''Proveedor General'' AFTER `numero_lote`');

-- Auditoría histórica de despachos de receta (HU8)
CREATE TABLE IF NOT EXISTS `despachos_receta` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `id_receta` INT NOT NULL,
    `id_receta_detalle` INT NOT NULL,
    `id_medicamento` INT NOT NULL,
    `id_lote` INT NULL,
    `cantidad_despachada` INT NOT NULL,
    `tipo_despacho` ENUM('TOTAL', 'PARCIAL') COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'TOTAL',
    `usuario_despacho` VARCHAR(100) COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Farmacia',
    `fecha_despacho` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_despacho_receta` (`id_receta`),
    KEY `idx_despacho_detalle` (`id_receta_detalle`),
    KEY `idx_despacho_lote` (`id_lote`),
    CONSTRAINT `fk_despacho_receta` FOREIGN KEY (`id_receta`) REFERENCES `recetas` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_despacho_detalle` FOREIGN KEY (`id_receta_detalle`) REFERENCES `receta_detalles` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;

-- Tablas normalizadas de dispensación y venta de medicamentos (HU8 / HU14)
CREATE TABLE IF NOT EXISTS `dispensaciones` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `id_receta` INT NULL,
    `expediente_paciente` VARCHAR(20) COLLATE utf8mb4_spanish_ci NULL,
    `tipo_dispensacion` ENUM('RECETA', 'VENTA_DIRECTA') COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'RECETA',
    `modo` ENUM('TOTAL', 'PARCIAL') COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'TOTAL',
    `total_unidades` INT NOT NULL DEFAULT 0,
    `monto_total` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `usuario_despacho` VARCHAR(100) COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Farmacia',
    `fecha_dispensacion` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_dispensacion_receta` (`id_receta`),
    KEY `idx_dispensacion_fecha` (`fecha_dispensacion`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;

CREATE TABLE IF NOT EXISTS `detalle_dispensacion` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `id_dispensacion` INT NOT NULL,
    `id_medicamento` INT NOT NULL,
    `id_lote` INT NULL,
    `id_receta_detalle` INT NULL,
    `cantidad` INT NOT NULL,
    `precio_unitario` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `subtotal` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (`id`),
    KEY `idx_det_disp_dispensacion` (`id_dispensacion`),
    KEY `idx_det_disp_medicamento` (`id_medicamento`),
    CONSTRAINT `fk_det_disp_dispensacion` FOREIGN KEY (`id_dispensacion`) REFERENCES `dispensaciones` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_det_disp_medicamento` FOREIGN KEY (`id_medicamento`) REFERENCES `medicamentos` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;

-- ---------------------------------------------------------------------
-- 2. ACTUALIZACIONES DE FACTURACIÓN Y PAGOS (HU10, HU11, HU14)
-- ---------------------------------------------------------------------
CALL sp_medicore_add_col('facturas', 'folio', 'VARCHAR(30) COLLATE utf8mb4_spanish_ci NULL AFTER `id`');
CALL sp_medicore_add_col('facturas', 'expediente_paciente', 'VARCHAR(20) COLLATE utf8mb4_spanish_ci NULL AFTER `id_consulta`');
CALL sp_medicore_add_col('facturas', 'subtotal', 'DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `monto_medicamentos`');
CALL sp_medicore_add_col('facturas', 'impuestos', 'DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `subtotal`');

ALTER TABLE `facturas`
MODIFY COLUMN `id_consulta` INT NULL,
MODIFY COLUMN `estado` ENUM('Pendiente de pago', 'Parcial', 'Pagada') COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'Pendiente de pago';

CREATE TABLE IF NOT EXISTS `detalle_factura` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `id_factura` INT NOT NULL,
    `tipo_concepto` ENUM('CONSULTA', 'MEDICAMENTO', 'SERVICIO') COLLATE utf8mb4_spanish_ci NOT NULL DEFAULT 'SERVICIO',
    `id_referencia` INT NULL,
    `descripcion` VARCHAR(255) COLLATE utf8mb4_spanish_ci NOT NULL,
    `cantidad` INT NOT NULL DEFAULT 1,
    `precio_unitario` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `importe` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (`id`),
    KEY `idx_detalle_factura` (`id_factura`),
    CONSTRAINT `fk_detalle_factura` FOREIGN KEY (`id_factura`) REFERENCES `facturas` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;

CALL sp_medicore_add_col('pagos', 'usuario_registro', 'VARCHAR(100) COLLATE utf8mb4_spanish_ci NULL AFTER `metodo`');

-- Backfill seguro de folios, subtotales y expedientes en facturas existentes
UPDATE `facturas` f
LEFT JOIN `consultas` c ON f.id_consulta = c.id
SET
    f.folio = COALESCE(NULLIF(f.folio, ''), CONCAT('FAC-', LPAD(f.id, 4, '0'))),
    f.expediente_paciente = COALESCE(f.expediente_paciente, c.expediente_paciente),
    f.subtotal = IF(f.subtotal = 0, f.monto_consulta + f.monto_medicamentos, f.subtotal)
WHERE f.folio IS NULL OR f.folio = '' OR f.expediente_paciente IS NULL OR f.subtotal = 0;

-- ---------------------------------------------------------------------
-- 3. BITÁCORA DE AUDITORÍA DE ROLES Y PERMISOS (HU10 - CA-10.3)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `auditoria_roles` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `id_usuario_modificado` INT NOT NULL,
    `nombre_usuario_modificado` VARCHAR(120) COLLATE utf8mb4_spanish_ci NOT NULL,
    `rol_anterior` VARCHAR(50) COLLATE utf8mb4_spanish_ci NOT NULL,
    `rol_nuevo` VARCHAR(50) COLLATE utf8mb4_spanish_ci NOT NULL,
    `usuario_responsable` VARCHAR(120) COLLATE utf8mb4_spanish_ci NOT NULL,
    `motivo` VARCHAR(255) COLLATE utf8mb4_spanish_ci NULL,
    `fecha_cambio` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_auditoria_usuario` (`id_usuario_modificado`),
    KEY `idx_auditoria_fecha` (`fecha_cambio`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci;

-- ---------------------------------------------------------------------
-- 4. CITAS Y DATOS INICIALES COMPLEMENTARIOS
-- ---------------------------------------------------------------------
CALL sp_medicore_add_col('citas', 'motivo_cancelacion', 'VARCHAR(255) COLLATE utf8mb4_spanish_ci NULL AFTER `estado`');

DROP PROCEDURE IF EXISTS `sp_medicore_add_col`;

INSERT INTO `lotes_medicamentos` (`id_medicamento`, `numero_lote`, `proveedor`, `cantidad_inicial`, `cantidad_actual`, `fecha_caducidad`, `estado`)
SELECT
    m.id,
    COALESCE(NULLIF(m.lote, ''), CONCAT('L-', m.id, '-INI')),
    'Distribuidora Médica Central',
    GREATEST(0, m.existencia),
    GREATEST(0, m.existencia),
    COALESCE(m.caducidad, DATE_ADD(CURDATE(), INTERVAL 1 YEAR)),
    IF(m.existencia <= 0, 'AGOTADO', IF(COALESCE(m.caducidad, DATE_ADD(CURDATE(), INTERVAL 1 YEAR)) <= CURDATE(), 'CADUCADO', 'ACTIVO'))
FROM `medicamentos` m
WHERE NOT EXISTS (
    SELECT 1 FROM `lotes_medicamentos` lm WHERE lm.id_medicamento = m.id
);

UPDATE `recetas`
SET `estado` = 'Expirada'
WHERE `estado` IN ('Pendiente', 'Parcial')
  AND `fecha` < DATE_SUB(NOW(), INTERVAL 7 DAY);
