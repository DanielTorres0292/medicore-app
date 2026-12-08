package com.medicore.models;

public class DispensacionItemRequest {
    private int idDetalleReceta;
    private int idMedicamento;
    private int cantidad;

    public DispensacionItemRequest() {}

    public int getIdDetalleReceta() { return idDetalleReceta; }
    public void setIdDetalleReceta(int idDetalleReceta) { this.idDetalleReceta = idDetalleReceta; }

    public int getIdMedicamento() { return idMedicamento; }
    public void setIdMedicamento(int idMedicamento) { this.idMedicamento = idMedicamento; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
}
