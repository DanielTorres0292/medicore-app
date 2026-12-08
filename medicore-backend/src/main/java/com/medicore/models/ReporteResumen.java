package com.medicore.models;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ReporteResumen {
    private String fechaInicio;
    private String fechaFin;
    private int citasAtendidas;
    private int citasCanceladas;
    private int citasProgramadas;
    private int totalCitas;
    private int totalConsultas;
    private double ingresosConsultas;
    private double ingresosMedicamentos;
    private double totalIngresos;
    private double totalFacturado;
    private double saldoPorCobrar;
    private List<Map<String, Object>> detalleCitas = new ArrayList<>();
    private List<Map<String, Object>> detalleIngresos = new ArrayList<>();

    public ReporteResumen() {}

    public String getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(String fechaInicio) { this.fechaInicio = fechaInicio; }

    public String getFechaFin() { return fechaFin; }
    public void setFechaFin(String fechaFin) { this.fechaFin = fechaFin; }

    public int getCitasAtendidas() { return citasAtendidas; }
    public void setCitasAtendidas(int citasAtendidas) { this.citasAtendidas = citasAtendidas; }

    public int getCitasCanceladas() { return citasCanceladas; }
    public void setCitasCanceladas(int citasCanceladas) { this.citasCanceladas = citasCanceladas; }

    public int getCitasProgramadas() { return citasProgramadas; }
    public void setCitasProgramadas(int citasProgramadas) { this.citasProgramadas = citasProgramadas; }

    public int getTotalCitas() { return totalCitas; }
    public void setTotalCitas(int totalCitas) { this.totalCitas = totalCitas; }

    public int getTotalConsultas() { return totalConsultas; }
    public void setTotalConsultas(int totalConsultas) { this.totalConsultas = totalConsultas; }

    public double getIngresosConsultas() { return ingresosConsultas; }
    public void setIngresosConsultas(double ingresosConsultas) { this.ingresosConsultas = ingresosConsultas; }

    public double getIngresosMedicamentos() { return ingresosMedicamentos; }
    public void setIngresosMedicamentos(double ingresosMedicamentos) { this.ingresosMedicamentos = ingresosMedicamentos; }

    public double getTotalIngresos() { return totalIngresos; }
    public void setTotalIngresos(double totalIngresos) { this.totalIngresos = totalIngresos; }

    public double getTotalFacturado() { return totalFacturado; }
    public void setTotalFacturado(double totalFacturado) { this.totalFacturado = totalFacturado; }

    public double getSaldoPorCobrar() { return saldoPorCobrar; }
    public void setSaldoPorCobrar(double saldoPorCobrar) { this.saldoPorCobrar = saldoPorCobrar; }

    public List<Map<String, Object>> getDetalleCitas() { return detalleCitas; }
    public void setDetalleCitas(List<Map<String, Object>> detalleCitas) { this.detalleCitas = detalleCitas; }

    public List<Map<String, Object>> getDetalleIngresos() { return detalleIngresos; }
    public void setDetalleIngresos(List<Map<String, Object>> detalleIngresos) { this.detalleIngresos = detalleIngresos; }
}
