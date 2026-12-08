package com.medicore.controllers;

import com.medicore.dao.FacturaDAO;
import com.medicore.exceptions.ValidacionNegocioException;
import com.medicore.models.DetalleFactura;
import com.medicore.models.Factura;
import com.medicore.models.Pago;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Controlador REST del módulo de Facturación y Cobros (HU10, HU11).
 */
public class FacturacionController {

    private final FacturaDAO facturaDAO;

    public FacturacionController(FacturaDAO facturaDAO) {
        this.facturaDAO = facturaDAO;
    }

    public void registrarRutas(Javalin app) {
        app.get("/api/facturas", this::listarFacturas);
        app.post("/api/facturas", this::generarFactura);
        app.post("/api/facturacion/facturas", this::generarFactura);

        app.get("/api/facturas/{id}/detalles", this::obtenerDetallesFactura);
        app.get("/api/facturas/{id}/pagos", this::obtenerPagosFactura);
        app.get("/api/facturacion/consultas-pendientes", this::listarConsultasParaFacturar);

        app.post("/api/pagos", this::registrarPago);
        app.post("/api/facturacion/pagos", this::registrarPago);
    }

    private void listarFacturas(Context ctx) {
        try {
            List<Factura> facturas = facturaDAO.obtenerTodas();
            ctx.status(200).json(facturas);
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener facturas: " + e.getMessage());
        }
    }

    private void generarFactura(Context ctx) {
        try {
            Factura nueva = ctx.bodyAsClass(Factura.class);
            Factura generada = facturaDAO.generarFactura(nueva);
            ctx.status(201).json(generada);
        } catch (ValidacionNegocioException e) {
            ctx.status(e.getStatusCode()).result(e.getMessage());
        } catch (IllegalArgumentException e) {
            ctx.status(400).result(e.getMessage());
        } catch (Exception e) {
            ctx.status(500).result("Error al generar factura: " + e.getMessage());
        }
    }

    private void obtenerDetallesFactura(Context ctx) {
        try {
            int id = Integer.parseInt(ctx.pathParam("id"));
            List<DetalleFactura> detalles = facturaDAO.obtenerDetallesFactura(id);
            ctx.status(200).json(detalles);
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener el detalle de la factura: " + e.getMessage());
        }
    }

    private void listarConsultasParaFacturar(Context ctx) {
        try {
            ctx.status(200).json(facturaDAO.obtenerConsultasParaFacturar());
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener consultas disponibles: " + e.getMessage());
        }
    }

    private void obtenerPagosFactura(Context ctx) {
        try {
            int id = Integer.parseInt(ctx.pathParam("id"));
            List<Pago> pagos = facturaDAO.obtenerPagosPorFactura(id);
            ctx.status(200).json(pagos);
        } catch (Exception e) {
            ctx.status(500).result("Error al obtener los pagos: " + e.getMessage());
        }
    }

    private void registrarPago(Context ctx) {
        try {
            Pago nuevoPago = ctx.bodyAsClass(Pago.class);
            // Validación HU11 CA-2 del lado del servidor antes de persistir en MySQL
            if (nuevoPago == null || nuevoPago.getMontoRaw() == null || Double.isNaN(nuevoPago.getMonto())
                    || Double.isInfinite(nuevoPago.getMonto()) || nuevoPago.getMonto() <= 0) {
                ctx.status(400).json(Map.of("error", "El monto del pago debe ser mayor que cero."));
                return;
            }
            String usuario = extraerUsuario(ctx);
            Map<String, Object> resumen = facturaDAO.registrarPagoConResumen(nuevoPago, usuario);
            ctx.status(201).json(resumen);
        } catch (ValidacionNegocioException e) {
            ctx.status(e.getStatusCode()).json(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            ctx.status(400).json(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            ctx.status(500).json(Map.of("error", "Error al procesar el pago: " + e.getMessage()));
        }
    }

    private String extraerUsuario(Context ctx) {
        String raw = ctx.header("X-User-Name");
        if (raw == null || raw.trim().isEmpty()) {
            return "Caja / Facturación";
        }
        try {
            return URLDecoder.decode(raw.trim(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return raw.trim();
        }
    }
}
