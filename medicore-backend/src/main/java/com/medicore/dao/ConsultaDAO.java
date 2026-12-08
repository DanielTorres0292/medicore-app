package com.medicore.dao;

import com.medicore.config.ConexionBD;
import com.medicore.models.Consulta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ConsultaDAO {

    private final RecetaDAO recetaDAO = new RecetaDAO();

    // HU6: Registrar consulta en el expediente clínico con validaciones estrictas
    public int registrar(Consulta consulta) {
        // Validación de paciente obligatorio
        if (consulta.getExpedientePaciente() == null || consulta.getExpedientePaciente().trim().isEmpty()) {
            throw new IllegalArgumentException("Debe especificar el expediente del paciente para la consulta.");
        }

        // Criterio HU6: El diagnóstico es obligatorio
        if (consulta.getDiagnostico() == null || consulta.getDiagnostico().trim().isEmpty()) {
            throw new IllegalArgumentException("El diagnóstico médico es obligatorio.");
        }

        // Criterio HU6: Validar valores numéricos de signos vitales
        if (consulta.getTemperatura() < 34.0 || consulta.getTemperatura() > 43.0) {
            throw new IllegalArgumentException("La temperatura corporal debe estar en un rango válido (entre 34.0 °C y 43.0 °C).");
        }

        if (consulta.getPresion() == null || !consulta.getPresion().trim().matches("^\\d{2,3}/\\d{2,3}$")) {
            throw new IllegalArgumentException("La presión arterial debe tener un formato numérico válido (ejemplo: 120/80).");
        }

        if (consulta.getPeso() < 1.0 || consulta.getPeso() > 350.0) {
            throw new IllegalArgumentException("El peso debe ser un valor numérico válido (entre 1.0 kg y 350.0 kg).");
        }

        if (consulta.getPulso() < 30 || consulta.getPulso() > 220) {
            throw new IllegalArgumentException("El pulso cardíaco debe ser un valor numérico válido (entre 30 y 220 lpm).");
        }

        int idMedico = consulta.getIdMedico() > 0 ? consulta.getIdMedico() : 2;

        String sql = "INSERT INTO consultas (expediente_paciente, id_medico, temperatura, presion, peso, pulso, diagnostico, tratamiento, estado) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'Atendida')";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, consulta.getExpedientePaciente().trim());
            stmt.setInt(2, idMedico);
            stmt.setDouble(3, consulta.getTemperatura());
            stmt.setString(4, consulta.getPresion().trim());
            stmt.setDouble(5, consulta.getPeso());
            stmt.setInt(6, consulta.getPulso());
            stmt.setString(7, consulta.getDiagnostico().trim());
            stmt.setString(8, consulta.getTratamiento() != null ? consulta.getTratamiento().trim() : "");

            int filasAfectadas = stmt.executeUpdate();
            if (filasAfectadas > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1); // Retorna el ID asignado a la consulta
                    }
                }
            }
            return 0;
        } catch (SQLException e) {
            System.err.println("Error al registrar la consulta: " + e.getMessage());
            throw new RuntimeException("Error en base de datos al guardar la consulta: " + e.getMessage());
        }
    }

    // HU12: Consultar historial clínico de un paciente ordenado cronológicamente (más reciente a más antigua)
    public List<Consulta> obtenerHistorialPorPaciente(String expediente) {
        List<Consulta> lista = new ArrayList<>();
        String sql = "SELECT c.id, c.expediente_paciente, c.id_medico, c.temperatura, c.presion, c.peso, c.pulso, " +
                     "c.diagnostico, c.tratamiento, c.estado, c.fecha, " +
                     "COALESCE(u.nombre, 'Dra. Elena Pérez') AS nombre_medico, " +
                     "CONCAT(p.nombres, ' ', p.apellidos) AS nombre_paciente " +
                     "FROM consultas c " +
                     "INNER JOIN pacientes p ON c.expediente_paciente = p.expediente " +
                     "LEFT JOIN usuarios u ON c.id_medico = u.id " +
                     "WHERE c.expediente_paciente = ? " +
                     "ORDER BY c.fecha DESC, c.id DESC";

        try (Connection conn = ConexionBD.getConexion();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, expediente.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Consulta c = new Consulta();
                    c.setId(rs.getInt("id"));
                    c.setExpedientePaciente(rs.getString("expediente_paciente"));
                    c.setIdMedico(rs.getInt("id_medico"));
                    c.setTemperatura(rs.getDouble("temperatura"));
                    c.setPresion(rs.getString("presion"));
                    c.setPeso(rs.getDouble("peso"));
                    c.setPulso(rs.getInt("pulso"));
                    c.setDiagnostico(rs.getString("diagnostico"));
                    c.setTratamiento(rs.getString("tratamiento"));
                    c.setEstado(rs.getString("estado"));
                    c.setFecha(rs.getTimestamp("fecha") != null ? rs.getTimestamp("fecha").toString() : "");
                    c.setNombreMedico(rs.getString("nombre_medico"));
                    c.setNombrePaciente(rs.getString("nombre_paciente"));

                    // HU12: Cargar las recetas asociadas a esta consulta
                    c.setRecetas(recetaDAO.obtenerPorConsulta(c.getId()));

                    lista.add(c);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener historial clínico: " + e.getMessage());
        }
        return lista;
    }
}
