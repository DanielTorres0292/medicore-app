package com.medicore.models;

public class Factura {
    private int id;
    private int idConsulta;
    private String paciente;
    private String expediente;
    private String medico;
    private double montoConsulta;
    private double montoMedicamentos;
    private double total;
    private double saldo;
    private String estado;
    private String fecha;

    public Factura() {}

    public Factura(int id, int idConsulta, String paciente, String expediente, String medico,
                   double montoConsulta, double montoMedicamentos, double total, double saldo,
                   String estado, String fecha) {
        this.id = id;
        this.idConsulta = idConsulta;
        this.paciente = paciente;
        this.expediente = expediente;
        this.medico = medico;
        this.montoConsulta = montoConsulta;
        this.montoMedicamentos = montoMedicamentos;
        this.total = total;
        this.saldo = saldo;
        this.estado = estado;
        this.fecha = fecha;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdConsulta() { return idConsulta; }
    public void setIdConsulta(int idConsulta) { this.idConsulta = idConsulta; }

    public String getPaciente() { return paciente; }
    public void setPaciente(String paciente) { this.paciente = paciente; }

    public String getExpediente() { return expediente; }
    public void setExpediente(String expediente) { this.expediente = expediente; }

    public String getMedico() { return medico; }
    public void setMedico(String medico) { this.medico = medico; }

    public double getMontoConsulta() { return montoConsulta; }
    public void setMontoConsulta(double montoConsulta) { this.montoConsulta = montoConsulta; }

    public double getMontoMedicamentos() { return montoMedicamentos; }
    public void setMontoMedicamentos(double montoMedicamentos) { this.montoMedicamentos = montoMedicamentos; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public double getSaldo() { return saldo; }
    public void setSaldo(double saldo) { this.saldo = saldo; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
}
