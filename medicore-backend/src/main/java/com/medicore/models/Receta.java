package com.medicore.models;

import java.util.ArrayList;
import java.util.List;

public class Receta {
    private int id;
    private int idConsulta;
    private String estado;
    private String fecha;
    private String paciente;
    private String expediente;
    private String medico;
    private String diagnostico;
    private List<RecetaDetalle> detalles = new ArrayList<>();

    public Receta() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdConsulta() { return idConsulta; }
    public void setIdConsulta(int idConsulta) { this.idConsulta = idConsulta; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getPaciente() { return paciente; }
    public void setPaciente(String paciente) { this.paciente = paciente; }

    public String getExpediente() { return expediente; }
    public void setExpediente(String expediente) { this.expediente = expediente; }

    public String getMedico() { return medico; }
    public void setMedico(String medico) { this.medico = medico; }

    public String getDiagnostico() { return diagnostico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }

    public List<RecetaDetalle> getDetalles() { return detalles; }
    public void setDetalles(List<RecetaDetalle> detalles) { this.detalles = detalles; }
}
