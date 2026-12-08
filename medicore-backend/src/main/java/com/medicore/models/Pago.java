package com.medicore.models;

public class Pago {
    private int id;
    private int idFactura;
    private double monto;
    private String metodo;
    private String fecha;

    public Pago() {}

    public Pago(int id, int idFactura, double monto, String metodo, String fecha) {
        this.id = id;
        this.idFactura = idFactura;
        this.monto = monto;
        this.metodo = metodo;
        this.fecha = fecha;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdFactura() { return idFactura; }
    public void setIdFactura(int idFactura) { this.idFactura = idFactura; }

    public double getMonto() { return monto; }
    public void setMonto(double monto) { this.monto = monto; }

    public String getMetodo() { return metodo; }
    public void setMetodo(String metodo) { this.metodo = metodo; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
}
