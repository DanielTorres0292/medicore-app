package com.medicore.models;

public class RecetaDetalle {
    private int id;
    private int idReceta;
    private int idMedicamento;
    private String nombreMedicamento;
    private String dosis;
    private int dias;
    private int cantidadSolicitada;
    private int existenciaActual;
    private String lote;
    private double precioUnitario;

    public RecetaDetalle() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdReceta() { return idReceta; }
    public void setIdReceta(int idReceta) { this.idReceta = idReceta; }

    public int getIdMedicamento() { return idMedicamento; }
    public void setIdMedicamento(int idMedicamento) { this.idMedicamento = idMedicamento; }

    public String getNombreMedicamento() { return nombreMedicamento; }
    public void setNombreMedicamento(String nombreMedicamento) { this.nombreMedicamento = nombreMedicamento; }

    public String getDosis() { return dosis; }
    public void setDosis(String dosis) { this.dosis = dosis; }

    public int getDias() { return dias; }
    public void setDias(int dias) { this.dias = dias; }

    public int getCantidadSolicitada() { return cantidadSolicitada; }
    public void setCantidadSolicitada(int cantidadSolicitada) { this.cantidadSolicitada = cantidadSolicitada; }

    public int getExistenciaActual() { return existenciaActual; }
    public void setExistenciaActual(int existenciaActual) { this.existenciaActual = existenciaActual; }

    public String getLote() { return lote; }
    public void setLote(String lote) { this.lote = lote; }

    public double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(double precioUnitario) { this.precioUnitario = precioUnitario; }
}
