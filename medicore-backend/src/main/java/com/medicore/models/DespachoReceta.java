package com.medicore.models;

public class DespachoReceta {
    private int id;
    private int idReceta;
    private int idRecetaDetalle;
    private int idMedicamento;
    private String nombreMedicamento;
    private Integer idLote;
    private String numeroLote;
    private int cantidadDespachada;
    private String tipoDespacho; // TOTAL, PARCIAL
    private String usuarioDespacho;
    private String fechaDespacho;

    public DespachoReceta() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdReceta() { return idReceta; }
    public void setIdReceta(int idReceta) { this.idReceta = idReceta; }

    public int getIdRecetaDetalle() { return idRecetaDetalle; }
    public void setIdRecetaDetalle(int idRecetaDetalle) { this.idRecetaDetalle = idRecetaDetalle; }

    public int getIdMedicamento() { return idMedicamento; }
    public void setIdMedicamento(int idMedicamento) { this.idMedicamento = idMedicamento; }

    public String getNombreMedicamento() { return nombreMedicamento; }
    public void setNombreMedicamento(String nombreMedicamento) { this.nombreMedicamento = nombreMedicamento; }

    public Integer getIdLote() { return idLote; }
    public void setIdLote(Integer idLote) { this.idLote = idLote; }

    public String getNumeroLote() { return numeroLote; }
    public void setNumeroLote(String numeroLote) { this.numeroLote = numeroLote; }

    public int getCantidadDespachada() { return cantidadDespachada; }
    public void setCantidadDespachada(int cantidadDespachada) { this.cantidadDespachada = cantidadDespachada; }

    public String getTipoDespacho() { return tipoDespacho; }
    public void setTipoDespacho(String tipoDespacho) { this.tipoDespacho = tipoDespacho; }

    public String getUsuarioDespacho() { return usuarioDespacho; }
    public void setUsuarioDespacho(String usuarioDespacho) { this.usuarioDespacho = usuarioDespacho; }

    public String getFechaDespacho() { return fechaDespacho; }
    public void setFechaDespacho(String fechaDespacho) { this.fechaDespacho = fechaDespacho; }
}
