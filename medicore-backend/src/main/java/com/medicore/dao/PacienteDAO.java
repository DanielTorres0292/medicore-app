package com.medicore.dao;

import com.medicore.config.ConexionBD;
import com.medicore.models.Paciente;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PacienteDAO {

    // CP-12: Verificar si un expediente ya existe en la base de datos
    public boolean existeExpediente(String expediente) {
        if (expediente == null || expediente.trim().isEmpty()) return false;
        String sql = "SELECT COUNT(*) FROM pacientes WHERE expediente = ?";
        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, expediente.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al verificar existencia de expediente: " + e.getMessage());
        }
        return false;
    }

    // HU2: Registrar un nuevo paciente con validaciones de Sprint 1
    public boolean registrar(Paciente paciente) {
        // CA-4: Campos obligatorios
        if (paciente.getExpediente() == null || paciente.getExpediente().trim().isEmpty()) {
            throw new IllegalArgumentException("El número de expediente es obligatorio.");
        }
        if (paciente.getNombres() == null || paciente.getNombres().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del paciente es obligatorio.");
        }
        if (paciente.getApellidos() == null || paciente.getApellidos().trim().isEmpty()) {
            throw new IllegalArgumentException("Los apellidos del paciente son obligatorios.");
        }
        if (paciente.getFechaNacimiento() == null) {
            throw new IllegalArgumentException("La fecha de nacimiento es obligatoria.");
        }

        // CP-12: Rechazar expediente duplicado
        if (existeExpediente(paciente.getExpediente())) {
            throw new IllegalArgumentException("El número de expediente " + paciente.getExpediente() + " ya se encuentra registrado.");
        }

        // CP-14: Rechazar fecha de nacimiento futura
        if (paciente.getFechaNacimiento().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser posterior a la fecha actual.");
        }

        // CP-13: Validar formato de correo si fue capturado
        if (paciente.getCorreo() != null && !paciente.getCorreo().trim().isEmpty()) {
            String correo = paciente.getCorreo().trim();
            if (!correo.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                throw new IllegalArgumentException("El formato del correo electrónico es inválido.");
            }
        }

        String sql = "INSERT INTO pacientes (expediente, nombres, apellidos, fecha_nacimiento, telefono, correo, seguro_medico) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, paciente.getExpediente().trim());
            stmt.setString(2, paciente.getNombres().trim());
            stmt.setString(3, paciente.getApellidos().trim());
            stmt.setDate(4, Date.valueOf(paciente.getFechaNacimiento()));
            stmt.setString(5, paciente.getTelefono() != null ? paciente.getTelefono().trim() : null);
            stmt.setString(6, paciente.getCorreo() != null ? paciente.getCorreo().trim() : null);
            stmt.setString(7, paciente.getSeguroMedico() != null ? paciente.getSeguroMedico().trim() : "Particular");

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error al registrar paciente: " + e.getMessage());
            if (e.getErrorCode() == 1062) { // Duplicate entry error code in MySQL
                throw new IllegalArgumentException("El número de expediente " + paciente.getExpediente() + " ya se encuentra registrado.");
            }
            throw new RuntimeException("Error en base de datos al registrar paciente: " + e.getMessage());
        }
    }

    // HU13: Buscar pacientes por nombre, apellido o expediente (CP-02, CP-06, CP-07, CP-08)
    public List<Paciente> buscar(String criterio) {
        List<Paciente> lista = new ArrayList<>();
        String sql = "SELECT expediente, nombres, apellidos, fecha_nacimiento, telefono, correo, seguro_medico FROM pacientes " +
                     "WHERE LOWER(nombres) LIKE LOWER(?) OR LOWER(apellidos) LIKE LOWER(?) OR LOWER(expediente) LIKE LOWER(?) " +
                     "ORDER BY expediente DESC";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            String parametro = "%" + (criterio != null ? criterio.trim() : "") + "%";
            stmt.setString(1, parametro);
            stmt.setString(2, parametro);
            stmt.setString(3, parametro);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Paciente(
                            rs.getString("expediente"),
                            rs.getString("nombres"),
                            rs.getString("apellidos"),
                            rs.getDate("fecha_nacimiento").toLocalDate(),
                            rs.getString("telefono"),
                            rs.getString("correo"),
                            rs.getString("seguro_medico")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al buscar pacientes: " + e.getMessage());
        }
        return lista;
    }

    // Actualizar datos de un paciente existente
    public boolean actualizar(Paciente paciente) {
        // Validaciones
        if (paciente.getNombres() == null || paciente.getNombres().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del paciente es obligatorio.");
        }
        if (paciente.getApellidos() == null || paciente.getApellidos().trim().isEmpty()) {
            throw new IllegalArgumentException("Los apellidos del paciente son obligatorios.");
        }
        if (paciente.getFechaNacimiento() == null) {
            throw new IllegalArgumentException("La fecha de nacimiento es obligatoria.");
        }
        if (paciente.getFechaNacimiento().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser posterior a la fecha actual.");
        }
        if (paciente.getCorreo() != null && !paciente.getCorreo().trim().isEmpty()) {
            String correo = paciente.getCorreo().trim();
            if (!correo.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                throw new IllegalArgumentException("El formato del correo electrónico es inválido.");
            }
        }

        String sql = "UPDATE pacientes SET nombres = ?, apellidos = ?, fecha_nacimiento = ?, telefono = ?, correo = ?, seguro_medico = ? WHERE expediente = ?";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, paciente.getNombres().trim());
            stmt.setString(2, paciente.getApellidos().trim());
            stmt.setDate(3, Date.valueOf(paciente.getFechaNacimiento()));
            stmt.setString(4, paciente.getTelefono() != null ? paciente.getTelefono().trim() : null);
            stmt.setString(5, paciente.getCorreo() != null ? paciente.getCorreo().trim() : null);
            stmt.setString(6, paciente.getSeguroMedico() != null ? paciente.getSeguroMedico().trim() : "Particular");
            stmt.setString(7, paciente.getExpediente().trim());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error al actualizar paciente: " + e.getMessage());
            throw new RuntimeException("Error en base de datos al actualizar paciente: " + e.getMessage());
        }
    }

    // Obtener sugerencia de siguiente expediente disponible (CP-15)
    public String obtenerSiguienteExpediente() {
        String sql = "SELECT expediente FROM pacientes WHERE expediente LIKE 'EXP-%' ORDER BY LENGTH(expediente) DESC, expediente DESC LIMIT 1";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                String ultimo = rs.getString("expediente");
                String numStr = ultimo.replace("EXP-", "");
                try {
                    int num = Integer.parseInt(numStr);
                    return String.format("EXP-%04d", num + 1);
                } catch (NumberFormatException ignored) {}
            }
        } catch (SQLException e) {
            System.err.println("Error al calcular siguiente expediente: " + e.getMessage());
        }
        return "EXP-0001";
    }

    // Eliminar un paciente registrado
    public boolean eliminar(String expediente) {
        if (expediente == null || expediente.trim().isEmpty()) {
            throw new IllegalArgumentException("Debe especificar el número de expediente a eliminar.");
        }

        String sqlDeleteCitas = "DELETE FROM citas WHERE expediente_paciente = ?";
        String sqlDeletePaciente = "DELETE FROM pacientes WHERE expediente = ?";

        try (Connection conn = ConexionBD.getConexion()) {
            conn.setAutoCommit(false);
            try {
                // Eliminar citas previas asociadas al paciente si existen
                try (PreparedStatement stmtCitas = conn.prepareStatement(sqlDeleteCitas)) {
                    stmtCitas.setString(1, expediente.trim());
                    stmtCitas.executeUpdate();
                }

                int filas;
                try (PreparedStatement stmtPaciente = conn.prepareStatement(sqlDeletePaciente)) {
                    stmtPaciente.setString(1, expediente.trim());
                    filas = stmtPaciente.executeUpdate();
                }

                conn.commit();
                return filas > 0;
            } catch (SQLException e) {
                conn.rollback();
                if (e.getErrorCode() == 1451) {
                    throw new IllegalArgumentException("No es posible eliminar al paciente " + expediente + " porque cuenta con historial clínico registrado (consultas, recetas o facturas asociadas).");
                }
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Error al eliminar paciente: " + e.getMessage());
            throw new RuntimeException("Error en base de datos al eliminar paciente: " + e.getMessage());
        }
    }
}
