package com.medicore.controllers;

import com.medicore.dao.ReporteDAO;
import com.medicore.exceptions.ValidacionNegocioException;
import com.medicore.models.ReporteResumen;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.time.LocalDate;

/**
 * Controlador REST del módulo de Reportes de Citas e Ingresos (HU14).
 */
public class ReporteController {

    private final ReporteDAO reporteDAO;

    public ReporteController(ReporteDAO reporteDAO) {
        this.reporteDAO = reporteDAO;
    }

    public void registrarRutas(Javalin app) {
        app.get("/api/reportes/general", this::generarReporteIngresos);
        app.get("/api/reportes/ingresos", this::generarReporteIngresos);
    }

    private void generarReporteIngresos(Context ctx) {
        try {
            String inicioParam = ctx.queryParam("fechaInicio");
            String finParam = ctx.queryParam("fechaFin");

            LocalDate hoy = LocalDate.now();
            LocalDate fechaInicio = (inicioParam != null && !inicioParam.trim().isEmpty())
                    ? LocalDate.parse(inicioParam.trim())
                    : hoy.withDayOfMonth(1);
            LocalDate fechaFin = (finParam != null && !finParam.trim().isEmpty())
                    ? LocalDate.parse(finParam.trim())
                    : hoy;

            ReporteResumen resumen = reporteDAO.generarReporteIngresos(fechaInicio, fechaFin);
            ctx.status(200).json(resumen);
        } catch (ValidacionNegocioException e) {
            ctx.status(e.getStatusCode()).result(e.getMessage());
        } catch (Exception e) {
            ctx.status(400).result("Error al generar reporte: " + e.getMessage());
        }
    }
}
