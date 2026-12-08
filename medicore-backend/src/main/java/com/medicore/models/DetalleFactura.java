package com.medicore.models;

public class DetalleFactura {
    private int id;
    private int idFactura;
    private String tipoConcepto; // CONSULTA, MEDICAMENTO, SERVICIO
    private Integer idReferencia;
    private String descripcion;
    private int cantidad;
    private double precioUnitario;
    private double importe;

    public DetalleFactura() {}

    public DetalleFactura(String tipoConcepto, Integer idReferencia, String descripcion, int cantidad, double precioUnitario) {
        this.tipoConcepto = tipoConcepto;
        this.idReferencia = idReferencia;
        this.descripcion = descripcion;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.importe = Math.round(cantidad * precioUnitario * 100.0) / 100.0;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdFactura() { return idFactura; }
    public void setIdFactura(int idFactura) { this.idFactura = idFactura; }

    public String getTipoConcepto() { return tipoConcepto; }
    public void setTipoConcepto(String tipoConcepto) { this.tipoConcepto = tipoConcepto; }

    public Integer getIdReferencia() { return idReferencia; }
    public void setIdReferencia(Integer idReferencia) { this.idReferencia = idReferencia; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(double precioUnitario) { this.precioUnitario = precioUnitario; }

    public double getImporte() { return importe; }
    public void setImporte(double importe) { this.importe = importe; }
}
