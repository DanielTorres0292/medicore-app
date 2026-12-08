package com.medicore.models;

import java.util.List;

public class Consulta {
    private int id;
    private String expedientePaciente;
    private int idMedico = 2; // Dra. Elena Pérez por defecto
    private double temperatura;
    private String presion;
    private double peso;
    private int pulso;
    private String diagnostico;
    private String tratamiento;
    private String estado = "Atendida";
    private String fecha;

    // Campos informativos para consultas con JOIN (HU6 & HU12)
    private String nombreMedico;
    private String nombrePaciente;
    private List<Receta> recetas;

    public Consulta() {}

    public Consulta(int id, String expedientePaciente, int idMedico, double temperatura, String presion, double peso, int pulso, String diagnostico, String tratamiento) {
        this.id = id;
        this.expedientePaciente = expedientePaciente;
        this.idMedico = idMedico;
        this.temperatura = temperatura;
        this.presion = presion;
        this.peso = peso;
        this.pulso = pulso;
        this.diagnostico = diagnostico;
        this.tratamiento = tratamiento;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getExpedientePaciente() { return expedientePaciente; }
    public void setExpedientePaciente(String expedientePaciente) { this.expedientePaciente = expedientePaciente; }

    public int getIdMedico() { return idMedico; }
    public void setIdMedico(int idMedico) { this.idMedico = idMedico; }

    public double getTemperatura() { return temperatura; }
    public void setTemperatura(double temperatura) { this.temperatura = temperatura; }

    public String getPresion() { return presion; }
    public void setPresion(String presion) { this.presion = presion; }

    public double getPeso() { return peso; }
    public void setPeso(double peso) { this.peso = peso; }

    public int getPulso() { return pulso; }
    public void setPulso(int pulso) { this.pulso = pulso; }

    public String getDiagnostico() { return diagnostico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }

    public String getTratamiento() { return tratamiento; }
    public void setTratamiento(String tratamiento) { this.tratamiento = tratamiento; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getNombreMedico() { return nombreMedico; }
    public void setNombreMedico(String nombreMedico) { this.nombreMedico = nombreMedico; }

    public String getNombrePaciente() { return nombrePaciente; }
    public void setNombrePaciente(String nombrePaciente) { this.nombrePaciente = nombrePaciente; }

    public List<Receta> getRecetas() { return recetas; }
    public void setRecetas(List<Receta> recetas) { this.recetas = recetas; }
}
