package com.medicore.dao;

import com.medicore.config.ConexionBD;
import com.medicore.models.LoteMedicamento;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LoteDAO {

    /**
     * HU15 (CA-15.1, CA-15.2, CA-15.3): Validación pura de los datos de entrada de un lote.
     */
    public void validarEntradaLote(LoteMedicamento lote, LocalDate fechaReferencia) {
        if (lote == null) {
            throw new IllegalArgumentException("Los datos del lote son obligatorios.");
        }
        if (lote.getIdMedicamento() <= 0) {
            throw new IllegalArgumentException("Debe seleccionar un medicamento del catálogo.");
        }
        if (lote.getNumeroLote() == null || lote.getNumeroLote().trim().isEmpty()) {
            throw new IllegalArgumentException("El número de lote es obligatorio.");
        }
        if (lote.getCantidadInicial() <= 0) {
            throw new IllegalArgumentException("La cantidad de piezas ingresadas debe ser mayor a 0.");
        }
        if (lote.getFechaCaducidad() == null) {
            throw new IllegalArgumentException("La fecha de caducidad es obligatoria.");
        }
        if (lote.getProveedor() == null || lote.getProveedor().trim().isEmpty()) {
            throw new IllegalArgumentException("El proveedor del medicamento es obligatorio.");
        }
        // CA-15.2: La fecha de caducidad debe ser estrictamente futura (> hoy)
        if (!lote.getFechaCaducidad().isAfter(fechaReferencia)) {
            throw new IllegalArgumentException("No se permite registrar un lote con fecha de caducidad vencida o igual a hoy; debe ser una fecha futura.");
        }
    }

    // HU15: Registrar entrada de lote con validaciones obligatorias y suma automática al stock
    public boolean registrarLote(LoteMedicamento lote) {
        validarEntradaLote(lote, LocalDate.now());

        String sqlInsertLote = "INSERT INTO lotes_medicamentos " +
                "(id_medicamento, numero_lote, proveedor, cantidad_inicial, cantidad_actual, fecha_caducidad, estado) " +
                "VALUES (?, ?, ?, ?, ?, ?, 'ACTIVO')";

        String sqlUpdateStock = "UPDATE medicamentos " +
                "SET existencia = existencia + ?, " +
                "caducidad = CASE WHEN caducidad IS NULL OR caducidad <= CURDATE() OR caducidad > ? THEN ? ELSE caducidad END, " +
                "lote = ? " +
                "WHERE id = ?";

        try (Connection conn = ConexionBD.getConexion()) {
            conn.setAutoCommit(false);

            try (PreparedStatement stmtLote = conn.prepareStatement(sqlInsertLote, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement stmtStock = conn.prepareStatement(sqlUpdateStock)) {

                stmtLote.setInt(1, lote.getIdMedicamento());
                stmtLote.setString(2, lote.getNumeroLote().trim());
                stmtLote.setString(3, lote.getProveedor().trim());
                stmtLote.setInt(4, lote.getCantidadInicial());
                stmtLote.setInt(5, lote.getCantidadInicial());
                stmtLote.setDate(6, Date.valueOf(lote.getFechaCaducidad()));
                stmtLote.executeUpdate();

                try (ResultSet rs = stmtLote.getGeneratedKeys()) {
                    if (rs.next()) {
                        lote.setId(rs.getInt(1));
                    }
                }

                // Incrementar existencia general del medicamento y actualizar lote/caducidad vigente más próxima
                stmtStock.setInt(1, lote.getCantidadInicial());
                stmtStock.setDate(2, Date.valueOf(lote.getFechaCaducidad()));
                stmtStock.setDate(3, Date.valueOf(lote.getFechaCaducidad()));
                stmtStock.setString(4, lote.getNumeroLote().trim());
                stmtStock.setInt(5, lote.getIdMedicamento());
                int updated = stmtStock.executeUpdate();
                if (updated == 0) {
                    throw new IllegalArgumentException("El medicamento seleccionado no existe en el catálogo.");
                }

                conn.commit();
                return true;
            } catch (IllegalArgumentException ex) {
                conn.rollback();
                throw ex;
            } catch (SQLException ex) {
                conn.rollback();
                System.err.println("Error al registrar lote: " + ex.getMessage());
                throw new RuntimeException("Error en base de datos al registrar lote: " + ex.getMessage());
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error de conexión al registrar lote: " + e.getMessage());
        }
    }

    // Listar todos los lotes registrados con proveedor y orden FEFO
    public List<LoteMedicamento> obtenerTodos() {
        List<LoteMedicamento> lista = new ArrayList<>();
        String sql = "SELECT lm.id, lm.id_medicamento, m.nombre AS nombre_medicamento, lm.numero_lote, " +
                "lm.proveedor, lm.cantidad_inicial, lm.cantidad_actual, lm.fecha_caducidad, lm.fecha_registro, lm.estado " +
                "FROM lotes_medicamentos lm " +
                "INNER JOIN medicamentos m ON lm.id_medicamento = m.id " +
                "ORDER BY lm.fecha_caducidad ASC, lm.id DESC";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearLote(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error al listar lotes: " + e.getMessage());
        }
        return lista;
    }

    // Listar lotes específicos de un medicamento ordenados FEFO
    public List<LoteMedicamento> obtenerPorMedicamento(int idMedicamento) {
        List<LoteMedicamento> lista = new ArrayList<>();
        String sql = "SELECT lm.id, lm.id_medicamento, m.nombre AS nombre_medicamento, lm.numero_lote, " +
                "lm.proveedor, lm.cantidad_inicial, lm.cantidad_actual, lm.fecha_caducidad, lm.fecha_registro, lm.estado " +
                "FROM lotes_medicamentos lm " +
                "INNER JOIN medicamentos m ON lm.id_medicamento = m.id " +
                "WHERE lm.id_medicamento = ? " +
                "ORDER BY lm.fecha_caducidad ASC, lm.id ASC";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idMedicamento);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearLote(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al listar lotes por medicamento: " + e.getMessage());
        }
        return lista;
    }

    private LoteMedicamento mapearLote(ResultSet rs) throws SQLException {
        LoteMedicamento lm = new LoteMedicamento();
        lm.setId(rs.getInt("id"));
        lm.setIdMedicamento(rs.getInt("id_medicamento"));
        lm.setNombreMedicamento(rs.getString("nombre_medicamento"));
        lm.setNumeroLote(rs.getString("numero_lote"));
        lm.setProveedor(rs.getString("proveedor"));
        lm.setCantidadInicial(rs.getInt("cantidad_inicial"));
        lm.setCantidadActual(rs.getInt("cantidad_actual"));
        Date fechaCad = rs.getDate("fecha_caducidad");
        if (fechaCad != null) {
            lm.setFechaCaducidad(fechaCad.toLocalDate());
        }
        Timestamp fechaReg = rs.getTimestamp("fecha_registro");
        lm.setFechaRegistro(fechaReg != null ? fechaReg.toString() : "");
        if (lm.getCantidadActual() <= 0) {
            lm.setEstado("AGOTADO");
        } else if (lm.isCaducado()) {
            lm.setEstado("CADUCADO");
        } else {
            lm.setEstado(rs.getString("estado"));
        }
        return lm;
    }
}
