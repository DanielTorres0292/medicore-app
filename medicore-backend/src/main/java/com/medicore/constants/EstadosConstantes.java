package com.medicore.constants;

import java.util.Set;

/**
 * Constantes estandarizadas del sistema MediCore (UPPER_SNAKE_CASE).
 */
public final class EstadosConstantes {

    private EstadosConstantes() {}

    // Estados de Receta
    public static final String PENDIENTE = "Pendiente";
    public static final String PARCIAL = "Parcial";
    public static final String SURTIDA = "Surtida";
    public static final String EXPIRADA = "Expirada";

    // Estados de Factura
    public static final String PAGADA = "Pagada";
    public static final String PENDIENTE_PAGO = "Pendiente de pago";

    // Estados de Consulta / Cita
    public static final String ATENDIDA = "Atendida";
    public static final String CANCELADA = "Cancelada";
    public static final String PROGRAMADA = "Programada";

    // Métodos de Pago
    public static final String EFECTIVO = "EFECTIVO";
    public static final String TARJETA = "TARJETA";

    // Estados de Inventario y Lotes
    public static final String SIN_STOCK = "SIN_STOCK";
    public static final String STOCK_BAJO = "STOCK_BAJO";
    public static final String DISPONIBLE = "DISPONIBLE";
    public static final String ACTIVO = "ACTIVO";
    public static final String AGOTADO = "AGOTADO";
    public static final String CADUCADO = "CADUCADO";
    public static final String PROXIMO_A_CADUCAR = "PROXIMO_A_CADUCAR";

    // Roles Oficiales del Sistema (5 Roles)
    public static final String ROL_RECEPCION = "Recepción";
    public static final String ROL_MEDICO = "Médico";
    public static final String ROL_FARMACIA = "Farmacia";
    public static final String ROL_FACTURACION = "Facturación";
    public static final String ROL_ADMINISTRADOR = "Administrador";

    public static final Set<String> ROLES_OFICIALES = Set.of(
        ROL_RECEPCION,
        ROL_MEDICO,
        ROL_FARMACIA,
        ROL_FACTURACION,
        ROL_ADMINISTRADOR
    );
}
