package com.medicore.dao;

import com.medicore.config.ConexionBD;
import com.medicore.models.Factura;
import com.medicore.models.Pago;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class FacturaDAO {

    // Obtener todas las facturas con datos del paciente y médico
    public List<Factura> obtenerTodas() {
        List<Factura> lista = new ArrayList<>();
        String sql = "SELECT f.id, f.id_consulta, f.monto_consulta, f.monto_medicamentos, f.total, f.saldo, f.estado, f.fecha, " +
                     "CONCAT(p.nombres, ' ', p.apellidos) AS paciente, " +
                     "p.expediente, " +
                     "u.nombre AS medico " +
                     "FROM facturas f " +
                     "INNER JOIN consultas c ON f.id_consulta = c.id " +
                     "INNER JOIN pacientes p ON c.expediente_paciente = p.expediente " +
                     "INNER JOIN usuarios u ON c.id_medico = u.id " +
                     "ORDER BY f.id DESC";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Factura f = new Factura();
                f.setId(rs.getInt("id"));
                f.setIdConsulta(rs.getInt("id_consulta"));
                f.setMontoConsulta(rs.getDouble("monto_consulta"));
                f.setMontoMedicamentos(rs.getDouble("monto_medicamentos"));
                f.setTotal(rs.getDouble("total"));
                f.setSaldo(rs.getDouble("saldo"));
                f.setEstado(rs.getString("estado"));
                f.setFecha(rs.getTimestamp("fecha") != null ? rs.getTimestamp("fecha").toString() : "");
                f.setPaciente(rs.getString("paciente"));
                f.setExpediente(rs.getString("expediente"));
                f.setMedico(rs.getString("medico"));
                lista.add(f);
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener facturas: " + e.getMessage());
        }
        return lista;
    }

    // Obtener historial de pagos o abonos de una factura específica
    public List<Pago> obtenerPagosPorFactura(int idFactura) {
        List<Pago> lista = new ArrayList<>();
        String sql = "SELECT id, id_factura, monto, metodo, fecha FROM pagos WHERE id_factura = ? ORDER BY id DESC";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, idFactura);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Pago p = new Pago(
                            rs.getInt("id"),
                            rs.getInt("id_factura"),
                            rs.getDouble("monto"),
                            rs.getString("metodo"),
                            rs.getTimestamp("fecha") != null ? rs.getTimestamp("fecha").toString() : ""
                    );
                    lista.add(p);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener pagos de la factura " + idFactura + ": " + e.getMessage());
        }
        return lista;
    }

    // HU11: Registrar pago y actualizar saldo de la factura
    public boolean registrarPago(Pago pago) {
        String sqlPago = "INSERT INTO pagos (id_factura, monto, metodo) VALUES (?, ?, ?)";
        String sqlFactura = "UPDATE facturas SET saldo = GREATEST(0.00, saldo - ?), " +
                            "estado = IF(saldo - ? <= 0, 'Pagada', 'Pendiente de pago') WHERE id = ?";

        try (Connection conn = ConexionBD.getConexion()) {
            conn.setAutoCommit(false); // Iniciar transacción

            try (PreparedStatement stmtPago = conn.prepareStatement(sqlPago);
                 PreparedStatement stmtFactura = conn.prepareStatement(sqlFactura)) {

                // 1. Insertar el abono
                stmtPago.setInt(1, pago.getIdFactura());
                stmtPago.setDouble(2, pago.getMonto());
                stmtPago.setString(3, pago.getMetodo());
                stmtPago.executeUpdate();

                // 2. Descontar el saldo y actualizar estado
                stmtFactura.setDouble(1, pago.getMonto());
                stmtFactura.setDouble(2, pago.getMonto());
                stmtFactura.setInt(3, pago.getIdFactura());
                stmtFactura.executeUpdate();

                conn.commit(); // Confirmar cambios
                return true;

            } catch (SQLException ex) {
                conn.rollback();
                System.err.println("Error en transacción de pago: " + ex.getMessage());
                return false;
            }
        } catch (SQLException e) {
            System.err.println("Error de conexión: " + e.getMessage());
            return false;
        }
    }
}
