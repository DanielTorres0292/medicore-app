package com.medicore.dao;

import com.medicore.config.ConexionBD;
import com.medicore.models.Receta;
import com.medicore.models.RecetaDetalle;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class RecetaDAO {

    // HU7: Emitir receta médica con sus detalles (transaccional)
    public boolean registrar(Receta receta) {
        String sqlReceta = "INSERT INTO recetas (id_consulta, estado) VALUES (?, 'Pendiente')";
        String sqlDetalle = "INSERT INTO receta_detalles (id_receta, id_medicamento, dosis, dias, cantidad_solicitada) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = ConexionBD.getConexion()) {
            conn.setAutoCommit(false); // Transacción manual

            try (PreparedStatement stmtReceta = conn.prepareStatement(sqlReceta, Statement.RETURN_GENERATED_KEYS)) {
                stmtReceta.setInt(1, receta.getIdConsulta());
                stmtReceta.executeUpdate();

                try (ResultSet rs = stmtReceta.getGeneratedKeys()) {
                    if (rs.next()) {
                        int idRecetaGenerado = rs.getInt(1);

                        try (PreparedStatement stmtDetalle = conn.prepareStatement(sqlDetalle)) {
                            for (RecetaDetalle detalle : receta.getDetalles()) {
                                stmtDetalle.setInt(1, idRecetaGenerado);
                                stmtDetalle.setInt(2, detalle.getIdMedicamento());
                                stmtDetalle.setString(3, detalle.getDosis());
                                stmtDetalle.setInt(4, detalle.getDias());
                                stmtDetalle.setInt(5, detalle.getCantidadSolicitada());
                                stmtDetalle.addBatch();
                            }
                            stmtDetalle.executeBatch();
                        }
                    }
                }
                conn.commit();
                return true;

            } catch (SQLException ex) {
                conn.rollback();
                System.err.println("Error en transacción de receta: " + ex.getMessage());
                return false;
            }
        } catch (SQLException e) {
            System.err.println("Error de conexión: " + e.getMessage());
            return false;
        }
    }

    // Obtener todas las recetas con datos del paciente, médico y detalles
    public List<Receta> obtenerTodas() {
        List<Receta> lista = new ArrayList<>();
        String sqlRecetas = "SELECT r.id, r.id_consulta, r.estado, r.fecha, " +
                            "CONCAT(p.nombres, ' ', p.apellidos) AS paciente, " +
                            "p.expediente, " +
                            "u.nombre AS medico, " +
                            "c.diagnostico " +
                            "FROM recetas r " +
                            "INNER JOIN consultas c ON r.id_consulta = c.id " +
                            "INNER JOIN pacientes p ON c.expediente_paciente = p.expediente " +
                            "INNER JOIN usuarios u ON c.id_medico = u.id " +
                            "ORDER BY (r.estado = 'Pendiente') DESC, r.id DESC";

        String sqlDetalles = "SELECT rd.id, rd.id_receta, rd.id_medicamento, rd.dosis, rd.dias, rd.cantidad_solicitada, " +
                             "m.nombre AS nombre_medicamento, m.existencia AS existencia_actual, m.lote, m.precio AS precio_unitario " +
                             "FROM receta_detalles rd " +
                             "INNER JOIN medicamentos m ON rd.id_medicamento = m.id " +
                             "WHERE rd.id_receta = ?";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmtRecetas = conn.prepareStatement(sqlRecetas);
             ResultSet rsRecetas = stmtRecetas.executeQuery()) {

            while (rsRecetas.next()) {
                Receta r = new Receta();
                r.setId(rsRecetas.getInt("id"));
                r.setIdConsulta(rsRecetas.getInt("id_consulta"));
                r.setEstado(rsRecetas.getString("estado"));
                r.setFecha(rsRecetas.getTimestamp("fecha") != null ? rsRecetas.getTimestamp("fecha").toString() : "");
                r.setPaciente(rsRecetas.getString("paciente"));
                r.setExpediente(rsRecetas.getString("expediente"));
                r.setMedico(rsRecetas.getString("medico"));
                r.setDiagnostico(rsRecetas.getString("diagnostico"));

                // Consultar detalles de esta receta
                try (PreparedStatement stmtDet = conn.prepareStatement(sqlDetalles)) {
                    stmtDet.setInt(1, r.getId());
                    try (ResultSet rsDet = stmtDet.executeQuery()) {
                        List<RecetaDetalle> detalles = new ArrayList<>();
                        while (rsDet.next()) {
                            RecetaDetalle det = new RecetaDetalle();
                            det.setId(rsDet.getInt("id"));
                            det.setIdReceta(rsDet.getInt("id_receta"));
                            det.setIdMedicamento(rsDet.getInt("id_medicamento"));
                            det.setDosis(rsDet.getString("dosis"));
                            det.setDias(rsDet.getInt("dias"));
                            det.setCantidadSolicitada(rsDet.getInt("cantidad_solicitada"));
                            det.setNombreMedicamento(rsDet.getString("nombre_medicamento"));
                            det.setExistenciaActual(rsDet.getInt("existencia_actual"));
                            det.setLote(rsDet.getString("lote"));
                            det.setPrecioUnitario(rsDet.getDouble("precio_unitario"));
                            detalles.add(det);
                        }
                        r.setDetalles(detalles);
                    }
                }
                lista.add(r);
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener recetas: " + e.getMessage());
        }
        return lista;
    }

    // Surtir receta: descuenta stock del inventario y cambia estado a 'Surtida' (Transaccional)
    public boolean surtirReceta(int idReceta) {
        String sqlVerificar = "SELECT estado FROM recetas WHERE id = ?";
        String sqlDetalles = "SELECT rd.id_medicamento, rd.cantidad_solicitada, m.nombre, m.existencia " +
                             "FROM receta_detalles rd " +
                             "INNER JOIN medicamentos m ON rd.id_medicamento = m.id " +
                             "WHERE rd.id_receta = ?";
        String sqlDescontarStock = "UPDATE medicamentos SET existencia = existencia - ? WHERE id = ?";
        String sqlActualizarReceta = "UPDATE recetas SET estado = 'Surtida' WHERE id = ?";

        try (Connection conn = ConexionBD.getConexion()) {
            conn.setAutoCommit(false); // Iniciar transacción

            try {
                // 1. Verificar si la receta existe y no ha sido surtida
                try (PreparedStatement stmtVer = conn.prepareStatement(sqlVerificar)) {
                    stmtVer.setInt(1, idReceta);
                    try (ResultSet rs = stmtVer.executeQuery()) {
                        if (!rs.next()) {
                            throw new RuntimeException("La receta con folio #" + idReceta + " no existe.");
                        }
                        if ("Surtida".equalsIgnoreCase(rs.getString("estado"))) {
                            throw new RuntimeException("Esta receta ya fue surtida previamente.");
                        }
                    }
                }

                // 2. Obtener los medicamentos de la receta y verificar stock suficiente
                List<int[]> itemsADescontar = new ArrayList<>();
                try (PreparedStatement stmtDet = conn.prepareStatement(sqlDetalles)) {
                    stmtDet.setInt(1, idReceta);
                    try (ResultSet rs = stmtDet.executeQuery()) {
                        while (rs.next()) {
                            int idMed = rs.getInt("id_medicamento");
                            int cant = rs.getInt("cantidad_solicitada");
                            String nombreMed = rs.getString("nombre");
                            int stock = rs.getInt("existencia");

                            if (stock < cant) {
                                throw new RuntimeException("Stock insuficiente para: '" + nombreMed + 
                                                           "' (Disponible: " + stock + ", Requerido: " + cant + ").");
                            }
                            itemsADescontar.add(new int[]{idMed, cant});
                        }
                    }
                }

                if (itemsADescontar.isEmpty()) {
                    throw new RuntimeException("La receta no contiene medicamentos para surtir.");
                }

                // 3. Descontar el stock de cada medicamento
                try (PreparedStatement stmtStock = conn.prepareStatement(sqlDescontarStock)) {
                    for (int[] item : itemsADescontar) {
                        stmtStock.setInt(1, item[1]); // cantidad
                        stmtStock.setInt(2, item[0]); // id_medicamento
                        stmtStock.addBatch();
                    }
                    stmtStock.executeBatch();
                }

                // 4. Actualizar estado de la receta a 'Surtida'
                try (PreparedStatement stmtRec = conn.prepareStatement(sqlActualizarReceta)) {
                    stmtRec.setInt(1, idReceta);
                    stmtRec.executeUpdate();
                }

                conn.commit(); // Confirmar cambios
                return true;

            } catch (Exception ex) {
                conn.rollback(); // Revertir todo si falta stock o hay error
                throw new RuntimeException(ex.getMessage());
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error en base de datos: " + e.getMessage());
        }
    }

    // HU12: Obtener recetas emitidas para una consulta específica
    public List<Receta> obtenerPorConsulta(int idConsulta) {
        List<Receta> lista = new ArrayList<>();
        String sqlRecetas = "SELECT r.id, r.id_consulta, r.estado, r.fecha " +
                            "FROM recetas r WHERE r.id_consulta = ? ORDER BY r.id ASC";

        String sqlDetalles = "SELECT rd.id, rd.id_receta, rd.id_medicamento, rd.dosis, rd.dias, rd.cantidad_solicitada, " +
                             "m.nombre AS nombre_medicamento, m.existencia AS existencia_actual, m.lote, m.precio AS precio_unitario " +
                             "FROM receta_detalles rd " +
                             "INNER JOIN medicamentos m ON rd.id_medicamento = m.id " +
                             "WHERE rd.id_receta = ?";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmtRecetas = conn.prepareStatement(sqlRecetas)) {
            stmtRecetas.setInt(1, idConsulta);
            try (ResultSet rsRecetas = stmtRecetas.executeQuery()) {
                while (rsRecetas.next()) {
                    Receta r = new Receta();
                    r.setId(rsRecetas.getInt("id"));
                    r.setIdConsulta(rsRecetas.getInt("id_consulta"));
                    r.setEstado(rsRecetas.getString("estado"));
                    r.setFecha(rsRecetas.getTimestamp("fecha") != null ? rsRecetas.getTimestamp("fecha").toString() : "");

                    try (PreparedStatement stmtDet = conn.prepareStatement(sqlDetalles)) {
                        stmtDet.setInt(1, r.getId());
                        try (ResultSet rsDet = stmtDet.executeQuery()) {
                            List<RecetaDetalle> detalles = new ArrayList<>();
                            while (rsDet.next()) {
                                RecetaDetalle det = new RecetaDetalle();
                                det.setId(rsDet.getInt("id"));
                                det.setIdReceta(rsDet.getInt("id_receta"));
                                det.setIdMedicamento(rsDet.getInt("id_medicamento"));
                                det.setDosis(rsDet.getString("dosis"));
                                det.setDias(rsDet.getInt("dias"));
                                det.setCantidadSolicitada(rsDet.getInt("cantidad_solicitada"));
                                det.setNombreMedicamento(rsDet.getString("nombre_medicamento"));
                                det.setExistenciaActual(rsDet.getInt("existencia_actual"));
                                det.setLote(rsDet.getString("lote"));
                                det.setPrecioUnitario(rsDet.getDouble("precio_unitario"));
                                detalles.add(det);
                            }
                            r.setDetalles(detalles);
                        }
                    }
                    lista.add(r);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener recetas de la consulta: " + e.getMessage());
        }
        return lista;
    }
}
