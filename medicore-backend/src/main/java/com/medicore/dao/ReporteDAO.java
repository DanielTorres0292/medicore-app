package com.medicore.dao;

import com.medicore.config.ConexionBD;
import com.medicore.exceptions.ValidacionNegocioException;
import com.medicore.models.ReporteResumen;

import java.sql.*;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * DAO para generación de reportes operativos y financieros por rango de fechas (HU14).
 */
public class ReporteDAO {

    public void validarRangoFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        if (fechaInicio == null || fechaFin == null) {
            throw new ValidacionNegocioException(400, "Debe especificar fechaInicio y fechaFin válidas (formato YYYY-MM-DD).");
        }
        if (fechaInicio.isAfter(fechaFin)) {
            throw new ValidacionNegocioException(400, "La fecha de inicio no puede ser posterior a la fecha de fin.");
        }
    }

    /**
     * HU14 (CA-14.1, CA-14.2, CA-14.3, CA-14.4):
     * Generar reporte consolidado de citas por estado, consultas realizadas,
     * ingresos por consultas médicas e ingresos por venta/dispensación de medicamentos.
     */
    public ReporteResumen generarReporteIngresos(LocalDate fechaInicio, LocalDate fechaFin) {
        validarRangoFechas(fechaInicio, fechaFin);

        ReporteResumen resumen = new ReporteResumen();
        resumen.setFechaInicio(fechaInicio.toString());
        resumen.setFechaFin(fechaFin.toString());

        String sqlCitas = "SELECT c.id, c.fecha, c.hora, c.estado, c.motivo, " +
                          "c.expediente_paciente, CONCAT(p.nombres, ' ', p.apellidos) AS nombre_paciente, " +
                          "COALESCE(u.nombre, 'Médico General') AS nombre_medico " +
                          "FROM citas c " +
                          "LEFT JOIN pacientes p ON c.expediente_paciente = p.expediente " +
                          "LEFT JOIN usuarios u ON c.id_medico = u.id " +
                          "WHERE c.fecha BETWEEN ? AND ? " +
                          "ORDER BY c.fecha DESC, c.hora DESC";

        String sqlConsultas = "SELECT COUNT(*) AS total FROM consultas WHERE DATE(fecha) BETWEEN ? AND ?";

        String sqlFacturado = "SELECT COALESCE(SUM(total), 0) AS total_facturado, COALESCE(SUM(saldo), 0) AS saldo_pendiente " +
                              "FROM facturas WHERE DATE(fecha) BETWEEN ? AND ?";

        // Ingresos efectivamente cobrados en el periodo vía pagos, prorrateando proporción de consulta vs medicamentos
        String sqlPagos = "SELECT pg.id AS id_pago, pg.id_factura, pg.monto, pg.metodo, pg.fecha, " +
                          "COALESCE(NULLIF(f.folio, ''), CONCAT('FAC-', LPAD(f.id, 4, '0'))) AS folio, " +
                          "f.monto_consulta, f.monto_medicamentos, f.total, " +
                          "CONCAT(p.nombres, ' ', p.apellidos) AS nombre_paciente " +
                          "FROM pagos pg " +
                          "INNER JOIN facturas f ON pg.id_factura = f.id " +
                          "LEFT JOIN consultas c ON f.id_consulta = c.id " +
                          "LEFT JOIN pacientes p ON COALESCE(f.expediente_paciente, c.expediente_paciente) = p.expediente " +
                          "WHERE DATE(pg.fecha) BETWEEN ? AND ? " +
                          "ORDER BY pg.fecha DESC";

        // Ventas directas de farmacia en dispensaciones (sin factura asociada)
        String sqlVentasDirectas = "SELECT d.id, d.expediente_paciente, d.total_unidades, d.monto_total, d.usuario_despacho, d.fecha_dispensacion " +
                                   "FROM dispensaciones d " +
                                   "WHERE d.tipo_dispensacion = 'VENTA_DIRECTA' AND DATE(d.fecha_dispensacion) BETWEEN ? AND ? " +
                                   "ORDER BY d.fecha_dispensacion DESC";

        try (Connection conn = ConexionBD.getConexion()) {
            // 1. Citas por estado (CA-14.2)
            int atendidas = 0;
            int canceladas = 0;
            int programadas = 0;

            try (PreparedStatement stmtCitas = conn.prepareStatement(sqlCitas)) {
                stmtCitas.setDate(1, Date.valueOf(fechaInicio));
                stmtCitas.setDate(2, Date.valueOf(fechaFin));
                try (ResultSet rs = stmtCitas.executeQuery()) {
                    while (rs.next()) {
                        String estado = rs.getString("estado");
                        if ("Atendida".equalsIgnoreCase(estado)) {
                            atendidas++;
                        } else if ("Cancelada".equalsIgnoreCase(estado)) {
                            canceladas++;
                        } else {
                            programadas++;
                        }

                        Map<String, Object> filaCita = new HashMap<>();
                        filaCita.put("id", rs.getInt("id"));
                        filaCita.put("fecha", rs.getString("fecha"));
                        filaCita.put("hora", rs.getString("hora"));
                        filaCita.put("estado", estado);
                        filaCita.put("motivo", rs.getString("motivo"));
                        filaCita.put("expediente", rs.getString("expediente_paciente"));
                        filaCita.put("paciente", rs.getString("nombre_paciente"));
                        filaCita.put("medico", rs.getString("nombre_medico"));
                        resumen.getDetalleCitas().add(filaCita);
                    }
                }
            }
            resumen.setCitasAtendidas(atendidas);
            resumen.setCitasCanceladas(canceladas);
            resumen.setCitasProgramadas(programadas);
            resumen.setTotalCitas(atendidas + canceladas + programadas);

            // 2. Consultas médicas realizadas (CA-14.2)
            try (PreparedStatement stmtCons = conn.prepareStatement(sqlConsultas)) {
                stmtCons.setDate(1, Date.valueOf(fechaInicio));
                stmtCons.setDate(2, Date.valueOf(fechaFin));
                try (ResultSet rs = stmtCons.executeQuery()) {
                    if (rs.next()) {
                        resumen.setTotalConsultas(rs.getInt("total"));
                    }
                }
            }

            // 3. Facturación emitida y saldo en el periodo
            try (PreparedStatement stmtFac = conn.prepareStatement(sqlFacturado)) {
                stmtFac.setDate(1, Date.valueOf(fechaInicio));
                stmtFac.setDate(2, Date.valueOf(fechaFin));
                try (ResultSet rs = stmtFac.executeQuery()) {
                    if (rs.next()) {
                        resumen.setTotalFacturado(redondear(rs.getDouble("total_facturado")));
                        resumen.setSaldoPorCobrar(redondear(rs.getDouble("saldo_pendiente")));
                    }
                }
            }

            // 4. Desglose de ingresos cobrados por consultas vs medicamentos (CA-14.3, CA-14.4)
            double ingresosConsultas = 0.0;
            double ingresosMedicamentos = 0.0;

            try (PreparedStatement stmtPagos = conn.prepareStatement(sqlPagos)) {
                stmtPagos.setDate(1, Date.valueOf(fechaInicio));
                stmtPagos.setDate(2, Date.valueOf(fechaFin));
                try (ResultSet rs = stmtPagos.executeQuery()) {
                    while (rs.next()) {
                        double montoPago = rs.getDouble("monto");
                        double baseConsulta = Math.max(0.0, rs.getDouble("monto_consulta"));
                        double baseMed = Math.max(0.0, rs.getDouble("monto_medicamentos"));
                        double sumaBase = baseConsulta + baseMed;

                        double porcionConsulta;
                        double porcionMed;
                        if (sumaBase > 0) {
                            porcionConsulta = redondear(montoPago * (baseConsulta / sumaBase));
                            porcionMed = redondear(montoPago - porcionConsulta);
                        } else {
                            porcionConsulta = montoPago;
                            porcionMed = 0.0;
                        }

                        ingresosConsultas += porcionConsulta;
                        ingresosMedicamentos += porcionMed;

                        Map<String, Object> filaIngreso = new HashMap<>();
                        filaIngreso.put("referencia", rs.getString("folio"));
                        filaIngreso.put("fecha", rs.getTimestamp("fecha") != null ? rs.getTimestamp("fecha").toString() : "");
                        filaIngreso.put("paciente", rs.getString("nombre_paciente") != null ? rs.getString("nombre_paciente") : "Paciente");
                        filaIngreso.put("origen", "Factura / Cobro Caja");
                        filaIngreso.put("metodo", rs.getString("metodo"));
                        filaIngreso.put("montoConsulta", porcionConsulta);
                        filaIngreso.put("montoMedicamentos", porcionMed);
                        filaIngreso.put("montoTotal", redondear(montoPago));
                        resumen.getDetalleIngresos().add(filaIngreso);
                    }
                }
            }

            // 5. Sumar ventas directas registradas en farmacia (CA-14.3)
            try (PreparedStatement stmtVent = conn.prepareStatement(sqlVentasDirectas)) {
                stmtVent.setDate(1, Date.valueOf(fechaInicio));
                stmtVent.setDate(2, Date.valueOf(fechaFin));
                try (ResultSet rs = stmtVent.executeQuery()) {
                    while (rs.next()) {
                        double montoVenta = rs.getDouble("monto_total");
                        if (montoVenta <= 0) continue;

                        ingresosMedicamentos += montoVenta;

                        Map<String, Object> filaIngreso = new HashMap<>();
                        filaIngreso.put("referencia", "DISP-" + String.format("%04d", rs.getInt("id")));
                        filaIngreso.put("fecha", rs.getTimestamp("fecha_dispensacion") != null ? rs.getTimestamp("fecha_dispensacion").toString() : "");
                        filaIngreso.put("paciente", rs.getString("expediente_paciente") != null ? rs.getString("expediente_paciente") : "Público General");
                        filaIngreso.put("origen", "Venta Directa Farmacia (" + rs.getInt("total_unidades") + " pz)");
                        filaIngreso.put("metodo", "Farmacia");
                        filaIngreso.put("montoConsulta", 0.0);
                        filaIngreso.put("montoMedicamentos", redondear(montoVenta));
                        filaIngreso.put("montoTotal", redondear(montoVenta));
                        resumen.getDetalleIngresos().add(filaIngreso);
                    }
                }
            }

            resumen.setIngresosConsultas(redondear(ingresosConsultas));
            resumen.setIngresosMedicamentos(redondear(ingresosMedicamentos));
            resumen.setTotalIngresos(redondear(resumen.getIngresosConsultas() + resumen.getIngresosMedicamentos()));

        } catch (SQLException e) {
            throw new RuntimeException("Error en base de datos al generar reporte: " + e.getMessage());
        }

        return resumen;
    }

    private double redondear(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
