package com.medicore.models;

import java.util.ArrayList;
import java.util.List;

public class DispensacionRequest {
    private Integer idReceta;
    private String expedientePaciente;
    private String modo; // TOTAL o PARCIAL
    private String usuarioDespacho;
    private List<DispensacionItemRequest> items = new ArrayList<>();

    public DispensacionRequest() {}

    public Integer getIdReceta() { return idReceta; }
    public void setIdReceta(Integer idReceta) { this.idReceta = idReceta; }

    public String getExpedientePaciente() { return expedientePaciente; }
    public void setExpedientePaciente(String expedientePaciente) { this.expedientePaciente = expedientePaciente; }

    public String getModo() { return modo; }
    public void setModo(String modo) { this.modo = modo; }

    public String getUsuarioDespacho() { return usuarioDespacho; }
    public void setUsuarioDespacho(String usuarioDespacho) { this.usuarioDespacho = usuarioDespacho; }

    public List<DispensacionItemRequest> getItems() { return items; }
    public void setItems(List<DispensacionItemRequest> items) { this.items = items; }
}
