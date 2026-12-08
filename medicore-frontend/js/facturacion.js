const API_URL = "http://localhost:7070/api";
let facturasCache = [];
let filtroActual = 'todas';
let facturaSeleccionada = null;
let timerBusqueda = null;

// Inicialización
document.addEventListener('DOMContentLoaded', () => {
    // 1. Validar sesión
    const usuarioSesion = JSON.parse(localStorage.getItem('usuarioSesion'));
    if (usuarioSesion && usuarioSesion.nombre) {
        const headerEl = document.getElementById('nombre-caja-header');
        if (headerEl) {
            headerEl.textContent = `${usuarioSesion.nombre} · Facturación y Cobros`;
        }
    } else {
        window.location.href = 'index.html';
        return;
    }

    // 2. Cargar facturas
    cargarFacturas();
});

// Cargar facturas desde la API
async function cargarFacturas() {
    try {
        const res = await fetch(`${API_URL}/facturas`);
        if (res.ok) {
            facturasCache = await res.json();
            actualizarEstadisticas(facturasCache);
            filtrarFacturas();
        } else {
            mostrarToast("Error al obtener las facturas del servidor.", "error");
        }
    } catch (error) {
        mostrarToast("Error de conexión con el backend.", "error");
    }
}

// Cambiar filtro (todas, pendientes, pagadas)
function switchFiltro(filtro) {
    filtroActual = filtro;

    // Actualizar sidebar
    ['todas', 'pendientes', 'pagadas'].forEach(f => {
        const btn = document.getElementById(`nav-${f}`);
        if (btn) {
            btn.classList.toggle('active', f === filtro);
        }
    });

    // Sincronizar select
    const selectEl = document.getElementById('select-filtro-estado');
    if (selectEl) {
        selectEl.value = filtro;
    }

    filtrarFacturas();
}

// Filtrar facturas por texto y estado
function filtrarFacturas() {
    clearTimeout(timerBusqueda);
    timerBusqueda = setTimeout(() => {
        const query = (document.getElementById('input-busqueda').value || '').toLowerCase().trim();

        const filtradas = facturasCache.filter(f => {
            // Filtro por estado
            let cumpleEstado = true;
            if (filtroActual === 'pendientes') {
                cumpleEstado = f.saldo > 0;
            } else if (filtroActual === 'pagadas') {
                cumpleEstado = f.saldo <= 0 || f.estado === 'Pagada';
            }

            if (!cumpleEstado) return false;

            // Filtro por texto de búsqueda
            if (!query) return true;

            const folioStr = `fac-${f.id} ${f.id}`.toLowerCase();
            const pacienteStr = (f.paciente || '').toLowerCase();
            const expStr = (f.expediente || '').toLowerCase();
            const medicoStr = (f.medico || '').toLowerCase();

            return folioStr.includes(query) ||
                   pacienteStr.includes(query) ||
                   expStr.includes(query) ||
                   medicoStr.includes(query);
        });

        renderTablaFacturas(filtradas);
    }, 150);
}

// Renderizar la tabla de facturación
function renderTablaFacturas(facturas) {
    const tbody = document.getElementById('tabla-facturas-body');
    if (!tbody) return;

    if (facturas.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="10" style="text-align: center; padding: 32px; color: var(--text-muted);">
                    No se encontraron cuentas registradas con ese criterio.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = facturas.map(f => {
        const tieneSaldo = f.saldo > 0;
        const badgeClass = tieneSaldo ? 'badge-bajo' : 'badge-normal';
        const badgeTexto = tieneSaldo ? 'Pendiente' : 'Pagada';
        const colorSaldo = tieneSaldo ? '#dc2626' : '#16a34a';

        return `
            <tr>
                <td style="font-weight: bold; color: var(--accent);">#FAC-${String(f.id).padStart(4, '0')}</td>
                <td>${formatearFechaHora(f.fecha)}</td>
                <td>
                    <div style="font-weight: 500;">${f.paciente}</div>
                    <span class="user-pill" style="font-size: 11px; padding: 2px 8px;">${f.expediente}</span>
                </td>
                <td style="color: var(--text-muted);">${f.medico}</td>
                <td>$${f.montoConsulta.toFixed(2)}</td>
                <td>$${f.montoMedicamentos.toFixed(2)}</td>
                <td style="font-weight: 600;">$${f.total.toFixed(2)}</td>
                <td style="font-weight: bold; color: ${colorSaldo};">$${f.saldo.toFixed(2)}</td>
                <td><span class="badge ${badgeClass}">${badgeTexto}</span></td>
                <td style="text-align: right; white-space: nowrap;">
                    ${tieneSaldo ? `
                        <button class="btn btn-primary" style="padding: 4px 12px; font-size: 12px; margin-right: 6px;" onclick="abrirModalCobro(${f.id})">
                            Cobrar
                        </button>
                    ` : `
                        <button class="btn btn-secondary" style="padding: 4px 10px; font-size: 12px; margin-right: 6px; opacity: 0.6; cursor: not-allowed;" disabled>
                            Liquidada
                        </button>
                    `}
                    <button class="btn btn-secondary" style="padding: 4px 10px; font-size: 12px;" onclick="abrirModalHistorial(${f.id})" title="Ver historial de abonos">
                        Pagos
                    </button>
                </td>
            </tr>
        `;
    }).join('');
}

// Actualizar contadores de caja
function actualizarEstadisticas(facturas) {
    let totalPorCobrar = 0;
    let pendientes = 0;
    let pagadas = 0;

    facturas.forEach(f => {
        if (f.saldo > 0) {
            totalPorCobrar += f.saldo;
            pendientes++;
        } else {
            pagadas++;
        }
    });

    const porCobrarEl = document.getElementById('stat-por-cobrar');
    const pendientesEl = document.getElementById('stat-pendientes');
    const pagadasEl = document.getElementById('stat-pagadas');

    if (porCobrarEl) porCobrarEl.textContent = `$${totalPorCobrar.toLocaleString('es-MX', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
    if (pendientesEl) pendientesEl.textContent = pendientes;
    if (pagadasEl) pagadasEl.textContent = pagadas;
}

// Abrir Modal de Cobro
function abrirModalCobro(idFactura) {
    const f = facturasCache.find(item => item.id === idFactura);
    if (!f || f.saldo <= 0) return;

    facturaSeleccionada = f;
    ocultarErrorCobro();

    document.getElementById('modal-cobro-titulo').textContent = `Registrar Cobro · Folio #FAC-${String(f.id).padStart(4, '0')}`;
    document.getElementById('modal-paciente-nombre').textContent = `${f.paciente} (${f.expediente})`;
    document.getElementById('modal-total-monto').textContent = `$${f.total.toFixed(2)}`;
    document.getElementById('modal-saldo-monto').textContent = `$${f.saldo.toFixed(2)}`;

    document.getElementById('cobro-id-factura').value = f.id;
    const inputMonto = document.getElementById('cobro-monto');
    inputMonto.value = f.saldo.toFixed(2);
    inputMonto.max = f.saldo.toFixed(2);

    document.getElementById('cobro-metodo').value = 'Efectivo';
    document.getElementById('efectivo-recibido').value = '';
    document.getElementById('efectivo-cambio').textContent = '$0.00';
    document.getElementById('efectivo-cambio').style.color = '#16a34a';

    toggleMetodoEfectivo();
    document.getElementById('modal-cobro').style.display = 'flex';
    inputMonto.focus();
}

function cerrarModalCobro() {
    document.getElementById('modal-cobro').style.display = 'none';
    facturaSeleccionada = null;
    ocultarErrorCobro();
    document.getElementById('form-cobro').reset();
}

function asignarPagoTotal() {
    if (!facturaSeleccionada) return;
    document.getElementById('cobro-monto').value = facturaSeleccionada.saldo.toFixed(2);
    calcularCambio();
}

function toggleMetodoEfectivo() {
    const metodo = document.getElementById('cobro-metodo').value;
    const bloqueEfectivo = document.getElementById('bloque-efectivo');
    if (bloqueEfectivo) {
        bloqueEfectivo.style.display = metodo === 'Efectivo' ? 'block' : 'none';
    }
}

function calcularCambio() {
    const metodo = document.getElementById('cobro-metodo').value;
    if (metodo !== 'Efectivo') return;

    const montoPagar = parseFloat(document.getElementById('cobro-monto').value) || 0;
    const recibido = parseFloat(document.getElementById('efectivo-recibido').value) || 0;
    const cambioEl = document.getElementById('efectivo-cambio');

    if (recibido === 0) {
        cambioEl.textContent = '$0.00';
        cambioEl.style.color = '#16a34a';
        return;
    }

    const diferencia = recibido - montoPagar;
    if (diferencia >= 0) {
        cambioEl.textContent = `$${diferencia.toFixed(2)}`;
        cambioEl.style.color = '#16a34a';
    } else {
        cambioEl.textContent = `Faltan $${Math.abs(diferencia).toFixed(2)}`;
        cambioEl.style.color = '#dc2626';
    }
}

// Manejo de errores dentro del formulario de cobro
function mostrarErrorCobro(mensaje) {
    const banner = document.getElementById('cobro-error-banner');
    if (banner) {
        banner.textContent = mensaje;
        banner.style.display = 'block';
    }
}

function ocultarErrorCobro() {
    const banner = document.getElementById('cobro-error-banner');
    if (banner) {
        banner.style.display = 'none';
        banner.textContent = '';
    }
}

// Procesar el Cobro vía POST /api/pagos
async function procesarCobro(event) {
    event.preventDefault();
    ocultarErrorCobro();

    if (!facturaSeleccionada) return;

    const idFactura = parseInt(document.getElementById('cobro-id-factura').value);
    const monto = parseFloat(document.getElementById('cobro-monto').value);
    const metodo = document.getElementById('cobro-metodo').value;
    let cambio = 0;

    if (isNaN(monto) || monto <= 0) {
        mostrarErrorCobro("El monto a cobrar debe ser mayor a $0.00.");
        return;
    }

    if (monto > facturaSeleccionada.saldo + 0.001) {
        mostrarErrorCobro(`El monto ($${monto.toFixed(2)}) no puede superar el saldo pendiente ($${facturaSeleccionada.saldo.toFixed(2)}).`);
        return;
    }

    if (metodo === 'Efectivo') {
        const recibido = parseFloat(document.getElementById('efectivo-recibido').value) || 0;
        if (recibido > 0) {
            if (recibido < monto) {
                mostrarErrorCobro(`El efectivo recibido ($${recibido.toFixed(2)}) es menor al monto a cobrar ($${monto.toFixed(2)}).`);
                return;
            }
            cambio = recibido - monto;
        }
    }

    const payload = {
        idFactura: idFactura,
        monto: monto,
        metodo: metodo
    };

    const btnSubmit = document.getElementById('btn-confirmar-cobro');
    btnSubmit.disabled = true;
    btnSubmit.textContent = 'Procesando cobro...';

    try {
        const res = await fetch(`${API_URL}/pagos`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            const nuevoSaldo = Math.max(0, facturaSeleccionada.saldo - monto);
            const datosExito = {
                idFactura: idFactura,
                paciente: facturaSeleccionada.paciente,
                expediente: facturaSeleccionada.expediente,
                monto: monto,
                metodo: metodo,
                cambio: cambio,
                nuevoSaldo: nuevoSaldo
            };

            // Cerrar formulario de cobro
            cerrarModalCobro();

            // Abrir comprobante visual con estilo propio de la aplicación
            mostrarModalExito(datosExito);

            // Notificación Toast secundaria
            mostrarToast(
                nuevoSaldo <= 0 
                    ? `¡Cuenta #FAC-${String(idFactura).padStart(4, '0')} liquidada en su totalidad!` 
                    : `Abono de $${monto.toFixed(2)} registrado correctamente.`,
                "success"
            );

            // Refrescar listado en segundo plano
            await cargarFacturas();
        } else {
            const err = await res.text();
            mostrarErrorCobro("No se pudo procesar el pago: " + (err || "Error desconocido."));
        }
    } catch (error) {
        mostrarErrorCobro("Error de conexión al procesar el pago con el servidor.");
    } finally {
        btnSubmit.disabled = false;
        btnSubmit.textContent = 'Confirmar Cobro';
    }
}

// Mostrar Comprobante / Recibo de Éxito en Pantalla
function mostrarModalExito(datos) {
    const modal = document.getElementById('modal-exito-pago');
    if (!modal) return;

    const estaLiquidada = datos.nuevoSaldo <= 0;

    document.getElementById('exito-titulo').textContent = estaLiquidada 
        ? '¡Cuenta Liquidada en su Totalidad!' 
        : '¡Abono Registrado con Éxito!';

    document.getElementById('exito-subtitulo').textContent = estaLiquidada
        ? 'La cuenta ha sido saldada y marcada como Pagada.'
        : 'El pago se aplicó correctamente y se actualizó el saldo pendiente.';

    document.getElementById('exito-folio').textContent = `#FAC-${String(datos.idFactura).padStart(4, '0')}`;
    document.getElementById('exito-paciente').textContent = `${datos.paciente} (${datos.expediente})`;
    document.getElementById('exito-metodo').textContent = datos.metodo;
    document.getElementById('exito-monto').textContent = `+$${datos.monto.toFixed(2)}`;

    // Mostrar u ocultar bloque de cambio
    const bloqueCambio = document.getElementById('exito-bloque-cambio');
    if (datos.metodo === 'Efectivo' && datos.cambio > 0) {
        bloqueCambio.style.display = 'flex';
        document.getElementById('exito-cambio').textContent = `$${datos.cambio.toFixed(2)}`;
    } else {
        bloqueCambio.style.display = 'none';
    }

    const saldoEl = document.getElementById('exito-saldo');
    if (estaLiquidada) {
        saldoEl.innerHTML = `<span style="color: #16a34a;">$0.00 (Liquidada)</span>`;
    } else {
        saldoEl.innerHTML = `<span style="color: #dc2626;">$${datos.nuevoSaldo.toFixed(2)} (Pendiente)</span>`;
    }

    modal.style.display = 'flex';
}

function cerrarModalExito() {
    const modal = document.getElementById('modal-exito-pago');
    if (modal) modal.style.display = 'none';
}

function imprimirComprobante() {
    window.print();
}

// Abrir Modal de Historial de Pagos
async function abrirModalHistorial(idFactura) {
    const f = facturasCache.find(item => item.id === idFactura);
    if (!f) return;

    const modal = document.getElementById('modal-historial');
    document.getElementById('modal-historial-titulo').textContent = `Historial de Pagos · Folio #FAC-${String(f.id).padStart(4, '0')}`;
    document.getElementById('modal-historial-subtitulo').textContent = `Paciente: ${f.paciente} | Total: $${f.total.toFixed(2)} | Saldo restante: $${f.saldo.toFixed(2)}`;

    const tbody = document.getElementById('tabla-historial-body');
    tbody.innerHTML = `<tr><td colspan="4" style="text-align:center; padding: 20px;">Cargando pagos...</td></tr>`;
    modal.style.display = 'flex';

    try {
        const res = await fetch(`${API_URL}/facturas/${idFactura}/pagos`);
        if (res.ok) {
            const pagos = await res.json();
            if (pagos.length === 0) {
                tbody.innerHTML = `
                    <tr>
                        <td colspan="4" style="text-align: center; padding: 24px; color: var(--text-muted);">
                            No se han registrado pagos para esta factura.
                        </td>
                    </tr>
                `;
            } else {
                tbody.innerHTML = pagos.map(p => `
                    <tr>
                        <td style="font-weight: 500;">PAG-${String(p.id).padStart(4, '0')}</td>
                        <td>${formatearFechaHora(p.fecha)}</td>
                        <td><span class="user-pill" style="font-size: 11px;">${p.metodo}</span></td>
                        <td style="text-align: right; font-weight: bold; color: #16a34a;">+$${p.monto.toFixed(2)}</td>
                    </tr>
                `).join('');
            }
        } else {
            tbody.innerHTML = `<tr><td colspan="4" style="text-align:center; color: red;">Error al consultar pagos.</td></tr>`;
        }
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="4" style="text-align:center; color: red;">Error de conexión.</td></tr>`;
    }
}

function cerrarModalHistorial() {
    document.getElementById('modal-historial').style.display = 'none';
}

// Sistema de Notificaciones Toast
function mostrarToast(mensaje, tipo = 'success') {
    const container = document.getElementById('toast-container');
    if (!container) return;

    const toast = document.createElement('div');
    toast.className = `toast toast-${tipo}`;

    let icono = '✔️';
    if (tipo === 'error') icono = '❌';
    if (tipo === 'warning') icono = '⚠️';

    toast.innerHTML = `
        <div style="display: flex; align-items: center; gap: 10px;">
            <span style="font-size: 16px;">${icono}</span>
            <span>${mensaje}</span>
        </div>
        <button style="background:none; border:none; color:inherit; font-size:16px; cursor:pointer; opacity:0.6;" onclick="this.parentElement.remove()">&times;</button>
    `;

    container.appendChild(toast);

    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateX(30px)';
        setTimeout(() => toast.remove(), 300);
    }, 4000);
}

// Formatear Fecha y Hora
function formatearFechaHora(fechaStr) {
    if (!fechaStr) return '-';
    const partes = fechaStr.split(' ');
    if (partes.length >= 1) {
        const d = partes[0].split('-');
        const hora = partes.length > 1 ? partes[1].substring(0, 5) : '';
        if (d.length === 3) {
            return `${d[2]}/${d[1]}/${d[0]} ${hora}`.trim();
        }
    }
    return fechaStr;
}

// Cerrar sesión
function cerrarSesion() {
    localStorage.removeItem('usuarioSesion');
    window.location.href = 'index.html';
}
