package com.medicore;

import com.medicore.dao.LoteDAO;
import com.medicore.models.Cita;
import com.medicore.models.DespachoReceta;
import com.medicore.models.LoteMedicamento;
import com.medicore.models.Medicamento;
import com.medicore.models.Receta;
import com.medicore.models.RecetaDetalle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class Sprint3Test {

    // =========================================================================
    // HU-10: REGISTRAR LOTE Y CONTROL DE INVENTARIO (CA-10.1, CA-10.2)
    // =========================================================================

    @Test
    @DisplayName("CA-10.1: Rechazar registro de lote sin medicamento seleccionado")
    void testRegistrarLote_SinMedicamento() {
        LoteDAO loteDAO = new LoteDAO();
        LoteMedicamento lote = new LoteMedicamento();
        lote.setIdMedicamento(0);
        lote.setNumeroLote("L-2026-X1");
        lote.setCantidadInicial(50);
        lote.setFechaCaducidad(LocalDate.now().plusMonths(6));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            loteDAO.registrarLote(lote);
        });
        assertTrue(ex.getMessage().contains("Debe seleccionar un medicamento"),
                "El mensaje debe indicar selección de medicamento obligatoria");
    }

    @Test
    @DisplayName("CA-10.1: Rechazar registro de lote con número de lote vacío o nulo")
    void testRegistrarLote_NumeroLoteVacio() {
        LoteDAO loteDAO = new LoteDAO();
        LoteMedicamento lote = new LoteMedicamento();
        lote.setIdMedicamento(1);
        lote.setNumeroLote("   ");
        lote.setCantidadInicial(50);
        lote.setFechaCaducidad(LocalDate.now().plusMonths(6));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            loteDAO.registrarLote(lote);
        });
        assertTrue(ex.getMessage().contains("número de lote es obligatorio"),
                "El mensaje debe requerir número de lote no vacío");
    }

    @Test
    @DisplayName("CA-10.1: Rechazar registro de lote con cantidad menor o igual a cero")
    void testRegistrarLote_CantidadInvalida() {
        LoteDAO loteDAO = new LoteDAO();
        LoteMedicamento lote = new LoteMedicamento();
        lote.setIdMedicamento(1);
        lote.setNumeroLote("L-2026-A1");
        lote.setCantidadInicial(0);
        lote.setFechaCaducidad(LocalDate.now().plusMonths(6));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            loteDAO.registrarLote(lote);
        });
        assertTrue(ex.getMessage().contains("mayor a 0"),
                "El mensaje debe requerir cantidad mayor a 0");
    }

    @Test
    @DisplayName("CA-10.1: Rechazar registro de lote con fecha de caducidad pasada o de hoy")
    void testRegistrarLote_FechaCaducidadPasada() {
        LoteDAO loteDAO = new LoteDAO();
        LoteMedicamento lote = new LoteMedicamento();
        lote.setIdMedicamento(1);
        lote.setNumeroLote("L-2026-V1");
        lote.setProveedor("Distribuidora Médica");
        lote.setCantidadInicial(25);
        lote.setFechaCaducidad(LocalDate.now().minusDays(1)); // Ayer

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            loteDAO.registrarLote(lote);
        });
        assertTrue(ex.getMessage().contains("fecha futura"),
                "El mensaje debe exigir que la caducidad sea una fecha futura");
    }

    @Test
    @DisplayName("CA-10.2: Validación semántica de insignias de stock (Sin Stock, Stock Bajo, Disponible)")
    void testInsigniasEstadoStock() {
        // 1. Sin Stock
        Medicamento mSinStock = new Medicamento();
        mSinStock.setNombre("Paracetamol 500mg");
        mSinStock.setExistencia(0);
        mSinStock.setStockMinimo(10);
        assertEquals("SIN_STOCK", mSinStock.getEstadoStock(), "Existencia 0 debe ser SIN_STOCK");

        // 2. Stock Bajo (menor o igual a stock mínimo)
        Medicamento mStockBajo = new Medicamento();
        mStockBajo.setNombre("Amoxicilina 500mg");
        mStockBajo.setExistencia(8);
        mStockBajo.setStockMinimo(15);
        assertEquals("STOCK_BAJO", mStockBajo.getEstadoStock(), "Existencia <= stockMinimo debe ser STOCK_BAJO");

        // 3. Disponible
        Medicamento mDisponible = new Medicamento();
        mDisponible.setNombre("Ibuprofeno 400mg");
        mDisponible.setExistencia(45);
        mDisponible.setStockMinimo(10);
        assertEquals("DISPONIBLE", mDisponible.getEstadoStock(), "Existencia > stockMinimo debe ser DISPONIBLE");
    }

    // =========================================================================
    // HU-09: CONTROL DE VIGENCIA DE RECETAS (CA-09.1, CA-09.2)
    // =========================================================================

    @Test
    @DisplayName("CA-09.1 & CA-09.2: Cálculo de vigencia (7 días naturales) y auto-expiración")
    void testVigenciaReceta7Dias() {
        // Receta emitida hoy
        Receta recetaHoy = new Receta();
        recetaHoy.setId(101);
        recetaHoy.setFecha(LocalDate.now().toString() + " 10:00:00");
        recetaHoy.setEstado("Pendiente");

        assertEquals(7, recetaHoy.getDiasRestantes(), "Una receta recién emitida debe tener 7 días restantes");
        assertFalse(recetaHoy.isExpirada(), "Una receta emitida hoy no debe considerarse expirada");

        // Receta emitida hace 10 días
        Receta recetaAntigua = new Receta();
        recetaAntigua.setId(102);
        recetaAntigua.setFecha(LocalDate.now().minusDays(10).toString() + " 08:30:00");
        recetaAntigua.setEstado("Pendiente");

        assertTrue(recetaAntigua.getDiasRestantes() <= 0, "Una receta emitida hace 10 días debe tener 0 o menos días restantes");
        assertTrue(recetaAntigua.isExpirada(), "Una receta con más de 7 días naturales debe marcarse como expirada");
    }

    // =========================================================================
    // HU-08: SURTIDO ELECTRÓNICO TOTAL / PARCIAL Y AUDITORÍA FEFO (CA-08.1, CA-08.2, CA-08.3)
    // =========================================================================

    @Test
    @DisplayName("CA-08.1 & CA-08.2: Cálculo de faltantes y distinción entre surtido total y parcial")
    void testCalculoCantidadesDetalleReceta() {
        RecetaDetalle detalle = new RecetaDetalle();
        detalle.setId(1);
        detalle.setIdReceta(50);
        detalle.setNombreMedicamento("Loratadina 10mg");
        detalle.setCantidadSolicitada(10);
        detalle.setCantidadEntregada(4);

        // Faltante = 10 - 4 = 6
        assertEquals(6, detalle.getCantidadPendiente(), "La cantidad faltante/pendiente debe ser 6 piezas");

        // Simular entrega total
        detalle.setCantidadEntregada(10);
        assertEquals(0, detalle.getCantidadPendiente(), "Al completar la entrega, la cantidad pendiente debe ser 0");
    }

    @Test
    @DisplayName("CA-08.3: Estructura del registro de auditoría FEFO y trazabilidad de despacho")
    void testModeloAuditoriaDespacho() {
        DespachoReceta despacho = new DespachoReceta();
        despacho.setId(1);
        despacho.setIdReceta(20);
        despacho.setIdMedicamento(3);
        despacho.setNombreMedicamento("Omeprazol 20mg");
        despacho.setIdLote(5);
        despacho.setNumeroLote("L-OME-01");
        despacho.setCantidadDespachada(4);
        despacho.setTipoDespacho("PARCIAL");
        despacho.setUsuarioDespacho("Luis Ortega (Farmacia)");
        despacho.setFechaDespacho("2026-11-27 12:00:00");

        assertEquals("L-OME-01", despacho.getNumeroLote(), "Debe registrar el número de lote descontado");
        assertEquals(4, despacho.getCantidadDespachada(), "Debe registrar la cantidad exacta descontada del lote");
        assertEquals("PARCIAL", despacho.getTipoDespacho(), "Debe registrar si el despacho fue TOTAL o PARCIAL");
        assertEquals("Luis Ortega (Farmacia)", despacho.getUsuarioDespacho(), "Debe registrar al personal responsable");
    }

    // =========================================================================
    // HU-11: FILTRAR AGENDA DE CITAS POR PACIENTE O FECHA (CA-11.1, CA-11.2)
    // =========================================================================

    @Test
    @DisplayName("CA-11.1 & CA-11.2: Filtrado insensible a acentos, mayúsculas y filtros combinados")
    void testFiltradoCitasInsensibleAcentosYFecha() {
        List<Cita> lista = new ArrayList<>();

        Cita c1 = new Cita();
        c1.setId(1);
        c1.setExpedientePaciente("EXP-0012");
        c1.setNombrePaciente("Ana Torres Pérez");
        c1.setFecha("2026-11-28");
        c1.setMotivo("Consulta de hipertensión arterial");
        c1.setEstado("Programada");
        lista.add(c1);

        Cita c2 = new Cita();
        c2.setId(2);
        c2.setExpedientePaciente("EXP-0014");
        c2.setNombrePaciente("Carlos Gómez Ruiz");
        c2.setFecha("2026-11-28");
        c2.setMotivo("Revisión general de rutina");
        c2.setEstado("Programada");
        lista.add(c2);

        Cita c3 = new Cita();
        c3.setId(3);
        c3.setExpedientePaciente("EXP-0015");
        c3.setNombrePaciente("María José Morales");
        c3.setFecha("2026-11-29");
        c3.setMotivo("Dolor abdominal");
        c3.setEstado("Cancelada");
        lista.add(c3);

        // Función simulada idéntica a frontend / SQL para normalizar texto
        java.util.function.Function<String, String> normalizar = (texto) -> {
            if (texto == null) return "";
            return java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD)
                    .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                    .toLowerCase()
                    .trim();
        };

        // Búsqueda 1: "perez" sin acento debe encontrar a "Ana Torres Pérez"
        String busqueda1 = normalizar.apply("perez");
        List<Cita> filtradas1 = lista.stream().filter(c ->
                normalizar.apply(c.getNombrePaciente()).contains(busqueda1) ||
                normalizar.apply(c.getExpedientePaciente()).contains(busqueda1) ||
                normalizar.apply(c.getMotivo()).contains(busqueda1)
        ).toList();
        assertEquals(1, filtradas1.size(), "Debe encontrar a Ana Torres Pérez buscando 'perez'");
        assertEquals("EXP-0012", filtradas1.get(0).getExpedientePaciente());

        // Búsqueda 2: "hipertension" sin acento debe encontrar el motivo "Consulta de hipertensión arterial"
        String busqueda2 = normalizar.apply("hipertension");
        List<Cita> filtradas2 = lista.stream().filter(c ->
                normalizar.apply(c.getMotivo()).contains(busqueda2)
        ).toList();
        assertEquals(1, filtradas2.size(), "Debe encontrar la cita por motivo buscando sin acento");

        // Búsqueda 3: Filtro por fecha "2026-11-28"
        String fechaFiltro = "2026-11-28";
        List<Cita> filtradasFecha = lista.stream().filter(c -> c.getFecha().equals(fechaFiltro)).toList();
        assertEquals(2, filtradasFecha.size(), "Deben encontrarse 2 citas para el 2026-11-28");

        // Búsqueda 4: Filtro combinado (texto "gomez" + fecha "2026-11-28")
        String busquedaGomez = normalizar.apply("gomez");
        List<Cita> filtradasCombinadas = lista.stream().filter(c ->
                (normalizar.apply(c.getNombrePaciente()).contains(busquedaGomez)) &&
                c.getFecha().equals("2026-11-28")
        ).toList();
        assertEquals(1, filtradasCombinadas.size(), "Debe encontrar exactamente a Carlos Gómez");
        assertEquals("EXP-0014", filtradasCombinadas.get(0).getExpedientePaciente());

        // CA-11.2: Recálculo dinámico de contadores en base a lista filtrada
        long totalFiltradas = filtradasFecha.size();
        long canceladasFiltradas = filtradasFecha.stream().filter(c -> "Cancelada".equalsIgnoreCase(c.getEstado())).count();
        assertEquals(2, totalFiltradas, "Contador total debe actualizarse a 2");
        assertEquals(0, canceladasFiltradas, "Contador canceladas debe ser 0 para la fecha 2026-11-28");
    }
}
