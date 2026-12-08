package com.medicore.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Inicializador seguro e idempotente para asegurar que las tablas y columnas
 * del Sprint 3 existan en medicore_db al iniciar el servidor.
 */
public final class EsquemaSprint3 {

    private EsquemaSprint3() {}

    public static void inicializar() {
        try (Connection conn = ConexionBD.getConexion();
             Statement stmt = conn.createStatement()) {

            // 1. Asegurar cantidad_entregada en receta_detalles
            if (!existeColumna(conn, "receta_detalles", "cantidad_entregada")) {
                stmt.execute("ALTER TABLE receta_detalles ADD COLUMN cantidad_entregada INT NOT NULL DEFAULT 0 AFTER cantidad_solicitada");
            }

            // 2. Asegurar ENUM completo en recetas.estado
            stmt.execute("ALTER TABLE recetas MODIFY COLUMN estado ENUM('Pendiente', 'Parcial', 'Surtida', 'Expirada') NOT NULL DEFAULT 'Pendiente'");

            // 3. Tabla lotes_medicamentos y columna proveedor (HU15)
            stmt.execute("CREATE TABLE IF NOT EXISTS lotes_medicamentos (" +
                    "id INT NOT NULL AUTO_INCREMENT, " +
                    "id_medicamento INT NOT NULL, " +
                    "numero_lote VARCHAR(50) NOT NULL, " +
                    "proveedor VARCHAR(150) NOT NULL DEFAULT 'Proveedor General', " +
                    "cantidad_inicial INT NOT NULL, " +
                    "cantidad_actual INT NOT NULL, " +
                    "fecha_caducidad DATE NOT NULL, " +
                    "fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "estado ENUM('ACTIVO', 'AGOTADO', 'CADUCADO') DEFAULT 'ACTIVO', " +
                    "PRIMARY KEY (id), " +
                    "KEY idx_lote_medicamento (id_medicamento), " +
                    "KEY idx_lote_caducidad (fecha_caducidad), " +
                    "CONSTRAINT fk_lotes_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamentos (id) ON DELETE CASCADE" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci");

            if (!existeColumna(conn, "lotes_medicamentos", "proveedor")) {
                stmt.execute("ALTER TABLE lotes_medicamentos ADD COLUMN proveedor VARCHAR(150) NOT NULL DEFAULT 'Proveedor General' AFTER numero_lote");
            }

            // 4. Tablas despachos_receta, dispensaciones y detalle_dispensacion (HU8)
            stmt.execute("CREATE TABLE IF NOT EXISTS despachos_receta (" +
                    "id INT NOT NULL AUTO_INCREMENT, " +
                    "id_receta INT NOT NULL, " +
                    "id_receta_detalle INT NOT NULL, " +
                    "id_medicamento INT NOT NULL, " +
                    "id_lote INT NULL, " +
                    "cantidad_despachada INT NOT NULL, " +
                    "tipo_despacho ENUM('TOTAL', 'PARCIAL') NOT NULL DEFAULT 'TOTAL', " +
                    "usuario_despacho VARCHAR(100) NOT NULL DEFAULT 'Farmacia', " +
                    "fecha_despacho TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "PRIMARY KEY (id), " +
                    "KEY idx_despacho_receta (id_receta)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci");

            stmt.execute("CREATE TABLE IF NOT EXISTS dispensaciones (" +
                    "id INT NOT NULL AUTO_INCREMENT, " +
                    "id_receta INT NULL, " +
                    "expediente_paciente VARCHAR(20) NULL, " +
                    "tipo_dispensacion ENUM('RECETA', 'VENTA_DIRECTA') NOT NULL DEFAULT 'RECETA', " +
                    "modo ENUM('TOTAL', 'PARCIAL') NOT NULL DEFAULT 'TOTAL', " +
                    "total_unidades INT NOT NULL DEFAULT 0, " +
                    "monto_total DECIMAL(10,2) NOT NULL DEFAULT 0.00, " +
                    "usuario_despacho VARCHAR(100) NOT NULL DEFAULT 'Farmacia', " +
                    "fecha_dispensacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "PRIMARY KEY (id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci");

            stmt.execute("CREATE TABLE IF NOT EXISTS detalle_dispensacion (" +
                    "id INT NOT NULL AUTO_INCREMENT, " +
                    "id_dispensacion INT NOT NULL, " +
                    "id_medicamento INT NOT NULL, " +
                    "id_lote INT NULL, " +
                    "id_receta_detalle INT NULL, " +
                    "cantidad INT NOT NULL, " +
                    "precio_unitario DECIMAL(10,2) NOT NULL DEFAULT 0.00, " +
                    "subtotal DECIMAL(10,2) NOT NULL DEFAULT 0.00, " +
                    "PRIMARY KEY (id), " +
                    "CONSTRAINT fk_det_disp_dispensacion FOREIGN KEY (id_dispensacion) REFERENCES dispensaciones (id) ON DELETE CASCADE" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci");

            // 5. Actualizaciones de facturas y detalle_factura (HU10, HU11)
            if (!existeColumna(conn, "facturas", "folio")) {
                stmt.execute("ALTER TABLE facturas ADD COLUMN folio VARCHAR(30) NULL AFTER id");
            }
            if (!existeColumna(conn, "facturas", "expediente_paciente")) {
                stmt.execute("ALTER TABLE facturas ADD COLUMN expediente_paciente VARCHAR(20) NULL AFTER id_consulta");
            }
            if (!existeColumna(conn, "facturas", "subtotal")) {
                stmt.execute("ALTER TABLE facturas ADD COLUMN subtotal DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER monto_medicamentos");
            }
            if (!existeColumna(conn, "facturas", "impuestos")) {
                stmt.execute("ALTER TABLE facturas ADD COLUMN impuestos DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER subtotal");
            }
            stmt.execute("ALTER TABLE facturas MODIFY COLUMN id_consulta INT NULL");
            stmt.execute("ALTER TABLE facturas MODIFY COLUMN estado ENUM('Pendiente de pago', 'Parcial', 'Pagada') NOT NULL DEFAULT 'Pendiente de pago'");

            stmt.execute("CREATE TABLE IF NOT EXISTS detalle_factura (" +
                    "id INT NOT NULL AUTO_INCREMENT, " +
                    "id_factura INT NOT NULL, " +
                    "tipo_concepto ENUM('CONSULTA', 'MEDICAMENTO', 'SERVICIO') NOT NULL DEFAULT 'SERVICIO', " +
                    "id_referencia INT NULL, " +
                    "descripcion VARCHAR(255) NOT NULL, " +
                    "cantidad INT NOT NULL DEFAULT 1, " +
                    "precio_unitario DECIMAL(10,2) NOT NULL DEFAULT 0.00, " +
                    "importe DECIMAL(10,2) NOT NULL DEFAULT 0.00, " +
                    "PRIMARY KEY (id), " +
                    "CONSTRAINT fk_detalle_factura FOREIGN KEY (id_factura) REFERENCES facturas (id) ON DELETE CASCADE" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci");

            if (!existeColumna(conn, "pagos", "usuario_registro")) {
                stmt.execute("ALTER TABLE pagos ADD COLUMN usuario_registro VARCHAR(100) NULL AFTER metodo");
            }

            stmt.execute("UPDATE facturas f LEFT JOIN consultas c ON f.id_consulta = c.id " +
                    "SET f.folio = COALESCE(NULLIF(f.folio, ''), CONCAT('FAC-', LPAD(f.id, 4, '0'))), " +
                    "f.expediente_paciente = COALESCE(f.expediente_paciente, c.expediente_paciente), " +
                    "f.subtotal = IF(f.subtotal = 0, f.monto_consulta + f.monto_medicamentos, f.subtotal) " +
                    "WHERE f.folio IS NULL OR f.folio = '' OR f.expediente_paciente IS NULL");

            // 6. Tabla auditoria_roles (HU10)
            stmt.execute("CREATE TABLE IF NOT EXISTS auditoria_roles (" +
                    "id INT NOT NULL AUTO_INCREMENT, " +
                    "id_usuario_modificado INT NOT NULL, " +
                    "nombre_usuario_modificado VARCHAR(120) NOT NULL, " +
                    "rol_anterior VARCHAR(50) NOT NULL, " +
                    "rol_nuevo VARCHAR(50) NOT NULL, " +
                    "usuario_responsable VARCHAR(120) NOT NULL, " +
                    "motivo VARCHAR(255) NULL, " +
                    "fecha_cambio TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "PRIMARY KEY (id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci");

            // 7. Columna motivo_cancelacion en citas
            if (!existeColumna(conn, "citas", "motivo_cancelacion")) {
                stmt.execute("ALTER TABLE citas ADD COLUMN motivo_cancelacion VARCHAR(255) NULL AFTER estado");
            }

            // 8. Poblar lotes si está vacío para consistencia FEFO
            stmt.execute("INSERT INTO lotes_medicamentos (id_medicamento, numero_lote, proveedor, cantidad_inicial, cantidad_actual, fecha_caducidad, estado) " +
                    "SELECT m.id, COALESCE(NULLIF(m.lote, ''), CONCAT('L-', m.id, '-INI')), 'Distribuidora Médica Central', " +
                    "GREATEST(0, m.existencia), GREATEST(0, m.existencia), COALESCE(m.caducidad, DATE_ADD(CURDATE(), INTERVAL 1 YEAR)), " +
                    "IF(m.existencia <= 0, 'AGOTADO', IF(COALESCE(m.caducidad, DATE_ADD(CURDATE(), INTERVAL 1 YEAR)) <= CURDATE(), 'CADUCADO', 'ACTIVO')) " +
                    "FROM medicamentos m WHERE NOT EXISTS (SELECT 1 FROM lotes_medicamentos lm WHERE lm.id_medicamento = m.id)");

        } catch (SQLException e) {
            System.err.println("[EsquemaSprint3] Aviso al inicializar esquema: " + e.getMessage());
        }
    }

    private static boolean existeColumna(Connection conn, String tabla, String columna) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getColumns(conn.getCatalog(), null, tabla, columna)) {
            if (rs.next()) return true;
        }
        try (ResultSet rs = meta.getColumns(conn.getCatalog(), null, tabla.toUpperCase(), columna.toUpperCase())) {
            return rs.next();
        }
    }
}
