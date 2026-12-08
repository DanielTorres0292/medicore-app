package com.medicore.models;

public class AuditoriaRol {
    private int id;
    private int idUsuarioModificado;
    private String nombreUsuarioModificado;
    private String rolAnterior;
    private String rolNuevo;
    private String usuarioResponsable;
    private String motivo;
    private String fechaCambio;

    public AuditoriaRol() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdUsuarioModificado() { return idUsuarioModificado; }
    public void setIdUsuarioModificado(int idUsuarioModificado) { this.idUsuarioModificado = idUsuarioModificado; }

    public String getNombreUsuarioModificado() { return nombreUsuarioModificado; }
    public void setNombreUsuarioModificado(String nombreUsuarioModificado) { this.nombreUsuarioModificado = nombreUsuarioModificado; }

    public String getRolAnterior() { return rolAnterior; }
    public void setRolAnterior(String rolAnterior) { this.rolAnterior = rolAnterior; }

    public String getRolNuevo() { return rolNuevo; }
    public void setRolNuevo(String rolNuevo) { this.rolNuevo = rolNuevo; }

    public String getUsuarioResponsable() { return usuarioResponsable; }
    public void setUsuarioResponsable(String usuarioResponsable) { this.usuarioResponsable = usuarioResponsable; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public String getFechaCambio() { return fechaCambio; }
    public void setFechaCambio(String fechaCambio) { this.fechaCambio = fechaCambio; }
}
