package com.medicore.models;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class LoteMedicamento {
    private int id;
    private int idMedicamento;
    private String nombreMedicamento;
    private String numeroLote;
    private String proveedor;
    private int cantidadInicial;
    private int cantidadActual;
    private LocalDate fechaCaducidad;
    private String fechaRegistro;
    private String estado; // ACTIVO, AGOTADO, CADUCADO

    public LoteMedicamento() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdMedicamento() { return idMedicamento; }
    public void setIdMedicamento(int idMedicamento) { this.idMedicamento = idMedicamento; }

    public String getNombreMedicamento() { return nombreMedicamento; }
    public void setNombreMedicamento(String nombreMedicamento) { this.nombreMedicamento = nombreMedicamento; }

    public String getNumeroLote() { return numeroLote; }
    public void setNumeroLote(String numeroLote) { this.numeroLote = numeroLote; }

    public String getProveedor() { return proveedor; }
    public void setProveedor(String proveedor) { this.proveedor = proveedor; }

    public int getCantidadInicial() { return cantidadInicial; }
    public void setCantidadInicial(int cantidadInicial) { this.cantidadInicial = cantidadInicial; }

    public int getCantidadActual() { return cantidadActual; }
    public void setCantidadActual(int cantidadActual) { this.cantidadActual = cantidadActual; }

    public LocalDate getFechaCaducidad() { return fechaCaducidad; }
    public void setFechaCaducidad(LocalDate fechaCaducidad) { this.fechaCaducidad = fechaCaducidad; }

    public String getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(String fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    // CA-08.4: Bloquear lotes cuya fechaCaducidad sea menor o igual a la fecha actual
    public boolean isCaducado() {
        return isCaducadoEn(LocalDate.now());
    }

    public boolean isCaducadoEn(LocalDate fechaReferencia) {
        return fechaCaducidad != null && !fechaCaducidad.isAfter(fechaReferencia);
    }

    public long getDiasParaCaducar() {
        if (fechaCaducidad == null) return 0;
        return ChronoUnit.DAYS.between(LocalDate.now(), fechaCaducidad);
    }
}
