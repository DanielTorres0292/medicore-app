package com.medicore.controllers;

import com.medicore.dao.LoteDAO;
import com.medicore.dao.MedicamentoDAO;
import com.medicore.dao.RecetaDAO;
import com.medicore.exceptions.ValidacionNegocioException;
import com.medicore.models.AlertasFarmaciaResumen;
import com.medicore.models.DespachoReceta;
import com.medicore.models.DispensacionRequest;
import com.medicore.models.LoteMedicamento;
import com.medicore.models.Medicamento;
import com.medicore.models.Receta;
import com.medicore.services.InventarioService;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Controlador REST del módulo de Farmacia (HU8, HU9, HU15).
 */
public class FarmaciaController {

    private final RecetaDAO recetaDAO;
    private final MedicamentoDAO medicamentoDAO;
    private final LoteDAO loteDAO;
    private final InventarioService inventarioService;

    public FarmaciaController(RecetaDAO recetaDAO, MedicamentoDAO medicamentoDAO, LoteDAO loteDAO, InventarioService inventarioService) {
        this.recetaDAO = recetaDAO;
        this.medicamentoDAO = medicamentoDAO;
        this.loteDAO = loteDAO;
        this.inventarioService = inventarioService;
    }

    public void registrarRutas(Javalin app) {
        // HU8 & HU9: Listar recetas activas / historial
        app.get("/api/recetas", this::listarRecetas);
        app.get("/api/farmacia/recetas", this::listarRecetas);

        // HU8: Surtir / dispensar receta electrónica (descuento FEFO, anti-duplicado, bloqueo caducados)
        app.put("/api/recetas/{id}/surtir", this::dispensarReceta);
        app.post("/api/farmacia/recetas/{id}/surtir", this::dispensarReceta);
        app.post("/api/farmacia/recetas/{id}/dispensar", this::dispensarReceta);

        // HU8: Dispensación / venta directa de medicamentos sin receta previa
        app.post("/api/farmacia/dispensar", this::dispensarMedicamento);
        app.get("/api/farmacia/dispensaciones", this::listarDispensaciones);

        // HU8: Auditoría FEFO de despachos por receta
        app.get("/api/farmacia/recetas/{id}/despachos", this::obtenerDespachosReceta);

        // HU9: Alertas automáticas de stock mínimo y próxima caducidad (30 días)
        app.get("/api/farmacia/alertas", this::verificarAlertasInventario);

        // HU15: Inventario completo, lotes y recepción de entradas con proveedor
        app.get("/api/inventario", this::listarInventario);
        app.get("/api/farmacia/inventario", this::listarInventario);
        app.post("/api/inventario", this::registrarNuevoMedicamento);

        app.post("/api/farmacia/lotes", this::registrarEntradaLote);
        app.post("/api/farmacia/inventario/entradas", this::registrarEntradaLote);
        app.get("/api/farmacia/inventario/entradas", this::listarLotes);
        app.get("/api/farmacia/lotes", this::listarLotes);
        app.get("/api/farmacia/lotes/medicamento/{id}", this::listarLotesPorMedicamento);
    }

    private void listarRecetas(Context ctx) {
        try {
            recetaDAO.expirarRecetasVencidas();
            List<Receta> lista = recetaDAO.obtenerTodas();
            ctx.status(200).json(lista);
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener recetas: " + e.getMessage());
        }
    }

    private void dispensarReceta(Context ctx) {
        try {
            int id = Integer.parseInt(ctx.pathParam("id"));
            String usuario = extraerUsuario(ctx);

            DispensacionRequest req = null;
            String body = ctx.body();
            if (body != null && !body.trim().isEmpty()) {
                try {
                    req = ctx.bodyAsClass(DispensacionRequest.class);
                    if (req.getUsuarioDespacho() != null && !req.getUsuarioDespacho().trim().isEmpty()) {
                        usuario = req.getUsuarioDespacho().trim();
                    }
                } catch (Exception ignored) {}
            }

            String mensaje = recetaDAO.dispensarReceta(id, req, usuario);
            ctx.status(200).json(Map.of("mensaje", mensaje, "idReceta", id));
        } catch (ValidacionNegocioException e) {
            ctx.status(e.getStatusCode()).result(e.getMessage());
        } catch (IllegalArgumentException e) {
            ctx.status(400).result(e.getMessage());
        } catch (Exception e) {
            ctx.status(500).result("Error en el servidor al dispensar receta: " + e.getMessage());
        }
    }

    private void dispensarMedicamento(Context ctx) {
        try {
            DispensacionRequest req = ctx.bodyAsClass(DispensacionRequest.class);
            String usuario = extraerUsuario(ctx);
            if (req.getUsuarioDespacho() != null && !req.getUsuarioDespacho().trim().isEmpty()) {
                usuario = req.getUsuarioDespacho().trim();
            }

            if (req.getIdReceta() != null && req.getIdReceta() > 0) {
                String mensaje = recetaDAO.dispensarReceta(req.getIdReceta(), req, usuario);
                ctx.status(200).json(Map.of("mensaje", mensaje, "idReceta", req.getIdReceta()));
            } else {
                Map<String, Object> resultado = recetaDAO.dispensarVentaDirecta(req, usuario);
                ctx.status(201).json(resultado);
            }
        } catch (ValidacionNegocioException e) {
            ctx.status(e.getStatusCode()).result(e.getMessage());
        } catch (IllegalArgumentException e) {
            ctx.status(400).result(e.getMessage());
        } catch (Exception e) {
            ctx.status(500).result("Error en el servidor al dispensar medicamentos: " + e.getMessage());
        }
    }

    private void listarDispensaciones(Context ctx) {
        try {
            ctx.status(200).json(recetaDAO.obtenerHistorialDispensaciones());
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener historial de dispensaciones: " + e.getMessage());
        }
    }

    private void obtenerDespachosReceta(Context ctx) {
        try {
            int id = Integer.parseInt(ctx.pathParam("id"));
            List<DespachoReceta> despachos = recetaDAO.obtenerDespachos(id);
            ctx.status(200).json(despachos);
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener auditoría de despachos: " + e.getMessage());
        }
    }

    private void verificarAlertasInventario(Context ctx) {
        try {
            AlertasFarmaciaResumen alertas = inventarioService.verificarAlertasInventario();
            ctx.status(200).json(alertas);
        } catch (Exception e) {
            ctx.status(500).result("Error al verificar alertas de inventario: " + e.getMessage());
        }
    }

    private void listarInventario(Context ctx) {
        try {
            List<Medicamento> inventario = medicamentoDAO.obtenerInventario();
            ctx.status(200).json(inventario);
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener inventario: " + e.getMessage());
        }
    }

    private void registrarNuevoMedicamento(Context ctx) {
        try {
            Medicamento nuevoMed = ctx.bodyAsClass(Medicamento.class);
            boolean guardado = medicamentoDAO.registrarEntrada(nuevoMed);
            if (guardado) {
                ctx.status(201).result("Medicamento registrado exitosamente");
            } else {
                ctx.status(400).result("Error al registrar medicamento");
            }
        } catch (IllegalArgumentException e) {
            ctx.status(400).result(e.getMessage());
        } catch (Exception e) {
            ctx.status(500).result("Error al registrar medicamento: " + e.getMessage());
        }
    }

    private void registrarEntradaLote(Context ctx) {
        try {
            LoteMedicamento lote = ctx.bodyAsClass(LoteMedicamento.class);
            boolean guardado = inventarioService.registrarEntradaLote(lote);
            if (guardado) {
                ctx.status(201).json(Map.of(
                    "mensaje", "Entrada de lote registrada y sumada al inventario con éxito",
                    "id", lote.getId(),
                    "numeroLote", lote.getNumeroLote(),
                    "proveedor", lote.getProveedor()
                ));
            } else {
                ctx.status(400).result("Error al registrar entrada de lote");
            }
        } catch (IllegalArgumentException e) {
            ctx.status(400).result(e.getMessage());
        } catch (Exception e) {
            ctx.status(500).result("Error en el servidor al registrar lote: " + e.getMessage());
        }
    }

    private void listarLotes(Context ctx) {
        try {
            ctx.status(200).json(loteDAO.obtenerTodos());
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener lotes: " + e.getMessage());
        }
    }

    private void listarLotesPorMedicamento(Context ctx) {
        try {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.status(200).json(loteDAO.obtenerPorMedicamento(id));
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener lotes del medicamento: " + e.getMessage());
        }
    }

    private String extraerUsuario(Context ctx) {
        String raw = ctx.header("X-User-Name");
        if (raw == null || raw.trim().isEmpty()) {
            raw = ctx.queryParam("usuario");
        }
        if (raw == null || raw.trim().isEmpty()) {
            return "Personal de Farmacia";
        }
        try {
            return URLDecoder.decode(raw.trim(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return raw.trim();
        }
    }
}
