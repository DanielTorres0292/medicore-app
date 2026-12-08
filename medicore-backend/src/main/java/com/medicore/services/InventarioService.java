package com.medicore.services;

import com.medicore.constants.EstadosConstantes;
import com.medicore.dao.LoteDAO;
import com.medicore.dao.MedicamentoDAO;
import com.medicore.models.AlertaInventario;
import com.medicore.models.AlertasFarmaciaResumen;
import com.medicore.models.LoteMedicamento;
import com.medicore.models.Medicamento;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Servicio de Inventario y Alertas de Farmacia (HU9, HU15).
 */
public class InventarioService {

    private final MedicamentoDAO medicamentoDAO;
    private final LoteDAO loteDAO;

    public InventarioService() {
        this.medicamentoDAO = new MedicamentoDAO();
        this.loteDAO = new LoteDAO();
    }

    public InventarioService(MedicamentoDAO medicamentoDAO, LoteDAO loteDAO) {
        this.medicamentoDAO = medicamentoDAO;
        this.loteDAO = loteDAO;
    }

    /**
     * HU15: Registrar recepción de medicamentos con lote, cantidad, caducidad y proveedor.
     */
    public boolean registrarEntradaLote(LoteMedicamento lote) {
        return loteDAO.registrarLote(lote);
    }

    /**
     * HU9: Verificar alertas activas de stock mínimo y caducidad (<= 30 días o caducados).
     */
    public AlertasFarmaciaResumen verificarAlertasInventario() {
        List<Medicamento> inventario = medicamentoDAO.obtenerInventario();
        List<LoteMedicamento> lotes = loteDAO.obtenerTodos();
        return generarAlertas(inventario, lotes, LocalDate.now());
    }

    /**
     * Lógica pura y testeable de detección de alertas (CA-09.1, CA-09.2).
     */
    public AlertasFarmaciaResumen generarAlertas(List<Medicamento> inventario,
                                                 List<LoteMedicamento> lotes,
                                                 LocalDate fechaReferencia) {
        AlertasFarmaciaResumen resumen = new AlertasFarmaciaResumen();
        LocalDate hoy = fechaReferencia != null ? fechaReferencia : LocalDate.now();

        // 1. CA-09.1: Alertas de stock mínimo / sin stock vigente
        if (inventario != null) {
            for (Medicamento med : inventario) {
                int stockVigente = med.getExistenciaVigente();
                int minimo = Math.max(1, med.getStockMinimo());

                if (stockVigente <= 0) {
                    AlertaInventario alerta = new AlertaInventario();
                    alerta.setTipoAlerta(EstadosConstantes.SIN_STOCK);
                    alerta.setSeveridad("CRITICA");
                    alerta.setIdMedicamento(med.getId());
                    alerta.setNombreMedicamento(med.getNombre());
                    alerta.setCantidadActual(0);
                    alerta.setStockMinimo(minimo);
                    alerta.setMensaje("Sin existencias vigentes disponibles (Stock mínimo requerido: " + minimo + " pz).");
                    resumen.getStockBajo().add(alerta);
                } else if (stockVigente <= minimo) {
                    AlertaInventario alerta = new AlertaInventario();
                    alerta.setTipoAlerta(EstadosConstantes.STOCK_BAJO);
                    alerta.setSeveridad("ADVERTENCIA");
                    alerta.setIdMedicamento(med.getId());
                    alerta.setNombreMedicamento(med.getNombre());
                    alerta.setCantidadActual(stockVigente);
                    alerta.setStockMinimo(minimo);
                    alerta.setMensaje("Existencia vigente (" + stockVigente + " pz) en nivel de stock mínimo (" + minimo + " pz).");
                    resumen.getStockBajo().add(alerta);
                }
            }
        }

        // 2. CA-09.2: Alertas de caducidad próxima (<= 30 días naturales) o lotes ya caducados
        if (lotes != null) {
            for (LoteMedicamento lote : lotes) {
                if (lote.getCantidadActual() <= 0 || lote.getFechaCaducidad() == null) {
                    continue;
                }

                long diasRestantes = ChronoUnit.DAYS.between(hoy, lote.getFechaCaducidad());

                if (diasRestantes <= 0) {
                    AlertaInventario alerta = new AlertaInventario();
                    alerta.setTipoAlerta(EstadosConstantes.CADUCADO);
                    alerta.setSeveridad("CRITICA");
                    alerta.setIdMedicamento(lote.getIdMedicamento());
                    alerta.setNombreMedicamento(lote.getNombreMedicamento());
                    alerta.setIdLote(lote.getId());
                    alerta.setNumeroLote(lote.getNumeroLote());
                    alerta.setProveedor(lote.getProveedor());
                    alerta.setCantidadActual(lote.getCantidadActual());
                    alerta.setFechaCaducidad(lote.getFechaCaducidad());
                    alerta.setDiasRestantes(diasRestantes);
                    alerta.setMensaje("Lote caducado (" + lote.getNumeroLote() + "): despacho bloqueado (" + lote.getCantidadActual() + " pz).");
                    resumen.getCaducados().add(alerta);
                } else if (diasRestantes <= 30) {
                    AlertaInventario alerta = new AlertaInventario();
                    alerta.setTipoAlerta(EstadosConstantes.PROXIMO_A_CADUCAR);
                    alerta.setSeveridad(diasRestantes <= 7 ? "CRITICA" : "ADVERTENCIA");
                    alerta.setIdMedicamento(lote.getIdMedicamento());
                    alerta.setNombreMedicamento(lote.getNombreMedicamento());
                    alerta.setIdLote(lote.getId());
                    alerta.setNumeroLote(lote.getNumeroLote());
                    alerta.setProveedor(lote.getProveedor());
                    alerta.setCantidadActual(lote.getCantidadActual());
                    alerta.setFechaCaducidad(lote.getFechaCaducidad());
                    alerta.setDiasRestantes(diasRestantes);
                    alerta.setMensaje("Lote " + lote.getNumeroLote() + " vence en " + diasRestantes + " día(s) (" + lote.getCantidadActual() + " pz).");
                    resumen.getCaducidadProxima().add(alerta);
                }
            }
        }

        return resumen;
    }
}
