package com.medicore;

import com.medicore.constants.EstadosConstantes;
import com.medicore.dao.FacturaDAO;
import com.medicore.dao.LoteDAO;
import com.medicore.dao.ReporteDAO;
import com.medicore.exceptions.ValidacionNegocioException;
import com.medicore.models.*;
import com.medicore.security.RbacMiddleware;
import com.medicore.services.InventarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Suite de pruebas automatizadas del Sprint 3 (Cierre de Proyecto MediCore).
 * Valida reglas de negocio para HU8, HU9, HU15, HU10, HU11 y HU14.
 */
public class Sprint3FinalTest {

    // =========================================================================
    // HU8: DISPENSAR MEDICAMENTOS E INVENTARIO (CA-08.3, CA-08.4)
    // =========================================================================

    @Test
    @DisplayName("HU8 (CA-08.4): Bloquear lotes cuya fechaCaducidad sea menor o igual a hoy")
    void testBloqueoMedicamentosCaducados() {
        LocalDate hoy = LocalDate.now();

        LoteMedicamento loteVencidoAyer = new LoteMedicamento();
        loteVencidoAyer.setCantidadActual(30);
        loteVencidoAyer.setFechaCaducidad(hoy.minusDays(1));
        assertTrue(loteVencidoAyer.isCaducadoEn(hoy), "Lote vencido ayer debe quedar bloqueado");

        LoteMedicamento loteVenceHoy = new LoteMedicamento();
        loteVenceHoy.setCantidadActual(15);
        loteVenceHoy.setFechaCaducidad(hoy);
        assertTrue(loteVenceHoy.isCaducadoEn(hoy), "CA-08.4: Lote que caduca hoy (<= fecha actual) debe quedar bloqueado");

        LoteMedicamento loteVigente = new LoteMedicamento();
        loteVigente.setCantidadActual(20);
        loteVigente.setFechaCaducidad(hoy.plusDays(45));
        assertFalse(loteVigente.isCaducadoEn(hoy), "Lote futuro debe estar disponible para despacho");

        // Verificar que Medicamento.getExistenciaVigente excluya los lotes caducados
        Medicamento med = new Medicamento();
        med.setId(1);
        med.setNombre("Amoxicilina 500mg");
        med.setExistencia(65);
        med.setStockMinimo(10);
        med.setLotes(List.of(loteVencidoAyer, loteVenceHoy, loteVigente));

        assertEquals(20, med.getExistenciaVigente(),
                "El stock disponible para despacho debe excluir estrictamente los lotes vencidos hoy o antes");
    }

    @Test
    @DisplayName("HU8 (CA-08.3): Control anti-duplicado cantidadPrescrita, cantidadEntregada, cantidadPendiente")
    void testControlAntiDuplicadoReceta() {
        RecetaDetalle det = new RecetaDetalle();
        det.setCantidadPrescrita(12);
        det.setCantidadEntregada(5);

        assertEquals(12, det.getCantidadPrescrita());
        assertEquals(12, det.getCantidadSolicitada());
        assertEquals(7, det.getCantidadPendiente(), "Pendiente debe calcularse exactamente como prescrita - entregada");

        det.setCantidadEntregada(12);
        assertEquals(0, det.getCantidadPendiente(), "Al completar entrega no debe quedar saldo pendiente para re-surtido");
    }

    // =========================================================================
    // HU9: ALERTAS DE EXISTENCIAS Y CADUCIDAD (CA-09.1, CA-09.2, CA-09.3)
    // =========================================================================

    @Test
    @DisplayName("HU9 (CA-09.1, CA-09.2): Alertas automáticas de stock mínimo y próxima caducidad <= 30 días")
    void testGenerarAlertasInventario() {
        LocalDate hoy = LocalDate.of(2026, 12, 1);
        InventarioService service = new InventarioService(null, null);

        Medicamento medSinStock = new Medicamento();
        medSinStock.setId(1);
        medSinStock.setNombre("Paracetamol 500mg");
        medSinStock.setExistenciaVigente(0);
        medSinStock.setStockMinimo(15);

        Medicamento medStockBajo = new Medicamento();
        medStockBajo.setId(2);
        medStockBajo.setNombre("Loratadina 10mg");
        medStockBajo.setExistenciaVigente(8);
        medStockBajo.setStockMinimo(10);

        Medicamento medNormal = new Medicamento();
        medNormal.setId(3);
        medNormal.setNombre("Ibuprofeno 400mg");
        medNormal.setExistenciaVigente(50);
        medNormal.setStockMinimo(10);

        LoteMedicamento loteProximo = new LoteMedicamento();
        loteProximo.setId(10);
        loteProximo.setIdMedicamento(2);
        loteProximo.setNombreMedicamento("Loratadina 10mg");
        loteProximo.setNumeroLote("L-PROX-30");
        loteProximo.setProveedor("Proveedor Norte");
        loteProximo.setCantidadActual(8);
        loteProximo.setFechaCaducidad(hoy.plusDays(15)); // dentro de 30 días

        LoteMedicamento loteCaducado = new LoteMedicamento();
        loteCaducado.setId(11);
        loteCaducado.setIdMedicamento(1);
        loteCaducado.setNombreMedicamento("Paracetamol 500mg");
        loteCaducado.setNumeroLote("L-CAD-01");
        loteCaducado.setCantidadActual(5);
        loteCaducado.setFechaCaducidad(hoy.minusDays(2));

        LoteMedicamento loteLejano = new LoteMedicamento();
        loteLejano.setId(12);
        loteLejano.setIdMedicamento(3);
        loteLejano.setNombreMedicamento("Ibuprofeno 400mg");
        loteLejano.setNumeroLote("L-OK-99");
        loteLejano.setCantidadActual(50);
        loteLejano.setFechaCaducidad(hoy.plusDays(120));

        AlertasFarmaciaResumen resumen = service.generarAlertas(
                List.of(medSinStock, medStockBajo, medNormal),
                List.of(loteProximo, loteCaducado, loteLejano),
                hoy
        );

        assertEquals(2, resumen.getTotalStockBajo(), "Debe detectar 1 sin stock y 1 stock bajo");
        assertEquals(1, resumen.getCaducidadProxima().size(), "Debe detectar exactamente 1 lote próximo a vencer <= 30 días");
        assertEquals(1, resumen.getCaducados().size(), "Debe detectar 1 lote ya caducado");
        assertEquals(4, resumen.getTotalAlertas());
        assertEquals(15, resumen.getCaducidadProxima().get(0).getDiasRestantes());
    }

    // =========================================================================
    // HU15: REGISTRO DE MEDICAMENTOS AL INVENTARIO CON PROVEEDOR (CA-15.1, CA-15.2)
    // =========================================================================

    @Test
    @DisplayName("HU15 (CA-15.1, CA-15.2): Exigir proveedor obligatorio y rechazar caducidad vencida")
    void testValidacionEntradaLoteProveedorYCaducidad() {
        LoteDAO loteDAO = new LoteDAO();
        LocalDate hoy = LocalDate.now();

        // 1. Falta proveedor obligatorio (CA-15.1)
        LoteMedicamento sinProveedor = new LoteMedicamento();
        sinProveedor.setIdMedicamento(1);
        sinProveedor.setNumeroLote("L-2026-P1");
        sinProveedor.setCantidadInicial(40);
        sinProveedor.setFechaCaducidad(hoy.plusMonths(6));
        sinProveedor.setProveedor("   ");

        IllegalArgumentException exProv = assertThrows(IllegalArgumentException.class,
                () -> loteDAO.validarEntradaLote(sinProveedor, hoy));
        assertTrue(exProv.getMessage().contains("proveedor"));

        // 2. Fecha de caducidad igual a hoy o vencida (CA-15.2)
        LoteMedicamento loteVenceHoy = new LoteMedicamento();
        loteVenceHoy.setIdMedicamento(1);
        loteVenceHoy.setNumeroLote("L-2026-P2");
        loteVenceHoy.setCantidadInicial(40);
        loteVenceHoy.setProveedor("Distribuidora Médica");
        loteVenceHoy.setFechaCaducidad(hoy);

        IllegalArgumentException exCad = assertThrows(IllegalArgumentException.class,
                () -> loteDAO.validarEntradaLote(loteVenceHoy, hoy));
        assertTrue(exCad.getMessage().contains("futura"));

        // 3. Entrada válida completa no debe lanzar excepción
        LoteMedicamento loteValido = new LoteMedicamento();
        loteValido.setIdMedicamento(1);
        loteValido.setNumeroLote("L-2027-OK");
        loteValido.setCantidadInicial(100);
        loteValido.setProveedor("Laboratorios MediCore");
        loteValido.setFechaCaducidad(hoy.plusDays(180));

        assertDoesNotThrow(() -> loteDAO.validarEntradaLote(loteValido, hoy));
    }

    // =========================================================================
    // HU10: RBAC (5 ROLES), BLOQUEO DE RUTAS Y FACTURACIÓN (CA-10.1, CA-10.2)
    // =========================================================================

    @Test
    @DisplayName("HU10 (CA-10.1, CA-10.2): Matriz RBAC estricta para los 5 roles oficiales")
    void testMatrizRbacCincoRoles() {
        // Recepción: sí pacientes/citas, NO farmacia, facturación, usuarios ni reportes
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_RECEPCION, "GET", "/api/pacientes"));
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_RECEPCION, "POST", "/api/citas"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_RECEPCION, "GET", "/api/facturas"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_RECEPCION, "POST", "/api/farmacia/dispensar"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_RECEPCION, "GET", "/api/usuarios"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_RECEPCION, "GET", "/api/reportes/ingresos"));

        // Médico: sí consultas, emitir recetas, ver inventario/pacientes; NO cobrar ni usuarios
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_MEDICO, "POST", "/api/consultas"));
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_MEDICO, "POST", "/api/recetas"));
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_MEDICO, "GET", "/api/inventario"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_MEDICO, "POST", "/api/pagos"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_MEDICO, "POST", "/api/farmacia/inventario/entradas"));

        // Farmacia: sí dispensar, alertas, entradas de inventario; NO facturar ni citas ni usuarios
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FARMACIA, "GET", "/api/farmacia/alertas"));
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FARMACIA, "POST", "/api/farmacia/inventario/entradas"));
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FARMACIA, "POST", "/api/farmacia/dispensar"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FARMACIA, "POST", "/api/facturas"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FARMACIA, "GET", "/api/citas"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FARMACIA, "GET", "/api/usuarios"));

        // Facturación: sí facturas, pagos, reportes; NO farmacia entradas ni usuarios
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FACTURACION, "POST", "/api/facturas"));
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FACTURACION, "POST", "/api/pagos"));
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FACTURACION, "GET", "/api/reportes/ingresos"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FACTURACION, "GET", "/api/usuarios"));
        assertFalse(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_FACTURACION, "POST", "/api/farmacia/dispensar"));

        // Administrador: acceso total incluyendo auditoría de roles y reportes
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_ADMINISTRADOR, "GET", "/api/usuarios/auditoria-roles"));
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_ADMINISTRADOR, "PUT", "/api/usuarios/1/rol"));
        assertTrue(RbacMiddleware.tienePermiso(EstadosConstantes.ROL_ADMINISTRADOR, "GET", "/api/reportes/ingresos"));
    }

    @Test
    @DisplayName("HU10 (CA-10.1): Cálculo exacto de subtotal, IVA (16%) y total de factura")
    void testCalculoTotalesFactura() {
        FacturaDAO dao = new FacturaDAO();
        Factura f = new Factura();
        f.setExpedientePaciente("EXP-0012");
        f.setAplicarIva(true);
        f.setDetalles(List.of(
                new DetalleFactura("CONSULTA", 1, "Consulta médica", 1, 600.00),
                new DetalleFactura("MEDICAMENTO", 2, "Paracetamol 500mg", 2, 90.00)
        ));

        dao.calcularTotalesFactura(f);

        assertEquals(600.00, f.getMontoConsulta());
        assertEquals(180.00, f.getMontoMedicamentos());
        assertEquals(780.00, f.getSubtotal());
        assertEquals(124.80, f.getImpuestos()); // 780 * 0.16
        assertEquals(904.80, f.getTotal());
        assertEquals(904.80, f.getSaldo());
        assertEquals(EstadosConstantes.PENDIENTE_PAGO, f.getEstado());
    }

    // =========================================================================
    // HU11: REGISTRAR PAGO TOTAL / PARCIAL (CA-11.1, CA-11.2, CA-11.3)
    // =========================================================================

    @Test
    @DisplayName("HU11 (CA-11.1, CA-11.2): Validar métodos Efectivo/Tarjeta, monto > 0 y no exceder saldo")
    void testValidacionesPago() {
        FacturaDAO dao = new FacturaDAO();

        // 1. Rechazar monto nulo o <= 0 con HTTP 400 Bad Request
        Pago pagoNulo = new Pago(0, 1, null, EstadosConstantes.EFECTIVO, null);
        ValidacionNegocioException exNulo = assertThrows(ValidacionNegocioException.class,
                () -> dao.validarPago(pagoNulo, 500.00));
        assertEquals(400, exNulo.getStatusCode());
        assertEquals("El monto del pago debe ser mayor que cero.", exNulo.getMessage());

        Pago pagoCero = new Pago(0, 1, 0.0, EstadosConstantes.EFECTIVO, null);
        ValidacionNegocioException exCero = assertThrows(ValidacionNegocioException.class,
                () -> dao.validarPago(pagoCero, 500.00));
        assertEquals(400, exCero.getStatusCode());
        assertEquals("El monto del pago debe ser mayor que cero.", exCero.getMessage());

        Pago pagoNegativo = new Pago(0, 1, -25.0, EstadosConstantes.TARJETA, null);
        ValidacionNegocioException exNeg = assertThrows(ValidacionNegocioException.class,
                () -> dao.validarPago(pagoNegativo, 500.00));
        assertEquals(400, exNeg.getStatusCode());
        assertEquals("El monto del pago debe ser mayor que cero.", exNeg.getMessage());

        // 2. Rechazar monto mayor al saldo pendiente
        Pago pagoExcedido = new Pago(0, 1, 550.00, EstadosConstantes.TARJETA, null);
        ValidacionNegocioException exExc = assertThrows(ValidacionNegocioException.class,
                () -> dao.validarPago(pagoExcedido, 500.00));
        assertEquals(422, exExc.getStatusCode());

        // 3. Rechazar método inválido
        Pago metodoInvalido = new Pago(0, 1, 200.00, "BITCOIN", null);
        ValidacionNegocioException exMet = assertThrows(ValidacionNegocioException.class,
                () -> dao.validarPago(metodoInvalido, 500.00));
        assertEquals(400, exMet.getStatusCode());

        // 4. Aceptar pago parcial válido con TARJETA y pago total válido con EFECTIVO
        Pago pagoParcial = new Pago(0, 1, 200.00, "TARJETA", null);
        assertEquals("Tarjeta", dao.validarPago(pagoParcial, 500.00));

        Pago pagoTotal = new Pago(0, 1, 500.00, "EFECTIVO", null);
        assertEquals("Efectivo", dao.validarPago(pagoTotal, 500.00));
    }

    // =========================================================================
    // HU14: REPORTES DE CITAS E INGRESOS (CA-14.1, CA-14.3, CA-14.4)
    // =========================================================================

    @Test
    @DisplayName("HU14 (CA-14.1): Validar que fechaInicio <= fechaFin en generación de reportes")
    void testValidacionRangoFechasReporte() {
        ReporteDAO reporteDAO = new ReporteDAO();
        LocalDate inicio = LocalDate.of(2026, 12, 15);
        LocalDate fin = LocalDate.of(2026, 12, 1);

        ValidacionNegocioException ex = assertThrows(ValidacionNegocioException.class,
                () -> reporteDAO.validarRangoFechas(inicio, fin));
        assertEquals(400, ex.getStatusCode());
        assertTrue(ex.getMessage().contains("no puede ser posterior"));

        assertDoesNotThrow(() -> reporteDAO.validarRangoFechas(fin, inicio));
    }
}
