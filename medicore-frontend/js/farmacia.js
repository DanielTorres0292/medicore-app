const API_URL = "http://localhost:7070/api";
let recetasCache = [];
let inventarioCache = [];
let recetaSeleccionada = null;
let timerBusqueda = null;

// Inicialización al cargar la vista
document.addEventListener('DOMContentLoaded', () => {
    // 1. Verificación de sesión
    const usuarioSesion = JSON.parse(localStorage.getItem('usuarioSesion'));
    if (usuarioSesion && usuarioSesion.nombre) {
        const headerEl = document.getElementById('nombre-usuario-header');
        if (headerEl) {
            headerEl.textContent = `${usuarioSesion.nombre} · Farmacia`;
        }
    } else {
        window.location.href = 'index.html';
        return;
    }

    // 2. Cargar datos iniciales
    cargarRecetas();
    cargarInventario();
});

// Cambiar de pestañas en Farmacia
function switchTab(tabName) {
    document.getElementById('tab-recetas').style.display = tabName === 'recetas' ? 'block' : 'none';
    document.getElementById('tab-inventario').style.display = tabName === 'inventario' ? 'block' : 'none';
    document.getElementById('tab-entrada').style.display = tabName === 'entrada' ? 'block' : 'none';

    document.querySelectorAll('.sidebar nav button').forEach(btn => btn.classList.remove('active'));
    const activeBtn = document.getElementById(`nav-${tabName}`);
    if (activeBtn) activeBtn.classList.add('active');

    if (tabName === 'recetas') {
        cargarRecetas();
    } else if (tabName === 'inventario') {
        cargarInventario();
    }
}

// -------------------------------------------------------------
// GESTIÓN DE RECETAS MÉDICAS Y SURTIDO
// -------------------------------------------------------------

// Cargar recetas emitidas por los médicos desde el backend
async function cargarRecetas() {
    try {
        const res = await fetch(`${API_URL}/recetas`);
        if (res.ok) {
            recetasCache = await res.json();
            actualizarMetricasRecetas(recetasCache);
            filtrarRecetas();
        } else {
            console.error("Error al obtener la lista de recetas.");
        }
    } catch (error) {
        console.error("Error de conexión al cargar recetas:", error);
    }
}

// Actualizar contadores rápidos de recetas
function actualizarMetricasRecetas(recetas) {
    const pendientes = recetas.filter(r => r.estado === 'Pendiente').length;
    const surtidas = recetas.filter(r => r.estado === 'Surtida').length;

    const badgePendientes = document.getElementById('badge-recetas-pendientes');
    if (badgePendientes) {
        badgePendientes.textContent = pendientes;
        badgePendientes.style.display = pendientes > 0 ? 'inline-block' : 'none';
    }

    const statPendientes = document.getElementById('stat-recetas-pendientes');
    const statSurtidas = document.getElementById('stat-recetas-surtidas');
    const statTotal = document.getElementById('stat-recetas-total');

    if (statPendientes) statPendientes.textContent = pendientes;
    if (statSurtidas) statSurtidas.textContent = surtidas;
    if (statTotal) statTotal.textContent = recetas.length;
}

// Filtrar recetas por estado y texto de búsqueda
function filtrarRecetas() {
    clearTimeout(timerBusqueda);
    timerBusqueda = setTimeout(() => {
        const query = (document.getElementById('input-busqueda-recetas').value || '').toLowerCase().trim();
        const filtroEstado = document.getElementById('select-filtro-recetas').value;

        const filtradas = recetasCache.filter(r => {
            // Filtro por estado (Pendiente, Surtida o todas)
            if (filtroEstado !== 'todas' && r.estado !== filtroEstado) {
                return false;
            }

            // Filtro por texto
            if (!query) return true;

            const folioStr = `rec-${r.id} ${r.id}`.toLowerCase();
            const pacienteStr = (r.paciente || '').toLowerCase();
            const expStr = (r.expediente || '').toLowerCase();
            const diagStr = (r.diagnostico || '').toLowerCase();

            return folioStr.includes(query) ||
                   pacienteStr.includes(query) ||
                   expStr.includes(query) ||
                   diagStr.includes(query);
        });

        renderTablaRecetas(filtradas);
    }, 150);
}

// Renderizar la tabla de recetas
function renderTablaRecetas(recetas) {
    const tbody = document.getElementById('tabla-recetas-body');
    if (!tbody) return;

    if (recetas.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="8" style="text-align: center; padding: 32px; color: var(--text-muted);">
                    No se encontraron recetas médicas con ese criterio de búsqueda.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = recetas.map(r => {
        const esPendiente = r.estado === 'Pendiente';
        const badgeClass = esPendiente ? 'badge-caducar' : 'badge-normal';
        
        // Resumen de medicamentos solicitados
        const medicamentosChips = (r.detalles || []).map(d => 
            `<span style="background: #f1f5f9; padding: 2px 8px; border-radius: 6px; font-size: 11px; margin-right: 4px; display: inline-block; margin-bottom: 2px;">
                ${d.nombreMedicamento} (${d.cantidadSolicitada} pz)
            </span>`
        ).join('');

        return `
            <tr>
                <td style="font-weight: bold; color: var(--accent);">#REC-${String(r.id).padStart(4, '0')}</td>
                <td>${formatearFechaHora(r.fecha)}</td>
                <td>
                    <div style="font-weight: 500;">${r.paciente}</div>
                    <span class="user-pill" style="font-size: 11px; padding: 2px 8px;">${r.expediente}</span>
                </td>
                <td style="color: var(--text-muted);">${r.medico}</td>
                <td>${r.diagnostico || '-'}</td>
                <td>${medicamentosChips || '<span style="color:var(--text-muted);">-</span>'}</td>
                <td><span class="badge ${badgeClass}">${r.estado}</span></td>
                <td style="text-align: right; white-space: nowrap;">
                    ${esPendiente ? `
                        <button class="btn btn-primary" style="padding: 4px 12px; font-size: 12px;" onclick="abrirModalSurtir(${r.id})">
                            Surtir Receta
                        </button>
                    ` : `
                        <button class="btn btn-secondary" style="padding: 4px 10px; font-size: 12px;" onclick="abrirModalSurtir(${r.id})">
                            Ver Detalle
                        </button>
                    `}
                </td>
            </tr>
        `;
    }).join('');
}

// Abrir modal de surtido de receta
function abrirModalSurtir(idReceta) {
    const r = recetasCache.find(item => item.id === idReceta);
    if (!r) return;

    recetaSeleccionada = r;
    const esPendiente = r.estado === 'Pendiente';

    document.getElementById('modal-surtir-titulo').textContent = `Receta Médica · Folio #REC-${String(r.id).padStart(4, '0')}`;
    document.getElementById('modal-paciente').textContent = `${r.paciente} (${r.expediente})`;
    document.getElementById('modal-medico').textContent = r.medico;
    document.getElementById('modal-diagnostico').textContent = r.diagnostico || 'Sin diagnóstico registrado';

    const alertBanner = document.getElementById('modal-surtir-alert');
    const btnConfirmar = document.getElementById('btn-confirmar-surtido');
    const tbody = document.getElementById('tabla-modal-detalles-body');

    let todoTieneStock = true;

    tbody.innerHTML = (r.detalles || []).map(d => {
        const tieneSuficiente = d.existenciaActual >= d.cantidadSolicitada;
        if (!tieneSuficiente) todoTieneStock = false;

        const badgeStock = tieneSuficiente
            ? `<span class="badge badge-normal">Disponible (${d.existenciaActual})</span>`
            : `<span class="badge badge-bajo">Faltan ${d.cantidadSolicitada - d.existenciaActual} (Hay ${d.existenciaActual})</span>`;

        return `
            <tr>
                <td style="font-weight: 500;">${d.nombreMedicamento}</td>
                <td style="color: var(--text-muted);">${d.dosis || '-'} (${d.dias || 0} días)</td>
                <td style="font-weight: bold;">${d.cantidadSolicitada} pz</td>
                <td>${d.existenciaActual} pz</td>
                <td>${badgeStock}</td>
            </tr>
        `;
    }).join('');

    // Ajustar estado y botón del modal
    if (!esPendiente) {
        alertBanner.className = 'form-alert form-alert-success';
        alertBanner.textContent = '✔️ Esta receta ya fue surtida y entregada al paciente.';
        alertBanner.style.display = 'block';
        btnConfirmar.style.display = 'none';
    } else if (todoTieneStock) {
        alertBanner.className = 'form-alert form-alert-success';
        alertBanner.textContent = '✔️ Stock disponible en farmacia para surtir todos los medicamentos prescritos.';
        alertBanner.style.display = 'block';
        btnConfirmar.style.display = 'inline-block';
        btnConfirmar.disabled = false;
    } else {
        alertBanner.className = 'form-alert form-alert-error';
        alertBanner.textContent = '⚠️ Stock insuficiente en bodega para surtir la totalidad de la receta.';
        alertBanner.style.display = 'block';
        btnConfirmar.style.display = 'inline-block';
        btnConfirmar.disabled = true;
    }

    document.getElementById('modal-surtir').style.display = 'flex';
}

function cerrarModalSurtir() {
    document.getElementById('modal-surtir').style.display = 'none';
    recetaSeleccionada = null;
}

// Confirmar surtido de receta (descuenta stock en tiempo real)
async function confirmarSurtido() {
    if (!recetaSeleccionada) return;

    const idReceta = recetaSeleccionada.id;
    const btnConfirmar = document.getElementById('btn-confirmar-surtido');
    btnConfirmar.disabled = true;
    btnConfirmar.textContent = 'Descontando inventario...';

    try {
        const res = await fetch(`${API_URL}/recetas/${idReceta}/surtir`, {
            method: 'PUT'
        });

        if (res.ok) {
            cerrarModalSurtir();
            mostrarToast(`¡Receta #REC-${String(idReceta).padStart(4, '0')} surtida con éxito e inventario actualizado!`, "success");
            
            // Recargar recetas e inventario en tiempo real
            await cargarRecetas();
            await cargarInventario();
        } else {
            const errorMsg = await res.text();
            mostrarToast("Error al surtir receta: " + errorMsg, "error");
        }
    } catch (err) {
        console.error("Error al surtir receta:", err);
        mostrarToast("Error de conexión al surtir la receta.", "error");
    } finally {
        btnConfirmar.disabled = false;
        btnConfirmar.textContent = 'Confirmar Entrega y Descontar Stock';
    }
}

// -------------------------------------------------------------
// CONTROL DE INVENTARIO Y LOTES (HU9 & HU15)
// -------------------------------------------------------------

// Obtener inventario desde el backend (HU9)
async function cargarInventario() {
    try {
        const res = await fetch(`${API_URL}/inventario`);
        if (res.ok) {
            inventarioCache = await res.json();
            renderTablaInventario(inventarioCache);
        } else {
            console.error("Error al obtener el inventario.");
        }
    } catch (error) {
        console.error("Error de conexión con el backend:", error);
    }
}

// Renderizar la tabla aplicando insignias de estado (Stock bajo / Normal)
function renderTablaInventario(medicamentos) {
    const tbody = document.getElementById('tabla-inventario-body');
    if (!tbody) return;

    tbody.innerHTML = medicamentos.map(m => {
        let badgeClass = "badge-normal";
        let badgeText = "Disponible";

        if (m.existencia <= m.stockMinimo) {
            badgeClass = "badge-bajo";
            badgeText = "Stock Bajo";
        }

        return `
            <tr>
                <td style="font-weight: 500;">${m.nombre}</td>
                <td style="font-weight: bold;">${m.existencia}</td>
                <td>${m.stockMinimo}</td>
                <td>${m.lote}</td>
                <td>${formatearFecha(m.caducidad)}</td>
                <td>$${m.precio.toFixed(2)}</td>
                <td><span class="badge ${badgeClass}">${badgeText}</span></td>
            </tr>
        `;
    }).join('');
}

// Registrar nuevo medicamento / lote (HU15)
async function registrarMedicamento(e) {
    e.preventDefault();

    const payload = {
        nombre: document.getElementById('nombre').value.trim(),
        existencia: parseInt(document.getElementById('existencia').value),
        stockMinimo: parseInt(document.getElementById('stockMinimo').value),
        lote: document.getElementById('lote').value.trim(),
        caducidad: document.getElementById('caducidad').value,
        precio: parseFloat(document.getElementById('precio').value)
    };

    try {
        const res = await fetch(`${API_URL}/inventario`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            mostrarToast("Medicamento registrado exitosamente en el inventario.", "success");
            document.getElementById('form-medicamento').reset();
            switchTab('inventario');
            await cargarInventario();
        } else {
            const err = await res.text();
            mostrarToast("Error al registrar medicamento: " + err, "error");
        }
    } catch (error) {
        mostrarToast("Error de conexión con el servidor.", "error");
    }
}

// -------------------------------------------------------------
// UTILIDADES COMPARTIDAS
// -------------------------------------------------------------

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

function formatearFecha(fechaStr) {
    if (!fechaStr) return '-';
    const partes = String(fechaStr).split('-');
    if (partes.length === 3) {
        return `${partes[2]}/${partes[1]}/${partes[0]}`;
    }
    return fechaStr;
}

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
