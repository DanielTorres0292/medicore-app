package com.medicore.dao;

import com.medicore.config.ConexionBD;
import com.medicore.models.Cita;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CitaDAO {

    // CT-03 & DEF-01 & DEF-02: Registrar cita con validaciones de fecha, hora y no empalme
    public boolean registrar(Cita cita) {
        // Validación CT-06: Paciente requerido
        if (cita.getExpedientePaciente() == null || cita.getExpedientePaciente().trim().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar un paciente para agendar la cita.");
        }

        // Validación de fecha no vacía
        if (cita.getFecha() == null || cita.getFecha().trim().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar una fecha para la cita.");
        }

        // Validación DEF-02 (CT-05): No permitir citas en fechas pasadas
        LocalDate fechaCita = LocalDate.parse(cita.getFecha().trim());
        if (fechaCita.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("No es posible agendar una cita con una fecha anterior a la actual.");
        }

        // Validación DEF-01 (CT-02): Hora requerida
        if (cita.getHora() == null || cita.getHora().trim().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar un horario para la cita.");
        }

        // Si idMedico no viene, asignamos 2 (Dra. Elena Pérez) por defecto
        int idMedico = cita.getIdMedico() > 0 ? cita.getIdMedico() : 2;

        // Validación DEF-01 (CT-04): Verificar que la doctora no tenga otra cita en esa misma fecha y hora
        String sqlCheck = "SELECT COUNT(*) FROM citas WHERE fecha = ? AND hora = ? AND id_medico = ? AND estado != 'Cancelada'";
        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmtCheck = conn.prepareStatement(sqlCheck)) {
            stmtCheck.setString(1, cita.getFecha().trim());
            stmtCheck.setString(2, cita.getHora().trim());
            stmtCheck.setInt(3, idMedico);
            try (ResultSet rs = stmtCheck.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new IllegalArgumentException("Horario no disponible: La doctora ya tiene una cita agendada para el " + cita.getFecha() + " a las " + cita.getHora() + ".");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al verificar disponibilidad de horario: " + e.getMessage());
            throw new RuntimeException("Error en la base de datos al validar horario: " + e.getMessage());
        }

        // Insertar la cita
        String sql = "INSERT INTO citas (expediente_paciente, id_medico, fecha, hora, motivo, estado) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, cita.getExpedientePaciente().trim());
            stmt.setInt(2, idMedico);
            stmt.setString(3, cita.getFecha().trim());
            stmt.setString(4, cita.getHora().trim());
            stmt.setString(5, cita.getMotivo() != null ? cita.getMotivo().trim() : "Consulta general");
            stmt.setString(6, cita.getEstado() != null ? cita.getEstado() : "Programada");
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error al insertar cita: " + e.getMessage());
            throw new RuntimeException("Error al registrar la cita en base de datos: " + e.getMessage());
        }
    }

    // HU3: Modificar o reprogramar fecha, hora y motivo de una cita existente
    public boolean modificar(Cita cita) {
        if (cita.getId() <= 0) {
            throw new IllegalArgumentException("ID de cita inválido.");
        }

        // Criterio HU3: Solo permite modificar citas «Programadas»
        String sqlVerificar = "SELECT estado, id_medico FROM citas WHERE id = ?";
        int idMedico = 2;
        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sqlVerificar)) {
            stmt.setInt(1, cita.getId());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String estadoActual = rs.getString("estado");
                    idMedico = rs.getInt("id_medico");
                    if (!"Programada".equalsIgnoreCase(estadoActual)) {
                        throw new IllegalArgumentException("Solo es posible modificar citas en estado 'Programada'. La cita actual está '" + estadoActual + "'.");
                    }
                } else {
                    throw new IllegalArgumentException("No se encontró la cita especificada.");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al verificar cita: " + e.getMessage());
        }

        // Validación de fecha no pasada
        if (cita.getFecha() == null || cita.getFecha().trim().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar una fecha para la cita.");
        }
        LocalDate fechaNueva = LocalDate.parse(cita.getFecha().trim());
        if (fechaNueva.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("No es posible programar una cita con fecha anterior a la actual.");
        }

        if (cita.getHora() == null || cita.getHora().trim().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar un horario para la cita.");
        }

        // Criterio HU3: Verificar que el nuevo horario no esté ocupado por otra cita activa
        String sqlCheck = "SELECT COUNT(*) FROM citas WHERE fecha = ? AND hora = ? AND id_medico = ? AND id != ? AND estado != 'Cancelada'";
        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmtCheck = conn.prepareStatement(sqlCheck)) {
            stmtCheck.setString(1, cita.getFecha().trim());
            stmtCheck.setString(2, cita.getHora().trim());
            stmtCheck.setInt(3, idMedico);
            stmtCheck.setInt(4, cita.getId());
            try (ResultSet rs = stmtCheck.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new IllegalArgumentException("Horario no disponible: La doctora ya tiene una cita agendada para el " + cita.getFecha() + " a las " + cita.getHora() + ".");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al validar disponibilidad: " + e.getMessage());
        }

        // Actualizar fecha, hora y motivo
        String sqlUpdate = "UPDATE citas SET fecha = ?, hora = ?, motivo = ? WHERE id = ? AND estado = 'Programada'";
        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sqlUpdate)) {
            stmt.setString(1, cita.getFecha().trim());
            stmt.setString(2, cita.getHora().trim());
            stmt.setString(3, cita.getMotivo() != null ? cita.getMotivo().trim() : "Consulta reprogramada");
            stmt.setInt(4, cita.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar la cita: " + e.getMessage());
        }
    }

    // CT-02: Consultar horas ocupadas para una fecha dada (excluye citas canceladas, cumpliendo HU3)
    public List<String> obtenerHorasOcupadas(String fecha, int idMedico) {
        List<String> horas = new ArrayList<>();
        int medicoId = idMedico > 0 ? idMedico : 2;
        String sql = "SELECT hora FROM citas WHERE fecha = ? AND id_medico = ? AND estado != 'Cancelada'";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, fecha);
            stmt.setInt(2, medicoId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    horas.add(rs.getString("hora"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al consultar horas ocupadas: " + e.getMessage());
        }
        return horas;
    }

    // Listar todas las citas con datos del paciente y médico
    public List<Cita> obtenerTodas() {
        List<Cita> lista = new ArrayList<>();
        String sql = "SELECT c.id, c.expediente_paciente, c.id_medico, c.fecha, c.hora, c.motivo, c.estado, " +
                     "CONCAT(p.nombres, ' ', p.apellidos) AS nombre_paciente, p.telefono AS telefono_paciente, " +
                     "COALESCE(u.nombre, 'Dra. Elena Pérez') AS nombre_medico " +
                     "FROM citas c " +
                     "INNER JOIN pacientes p ON c.expediente_paciente = p.expediente " +
                     "LEFT JOIN usuarios u ON c.id_medico = u.id " +
                     "ORDER BY c.fecha DESC, c.hora DESC";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Cita c = new Cita();
                c.setId(rs.getInt("id"));
                c.setExpedientePaciente(rs.getString("expediente_paciente"));
                c.setIdMedico(rs.getInt("id_medico"));
                c.setFecha(rs.getString("fecha"));
                c.setHora(rs.getString("hora"));
                c.setMotivo(rs.getString("motivo"));
                c.setEstado(rs.getString("estado"));
                c.setNombrePaciente(rs.getString("nombre_paciente"));
                c.setTelefonoPaciente(rs.getString("telefono_paciente"));
                c.setNombreMedico(rs.getString("nombre_medico"));
                lista.add(c);
            }
        } catch (SQLException e) {
            System.err.println("Error al listar citas: " + e.getMessage());
        }
        return lista;
    }

    // HU3: Cancelar cita con motivo y validación de estado «Programada»
    public boolean cancelar(int id, String motivoCancelacion) {
        // Criterio HU3: Solo permite cancelar citas «Programadas»
        String sqlVerificar = "SELECT estado FROM citas WHERE id = ?";
        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sqlVerificar)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String estadoActual = rs.getString("estado");
                    if (!"Programada".equalsIgnoreCase(estadoActual)) {
                        throw new IllegalArgumentException("Solo es posible cancelar citas en estado 'Programada'. La cita actual ya está '" + estadoActual + "'.");
                    }
                } else {
                    throw new IllegalArgumentException("No se encontró la cita especificada.");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al verificar estado de la cita: " + e.getMessage());
        }

        // Intento con motivo_cancelacion (si la columna existe), con fallback seguro
        String sqlConMotivo = "UPDATE citas SET estado = 'Cancelada', motivo_cancelacion = ? WHERE id = ?";
        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sqlConMotivo)) {
            stmt.setString(1, motivoCancelacion != null && !motivoCancelacion.trim().isEmpty() ? motivoCancelacion.trim() : "Cancelada por el paciente o recepción");
            stmt.setInt(2, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            // Fallback si la columna motivo_cancelacion aún no ha sido agregada por el usuario
            String sqlFallback = "UPDATE citas SET estado = 'Cancelada' WHERE id = ?";
            try (Connection conn = ConexionBD.getConexion();
                 PreparedStatement stmtFallback = conn.prepareStatement(sqlFallback)) {
                stmtFallback.setInt(1, id);
                return stmtFallback.executeUpdate() > 0;
            } catch (SQLException ex) {
                System.err.println("Error al cancelar cita: " + ex.getMessage());
                return false;
            }
        }
    }
}
