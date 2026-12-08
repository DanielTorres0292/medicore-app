package com.medicore.models;

import java.util.ArrayList;
import java.util.List;

public class AlertasFarmaciaResumen {
    private List<AlertaInventario> stockBajo = new ArrayList<>();
    private List<AlertaInventario> caducidadProxima = new ArrayList<>();
    private List<AlertaInventario> caducados = new ArrayList<>();

    public List<AlertaInventario> getStockBajo() { return stockBajo; }
    public void setStockBajo(List<AlertaInventario> stockBajo) { this.stockBajo = stockBajo; }

    public List<AlertaInventario> getCaducidadProxima() { return caducidadProxima; }
    public void setCaducidadProxima(List<AlertaInventario> caducidadProxima) { this.caducidadProxima = caducidadProxima; }

    public List<AlertaInventario> getCaducados() { return caducados; }
    public void setCaducados(List<AlertaInventario> caducados) { this.caducados = caducados; }

    public int getTotalStockBajo() { return stockBajo != null ? stockBajo.size() : 0; }
    public int getTotalCaducidad() {
        return (caducidadProxima != null ? caducidadProxima.size() : 0)
             + (caducados != null ? caducados.size() : 0);
    }
    public int getTotalAlertas() { return getTotalStockBajo() + getTotalCaducidad(); }
}
