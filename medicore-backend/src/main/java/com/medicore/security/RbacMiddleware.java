package com.medicore.security;

import com.medicore.constants.EstadosConstantes;
import io.javalin.http.Context;
import io.javalin.http.Handler;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Map;

/**
 * Middleware de Control de Acceso Basado en Roles (RBAC - HU10, CA-10.2)
 * para los 5 roles oficiales del sistema:
 * Recepción, Médico, Farmacia, Facturación y Administrador.
 */
public class RbacMiddleware {

    public static Handler crearFiltroApi() {
        return ctx -> {
            String path = ctx.path();
            String method = ctx.method().name();

            // Permitir preflight CORS y rutas públicas de autenticación
            if ("OPTIONS".equalsIgnoreCase(method)
                    || "/api/login".equals(path)
                    || "/api/health".equals(path)) {
                return;
            }

            String rol = extraerRol(ctx);
            if (rol == null || rol.isEmpty()) {
                ctx.status(403).json(Map.of(
                    "codigo", 403,
                    "error", "Acceso denegado (403 Forbidden): Se requiere rol de usuario autenticado."
                ));
                ctx.skipRemainingHandlers();
                return;
            }

            if (!tienePermiso(rol, method, path)) {
                ctx.status(403).json(Map.of(
                    "codigo", 403,
                    "error", "Acceso denegado (403 Forbidden): El rol '" + rol + "' no tiene permisos para " + method + " " + path,
                    "rol", rol,
                    "ruta", path
                ));
                ctx.skipRemainingHandlers();
            }
        };
    }

    public static String extraerRol(Context ctx) {
        String raw = ctx.header("X-User-Role");
        if (raw == null || raw.trim().isEmpty()) {
            raw = ctx.queryParam("userRole");
        }
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return URLDecoder.decode(raw.trim(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return raw.trim();
        }
    }

    /**
     * Reglas de autorización estrictas para los 5 roles oficiales (CA-10.1, CA-10.2).
     */
    public static boolean tienePermiso(String rol, String metodoHttp, String ruta) {
        if (rol == null || rol.trim().isEmpty() || ruta == null) {
            return false;
        }

        String rolNorm = normalizar(rol);
        String metodo = metodoHttp != null ? metodoHttp.toUpperCase() : "GET";

        // Administrador tiene control total (Usuarios, Roles, Auditoría, Reportes, Facturación, etc.)
        if ("administrador".equals(rolNorm)) {
            return true;
        }

        // Rutas administrativas exclusivas de Administrador
        if (ruta.startsWith("/api/usuarios") || ruta.startsWith("/api/auditoria-roles")) {
            return false;
        }

        // Rutas de Reportes: Facturación y Administrador (HU14)
        if (ruta.startsWith("/api/reportes")) {
            return "facturacion".equals(rolNorm);
        }

        // Rutas de Facturación y Pagos: Facturación y Administrador (HU10, HU11)
        if (ruta.startsWith("/api/facturas") || ruta.startsWith("/api/facturacion") || ruta.startsWith("/api/pagos")) {
            return "facturacion".equals(rolNorm);
        }

        // Rutas de Farmacia, Lotes y Despachos: Farmacia y Administrador (HU8, HU9, HU15)
        if (ruta.startsWith("/api/farmacia") || ruta.startsWith("/api/recetas/") && ruta.endsWith("/surtir")) {
            return "farmacia".equals(rolNorm);
        }

        if (ruta.equals("/api/recetas") && "GET".equals(metodo)) {
            return "farmacia".equals(rolNorm) || "medico".equals(rolNorm) || "facturacion".equals(rolNorm);
        }

        if (ruta.equals("/api/recetas") && "POST".equals(metodo)) {
            return "medico".equals(rolNorm);
        }

        if (ruta.startsWith("/api/inventario")) {
            if ("GET".equals(metodo)) {
                return "farmacia".equals(rolNorm) || "medico".equals(rolNorm) || "facturacion".equals(rolNorm);
            }
            return "farmacia".equals(rolNorm);
        }

        // Rutas de Consultas Médicas
        if (ruta.startsWith("/api/consultas")) {
            if ("GET".equals(metodo) && "facturacion".equals(rolNorm)) {
                return true; // Facturación consulta resumen para generar facturas
            }
            return "medico".equals(rolNorm);
        }

        // Rutas de Pacientes
        if (ruta.startsWith("/api/pacientes")) {
            if ("GET".equals(metodo)) {
                return "recepcion".equals(rolNorm) || "medico".equals(rolNorm) || "facturacion".equals(rolNorm);
            }
            return "recepcion".equals(rolNorm);
        }

        // Rutas de Citas
        if (ruta.startsWith("/api/citas")) {
            return "recepcion".equals(rolNorm);
        }

        return false;
    }

    public static boolean esRolOficial(String rol) {
        if (rol == null) return false;
        String rolNorm = normalizar(rol);
        for (String r : EstadosConstantes.ROLES_OFICIALES) {
            if (normalizar(r).equals(rolNorm)) {
                return true;
            }
        }
        return false;
    }

    private static String normalizar(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase()
                .trim();
    }
}
