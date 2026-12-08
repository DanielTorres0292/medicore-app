package com.medicore.models;

public class Cita {
    private int id;
    private String expedientePaciente;
    private int idMedico = 2; // Dra. Elena Pérez por defecto
    private String fecha;
    private String hora;
    private String motivo;
    private String motivoCancelacion;
    private String estado = "Programada"; // Programada, Atendida, Cancelada
    
    // Campos informativos para consultas con JOIN
    private String nombrePaciente;
    private String telefonoPaciente;
    private String nombreMedico;

    public Cita() {}

    public Cita(int id, String expedientePaciente, int idMedico, String fecha, String hora, String motivo, String estado) {
        this.id = id;
        this.expedientePaciente = expedientePaciente;
        this.idMedico = idMedico;
        this.fecha = fecha;
        this.hora = hora;
        this.motivo = motivo;
        this.estado = estado;
    }

    // Getters y Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getExpedientePaciente() { return expedientePaciente; }
    public void setExpedientePaciente(String expedientePaciente) { this.expedientePaciente = expedientePaciente; }

    public int getIdMedico() { return idMedico; }
    public void setIdMedico(int idMedico) { this.idMedico = idMedico; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public String getMotivoCancelacion() { return motivoCancelacion; }
    public void setMotivoCancelacion(String motivoCancelacion) { this.motivoCancelacion = motivoCancelacion; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getNombrePaciente() { return nombrePaciente; }
    public void setNombrePaciente(String nombrePaciente) { this.nombrePaciente = nombrePaciente; }

    public String getTelefonoPaciente() { return telefonoPaciente; }
    public void setTelefonoPaciente(String telefonoPaciente) { this.telefonoPaciente = telefonoPaciente; }

    public String getNombreMedico() { return nombreMedico; }
    public void setNombreMedico(String nombreMedico) { this.nombreMedico = nombreMedico; }
}
