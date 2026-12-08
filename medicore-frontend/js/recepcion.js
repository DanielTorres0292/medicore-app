const API_URL = "http://localhost:7070/api";

// Estados en memoria
let pacientesCache = [];
let citasCache = [];
let editandoExpediente = null;
let timerBusquedaPacientes = null;
let timerBusquedaCitas = null;
let idCitaACancelar = null;

// Horarios de consulta clínica habituales (Dra. Elena Pérez)
const HORARIOS_CONSULTA = [
    "08:00", "08:30", "09:00", "09:30", "10:00", "10:30",
    "11:00", "11:30", "12:00", "12:30", "14:00", "14:30",
    "15:00", "15:30", "16:00", "16:30", "17:00"
];

// =================================================================
// INICIALIZACIÓN
// =================================================================
document.addEventListener('DOMContentLoaded', () => {
    // 1. Verificación de sesión de usuario
    const usuarioSesion = JSON.parse(localStorage.getItem('usuarioSesion'));
    if (usuarioSesion && usuarioSesion.nombre) {
        const headerEl = document.getElementById('nombre-recepcion-header');
        if (headerEl) {
            headerEl.textContent = `${usuarioSesion.nombre} · Recepción`;
        }
    } else {
        window.location.href = 'index.html';
        return;
    }

    // 2. Establecer límite de fecha de nacimiento (máximo el día de hoy - CP-14)
    const inputFechaNac = document.getElementById('fechaNacimiento');
    if (inputFechaNac) {
        inputFechaNac.max = new Date().toISOString().split('T')[0];
    }

    // 3. Establecer fecha mínima para agendar citas (hoy en adelante - DEF-02, CT-05)
    const inputFechaCita = document.getElementById('cita-fecha');
    if (inputFechaCita) {
        const hoy = new Date().toISOString().split('T')[0];
        inputFechaCita.min = hoy;
        inputFechaCita.value = hoy;
    }

    // 4. Asegurar que los modales estén ocultos por defecto
    const modalCancelar = document.getElementById('modal-confirmar-cancelar');
    if (modalCancelar) {
        modalCancelar.style.display = 'none';
    }
    const modalEliminar = document.getElementById('modal-confirmar-eliminar-paciente');
    if (modalEliminar) {
        modalEliminar.style.display = 'none';
    }

    // 5. Cargar datos iniciales
    cargarPacientes();
    cargarCitas();

    // 6. Cerrar dropdown de búsqueda de pacientes si se hace clic fuera
    document.addEventListener('click', (e) => {
        const dropdown = document.getElementById('dropdown-resultados-paciente');
        const inputBusqueda = document.getElementById('cita-busqueda-paciente');
        if (dropdown && !dropdown.contains(e.target) && e.target !== inputBusqueda) {
            dropdown.style.display = 'none';
        }
    });
});

// =================================================================
// NAVEGACIÓN ENTRE VISTAS DEL MENÚ LATERAL
// =================================================================
function switchModulo(modulo) {
    const tabPacientes = document.getElementById('tab-pacientes');
    const tabCitas = document.getElementById('tab-citas');
    const tabAgendarCita = document.getElementById('tab-agendar-cita');

    const navDir = document.getElementById('nav-directorio');
    const navCit = document.getElementById('nav-citas');
    const navNue = document.getElementById('nav-nuevo');
    const navAge = document.getElementById('nav-agendar');

    // Desactivar todos los botones laterales
    [navDir, navCit, navNue, navAge].forEach(btn => {
        if (btn) btn.classList.remove('active');
    });

    if (modulo === 'directorio') {
        tabPacientes.style.display = 'block';
        tabCitas.style.display = 'none';
        tabAgendarCita.style.display = 'none';
        navDir.classList.add('active');
        cerrarFormulario();
    } else if (modulo === 'citas') {
        tabPacientes.style.display = 'none';
        tabCitas.style.display = 'block';
        tabAgendarCita.style.display = 'none';
        navCit.classList.add('active');
        cerrarFormulario();
        cargarCitas();
    } else if (modulo === 'nuevo-paciente') {
        tabPacientes.style.display = 'block';
        tabCitas.style.display = 'none';
        tabAgendarCita.style.display = 'none';
        navNue.classList.add('active');
        abrirFormularioNuevo();
    } else if (modulo === 'agendar-cita') {
        tabPacientes.style.display = 'none';
        tabCitas.style.display = 'none';
        tabAgendarCita.style.display = 'block';
        navAge.classList.add('active');
        cerrarFormulario();

        // Inicializar fecha en hoy si no tiene valor
        const inputFecha = document.getElementById('cita-fecha');
        if (inputFecha && !inputFecha.value) {
            inputFecha.value = new Date().toISOString().split('T')[0];
        }
        cargarHorariosDisponibles();
    }
}

// =================================================================
// GESTIÓN DE PACIENTES (HU-01, HU-02)
// =================================================================

// Cargar pacientes desde el backend (HU-01, CA-1, CP-01)
async function cargarPacientes(criterio = '') {
    try {
        const url = criterio ? `${API_URL}/pacientes?q=${encodeURIComponent(criterio)}` : `${API_URL}/pacientes`;
        const res = await fetch(url);

        if (res.ok) {
            pacientesCache = await res.json();
            renderTablaPacientes(pacientesCache);
            actualizarEstadisticas(pacientesCache);
        } else {
            mostrarToast("Error al obtener la lista de pacientes.", "error");
        }
    } catch (error) {
        console.error("Error al cargar pacientes:", error);
        mostrarToast("No fue posible conectar con el servidor.", "error");
    }
}

// Búsqueda de pacientes con debounce (CA-2, CP-02, CP-06, CP-07, CP-08, CP-09)
function filtrarPacientes() {
    clearTimeout(timerBusquedaPacientes);
    const query = document.getElementById('input-busqueda').value.trim();
    timerBusquedaPacientes = setTimeout(() => {
        cargarPacientes(query);
    }, 250);
}

// Limpiar filtro de búsqueda de pacientes (CP-09)
function limpiarBusquedaPacientes() {
    document.getElementById('input-busqueda').value = '';
    cargarPacientes('');
}

// Renderizar tabla de pacientes (CA-1, CP-01, CP-08)
function renderTablaPacientes(pacientes) {
    const tbody = document.getElementById('tabla-pacientes-body');
    if (!tbody) return;

    if (pacientes.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="7" style="text-align: center; padding: 32px; color: var(--text-muted);">
                    No se encontraron pacientes registrados con ese criterio de búsqueda.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = pacientes.map(p => {
        const edad = calcularEdad(p.fechaNacimiento);
        const edadTexto = edad !== null ? `(${edad} años)` : '';
        const seguro = p.seguroMedico || 'Particular';
        const badgeSeguro = seguro.toLowerCase().includes('particular')
            ? '<span class="badge" style="background:#e2e8f0; color:#334155;">Particular</span>'
            : `<span class="badge badge-normal">${seguro}</span>`;

        return `
            <tr>
                <td>
                    <span class="user-pill" style="font-size: 12px; cursor: pointer;" title="Clic para copiar" onclick="copiarExpediente('${p.expediente}')">
                        ${p.expediente} 📋
                    </span>
                </td>
                <td style="font-weight: 500;">${p.nombres} ${p.apellidos}</td>
                <td>${formatearFecha(p.fechaNacimiento)} <small style="color: var(--text-muted);">${edadTexto}</small></td>
                <td>${p.telefono ? p.telefono : '<span style="color: #94a3b8;">-</span>'}</td>
                <td>${p.correo ? p.correo : '<span style="color: #94a3b8;">-</span>'}</td>
                <td>${badgeSeguro}</td>
                <td style="text-align: right; white-space: nowrap;">
                    <button class="btn btn-primary" style="padding: 4px 10px; font-size: 12px; margin-right: 6px; background-color: #0d9488;" onclick="agendarCitaParaPaciente('${p.expediente}')" title="Agendar cita médica para este paciente">
                        📅 Cita
                    </button>
                    <button class="btn btn-secondary" style="padding: 4px 10px; font-size: 12px; margin-right: 6px;" onclick="prepararEdicion('${p.expediente}')">
                        Editar
                    </button>
                    <button class="btn btn-secondary" style="padding: 4px 8px; font-size: 12px; margin-right: 6px;" onclick="copiarExpediente('${p.expediente}')" title="Copiar número de expediente">
                        Copiar
                    </button>
                    <button class="btn btn-secondary" style="padding: 4px 8px; font-size: 12px; color: #dc2626;" onclick="solicitarEliminarPaciente('${p.expediente}')" title="Eliminar registro del paciente">
                        🗑️ Eliminar
                    </button>
                </td>
            </tr>
        `;
    }).join('');
}

// Actualizar contadores de métricas de pacientes (CA-1, CA-2, CP-01, CP-02)
function actualizarEstadisticas(pacientes) {
    const totalEl = document.getElementById('stat-total');
    const asegEl = document.getElementById('stat-asegurados');
    const partEl = document.getElementById('stat-particulares');

    if (!totalEl || !asegEl || !partEl) return;

    totalEl.textContent = pacientes.length;
    const particulares = pacientes.filter(p => !p.seguroMedico || p.seguroMedico.toLowerCase() === 'particular').length;
    partEl.textContent = particulares;
    asegEl.textContent = pacientes.length - particulares;
}

// Abrir formulario para nuevo paciente (CA-3, CP-03)
function abrirFormularioNuevo() {
    switchModulo('directorio');
    editandoExpediente = null;
    const panel = document.getElementById('panel-formulario-paciente');
    panel.style.display = 'block';

    document.getElementById('titulo-form').textContent = 'Registrar nuevo paciente';
    const badgeModo = document.getElementById('badge-modo');
    badgeModo.textContent = 'Nuevo';
    badgeModo.className = 'badge badge-normal';
    document.getElementById('btn-submit-form').textContent = 'Guardar Paciente';

    // Restablecer formulario
    document.getElementById('form-paciente').reset();

    const inputExp = document.getElementById('expediente');
    inputExp.readOnly = false;
    inputExp.style.backgroundColor = 'transparent';
    document.getElementById('btn-generar-exp').style.display = 'inline-block';
    document.getElementById('ayuda-expediente').textContent = 'Identificador único del paciente (puedes ingresar uno o autogenerarlo).';

    const navNue = document.getElementById('nav-nuevo');
    const navDir = document.getElementById('nav-directorio');
    if (navNue) navNue.classList.add('active');
    if (navDir) navDir.classList.remove('active');

    // Generar sugerencia de siguiente expediente disponible (CP-03, CP-15)
    generarSugerenciaExpediente();

    panel.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

// Cerrar formulario de paciente (CA-3, CP-16)
function cerrarFormulario() {
    const panel = document.getElementById('panel-formulario-paciente');
    if (panel) panel.style.display = 'none';
    const form = document.getElementById('form-paciente');
    if (form) form.reset();
    editandoExpediente = null;
}

// Preparar edición de paciente existente
function prepararEdicion(expediente) {
    switchModulo('directorio');
    const paciente = pacientesCache.find(p => p.expediente === expediente);
    if (!paciente) return;

    editandoExpediente = expediente;
    const panel = document.getElementById('panel-formulario-paciente');
    panel.style.display = 'block';

    document.getElementById('titulo-form').textContent = `Editar paciente: ${paciente.expediente}`;
    const badgeModo = document.getElementById('badge-modo');
    badgeModo.textContent = 'Edición';
    badgeModo.className = 'badge badge-caducar';
    document.getElementById('btn-submit-form').textContent = 'Actualizar Datos';

    // Cargar datos en los campos
    const inputExp = document.getElementById('expediente');
    inputExp.value = paciente.expediente;
    inputExp.readOnly = true;
    inputExp.style.backgroundColor = '#f1f5f9';
    document.getElementById('btn-generar-exp').style.display = 'none';
    document.getElementById('ayuda-expediente').textContent = 'El número de expediente no se puede modificar.';

    document.getElementById('nombres').value = paciente.nombres || '';
    document.getElementById('apellidos').value = paciente.apellidos || '';
    document.getElementById('fechaNacimiento').value = formatearFechaParaInput(paciente.fechaNacimiento);
    document.getElementById('telefono').value = paciente.telefono || '';
    document.getElementById('correo').value = paciente.correo || '';
    document.getElementById('seguroMedico').value = paciente.seguroMedico || 'Particular';

    panel.scrollIntoView({ behavior: 'smooth', block: 'start' });
    document.getElementById('nombres').focus();
}

// Autogenerar sugerencia de siguiente expediente disponible (CP-15)
async function generarSugerenciaExpediente() {
    try {
        const res = await fetch(`${API_URL}/pacientes/siguiente-expediente`);
        if (res.ok) {
            const sugerencia = await res.text();
            document.getElementById('expediente').value = sugerencia.trim();
        } else {
            generarSugerenciaLocal();
        }
    } catch (err) {
        generarSugerenciaLocal();
    }
}

function generarSugerenciaLocal() {
    let maxNum = 0;
    pacientesCache.forEach(p => {
        if (p.expediente && p.expediente.startsWith('EXP-')) {
            const n = parseInt(p.expediente.replace('EXP-', ''), 10);
            if (!isNaN(n) && n > maxNum) maxNum = n;
        }
    });
    const siguiente = `EXP-${String(maxNum + 1).padStart(4, '0')}`;
    document.getElementById('expediente').value = siguiente;
}

// Guardar o Actualizar Paciente con validaciones estrictas (HU-02, CA-4, CA-5, CP-04, CP-10, CP-11, CP-12, CP-13, CP-14)
async function guardarPaciente(event) {
    event.preventDefault();

    const payload = {
        expediente: document.getElementById('expediente').value.trim(),
        nombres: document.getElementById('nombres').value.trim(),
        apellidos: document.getElementById('apellidos').value.trim(),
        fechaNacimiento: document.getElementById('fechaNacimiento').value,
        telefono: document.getElementById('telefono').value.trim(),
        correo: document.getElementById('correo').value.trim(),
        seguroMedico: document.getElementById('seguroMedico').value
    };

    // CA-4: Validar campos obligatorios (CP-05, CP-10, CP-11)
    if (!payload.expediente) {
        mostrarToast("El número de expediente es obligatorio.", "error");
        document.getElementById('expediente').focus();
        return;
    }
    if (!payload.nombres) {
        mostrarToast("El nombre del paciente es obligatorio.", "error");
        document.getElementById('nombres').focus();
        return;
    }
    if (!payload.apellidos) {
        mostrarToast("Los apellidos del paciente son obligatorios.", "error");
        document.getElementById('apellidos').focus();
        return;
    }
    if (!payload.fechaNacimiento) {
        mostrarToast("La fecha de nacimiento es obligatoria.", "error");
        document.getElementById('fechaNacimiento').focus();
        return;
    }

    // CA-5 & CP-14: Rechazar fecha de nacimiento futura
    const hoy = new Date().toISOString().split('T')[0];
    if (payload.fechaNacimiento > hoy) {
        mostrarToast("La fecha de nacimiento no puede ser una fecha futura.", "error");
        document.getElementById('fechaNacimiento').focus();
        return;
    }

    // CA-5 & CP-13: Validar formato de correo electrónico
    if (payload.correo && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(payload.correo)) {
        mostrarToast("El formato del correo electrónico es inválido (ejemplo: usuario@correo.com).", "error");
        document.getElementById('correo').focus();
        return;
    }

    // CA-5 & CP-12: Rechazar expediente duplicado si es nuevo registro
    if (!editandoExpediente) {
        const existeLocal = pacientesCache.some(p => p.expediente.toUpperCase() === payload.expediente.toUpperCase());
        if (existeLocal) {
            mostrarToast(`El número de expediente ${payload.expediente} ya se encuentra registrado.`, "error");
            document.getElementById('expediente').focus();
            return;
        }
    }

    try {
        let res;
        if (editandoExpediente) {
            // Actualización (PUT)
            res = await fetch(`${API_URL}/pacientes/${encodeURIComponent(editandoExpediente)}`, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });
        } else {
            // Alta nueva (POST)
            res = await fetch(`${API_URL}/pacientes`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });
        }

        if (res.ok) {
            const mensajeExito = editandoExpediente ? "Paciente actualizado correctamente." : "Paciente registrado con éxito.";
            mostrarToast(mensajeExito, "success");
            cerrarFormulario();
            await cargarPacientes();
        } else {
            const errorText = await res.text();
            mostrarToast(errorText || "No se pudo guardar el paciente.", "error");
        }
    } catch (error) {
        console.error("Error al guardar paciente:", error);
        mostrarToast("Error de conexión al servidor al guardar paciente.", "error");
    }
}

// Copiar número de expediente al portapapeles sin alert nativo
function copiarExpediente(expediente) {
    if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(expediente).then(() => {
            mostrarToast(`Expediente ${expediente} copiado al portapapeles.`, "success");
        }).catch(() => {
            mostrarToast(`Expediente: ${expediente}`, "info");
        });
    } else {
        mostrarToast(`Expediente: ${expediente}`, "info");
    }
}

// =================================================================
// GESTIÓN DE CITAS MÉDICAS (DEF-01, DEF-02, CT-01 a CT-06)
// =================================================================

// Cargar todas las citas desde el backend
async function cargarCitas() {
    try {
        const res = await fetch(`${API_URL}/citas`);
        if (res.ok) {
            citasCache = await res.json();
            renderTablaCitas(citasCache);
            actualizarEstadisticasCitas(citasCache);
        } else {
            console.warn("No se pudieron cargar las citas del servidor.");
        }
    } catch (err) {
        console.error("Error al cargar citas:", err);
    }
}

// Filtrar citas en tiempo real
function filtrarCitas() {
    clearTimeout(timerBusquedaCitas);
    const query = document.getElementById('input-busqueda-citas').value.trim().toLowerCase();
    timerBusquedaCitas = setTimeout(() => {
        if (!query) {
            renderTablaCitas(citasCache);
            return;
        }
        const filtradas = citasCache.filter(c => {
            const pac = (c.nombrePaciente || '').toLowerCase();
            const exp = (c.expedientePaciente || '').toLowerCase();
            const mot = (c.motivo || '').toLowerCase();
            return pac.includes(query) || exp.includes(query) || mot.includes(query);
        });
        renderTablaCitas(filtradas);
    }, 250);
}

// Renderizar tabla de citas programadas
function renderTablaCitas(citas) {
    const tbody = document.getElementById('tabla-citas-body');
    if (!tbody) return;

    if (!citas || citas.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="8" style="text-align: center; padding: 32px; color: var(--text-muted);">
                    No hay citas médicas agendadas actualmente.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = citas.map(c => {
        const estado = c.estado || 'Programada';
        let badgeEstado = '<span class="badge badge-normal">Programada</span>';
        if (estado === 'Atendida') {
            badgeEstado = '<span class="badge badge-success">Atendida</span>';
        } else if (estado === 'Cancelada') {
            badgeEstado = '<span class="badge badge-urgente">Cancelada</span>';
        }

        const btnAcciones = estado === 'Programada'
            ? `<button class="btn btn-secondary" style="padding: 4px 8px; font-size: 12px; margin-right: 6px;" onclick="solicitarReprogramarCita(${c.id})" title="Reprogramar fecha y horario">✏️ Modificar</button>` +
              `<button class="btn btn-secondary" style="padding: 4px 8px; font-size: 12px; color: #dc2626;" onclick="solicitarCancelarCita(${c.id})" title="Cancelar cita">❌ Cancelar</button>`
            : `<span style="color: var(--text-muted); font-size: 12px;">Cita ${estado.toLowerCase()}</span>`;

        return `
            <tr>
                <td><strong>#${String(c.id).padStart(4, '0')}</strong></td>
                <td>
                    <div style="font-weight: 600; color: var(--accent);">${formatearFecha(c.fecha)}</div>
                    <div style="font-size: 13px; color: var(--text-muted); font-weight: 500;">🕐 ${c.hora} hrs</div>
                </td>
                <td>
                    <div style="font-weight: 500;">${c.nombrePaciente || 'Paciente no especificado'}</div>
                    <small class="user-pill" style="font-size: 11px;">${c.expedientePaciente}</small>
                </td>
                <td>${c.telefonoPaciente || '<span style="color: #94a3b8;">-</span>'}</td>
                <td>${c.nombreMedico || 'Dra. Elena Pérez'}</td>
                <td style="max-width: 220px; font-size: 13px;">${c.motivo || 'Consulta general'}</td>
                <td>${badgeEstado}</td>
                <td style="text-align: right; white-space: nowrap;">
                    ${btnAcciones}
                </td>
            </tr>
        `;
    }).join('');
}

// Actualizar contadores de citas
function actualizarEstadisticasCitas(citas) {
    const totalEl = document.getElementById('stat-citas-total');
    const hoyEl = document.getElementById('stat-citas-hoy');
    const canceladasEl = document.getElementById('stat-citas-canceladas');

    if (!totalEl || !hoyEl || !canceladasEl) return;

    totalEl.textContent = citas.length;

    const fechaHoy = new Date().toISOString().split('T')[0];
    const citasHoy = citas.filter(c => c.fecha === fechaHoy && c.estado !== 'Cancelada').length;
    hoyEl.textContent = citasHoy;

    const canceladas = citas.filter(c => c.estado === 'Cancelada').length;
    canceladasEl.textContent = canceladas;
}

// =================================================================
// FORMULARIO DE AGENDAR CITA MÉDICA (DEF-01, DEF-02, CT-01 a CT-06)
// =================================================================

// Agendar cita directa desde el botón en la fila de la tabla de pacientes
function agendarCitaParaPaciente(expediente) {
    const paciente = pacientesCache.find(p => p.expediente === expediente);
    if (paciente) {
        seleccionarPacienteParaCita(paciente);
    }
    switchModulo('agendar-cita');
}

// CT-01: Búsqueda dinámica de pacientes dentro del formulario de agendar cita
function buscarPacientesParaCita() {
    const input = document.getElementById('cita-busqueda-paciente');
    const dropdown = document.getElementById('dropdown-resultados-paciente');
    const query = input.value.trim().toLowerCase();

    if (!query) {
        dropdown.style.display = 'none';
        return;
    }

    const coincidencias = pacientesCache.filter(p => {
        const nom = (p.nombres + ' ' + p.apellidos).toLowerCase();
        const exp = (p.expediente || '').toLowerCase();
        return nom.includes(query) || exp.includes(query);
    });

    if (coincidencias.length === 0) {
        dropdown.innerHTML = `
            <div style="padding: 10px 14px; font-size: 13px; color: var(--text-muted);">
                No se encontraron pacientes registrados con "${query}".
            </div>
        `;
        dropdown.style.display = 'block';
        return;
    }

    dropdown.innerHTML = coincidencias.map(p => `
        <div style="padding: 8px 14px; border-bottom: 1px solid #f1f5f9; cursor: pointer; transition: background 0.15s ease;"
             onmouseover="this.style.background='#f8fafc'"
             onmouseout="this.style.background='transparent'"
             onclick='seleccionarPacienteParaCita(${JSON.stringify(p).replace(/'/g, "&#39;")})'>
            <div style="font-weight: 600; font-size: 13px; color: var(--text-primary);">${p.nombres} ${p.apellidos}</div>
            <div style="font-size: 11px; color: var(--text-muted);">
                Exp: <strong>${p.expediente}</strong> · Tel: ${p.telefono || 'Sin tel'} · Seguro: ${p.seguroMedico || 'Particular'}
            </div>
        </div>
    `).join('');

    dropdown.style.display = 'block';
}

// Seleccionar paciente en la ficha del formulario (CT-01)
function seleccionarPacienteParaCita(paciente) {
    document.getElementById('cita-expediente').value = paciente.expediente;
    document.getElementById('cita-paciente-nombre').textContent = `${paciente.nombres} ${paciente.apellidos}`;
    document.getElementById('cita-paciente-exp').textContent = paciente.expediente;
    document.getElementById('cita-paciente-tel').textContent = paciente.telefono || 'Sin teléfono';
    document.getElementById('cita-paciente-seguro').textContent = paciente.seguroMedico || 'Particular';

    document.getElementById('ficha-paciente-seleccionado').style.display = 'block';
    document.getElementById('cita-busqueda-paciente').style.display = 'none';
    document.getElementById('dropdown-resultados-paciente').style.display = 'none';
    document.getElementById('error-paciente-requerido').style.display = 'none';
}

// Limpiar paciente seleccionado en el formulario
function limpiarPacienteSeleccionado() {
    document.getElementById('cita-expediente').value = '';
    document.getElementById('ficha-paciente-seleccionado').style.display = 'none';
    const inputBusqueda = document.getElementById('cita-busqueda-paciente');
    inputBusqueda.style.display = 'block';
    inputBusqueda.value = '';
    document.getElementById('dropdown-resultados-paciente').style.display = 'none';
}

// DEF-01 (CT-02): Consultar y cargar horarios disponibles de la doctora para la fecha seleccionada
async function cargarHorariosDisponibles() {
    const inputFecha = document.getElementById('cita-fecha');
    const selectHora = document.getElementById('cita-hora');
    const ayudaHora = document.getElementById('ayuda-hora');
    const fecha = inputFecha.value;

    if (!fecha) {
        selectHora.innerHTML = '<option value="">Selecciona fecha primero...</option>';
        return;
    }

    // DEF-02 (CT-05): Validación de fecha pasada en tiempo real
    const hoy = new Date().toISOString().split('T')[0];
    if (fecha < hoy) {
        mostrarToast("No es posible seleccionar una fecha anterior a la actual.", "error");
        inputFecha.value = hoy;
        return cargarHorariosDisponibles();
    }

    selectHora.innerHTML = '<option value="">Consultando disponibilidad...</option>';

    try {
        const res = await fetch(`${API_URL}/citas/ocupadas?fecha=${encodeURIComponent(fecha)}&idMedico=2`);
        let horasOcupadas = [];
        if (res.ok) {
            horasOcupadas = await res.json();
        }

        // Poblar el selector de horas
        selectHora.innerHTML = '<option value="">-- Selecciona un horario libre --</option>';

        let disponiblesCount = 0;
        HORARIOS_CONSULTA.forEach(hora => {
            const ocupada = horasOcupadas.includes(hora);
            const opt = document.createElement('option');
            opt.value = hora;
            if (ocupada) {
                opt.textContent = `${hora} hrs (Ocupado - Dra. Elena Pérez)`;
                opt.disabled = true;
                opt.style.color = '#94a3b8';
            } else {
                opt.textContent = `${hora} hrs (Disponible)`;
                disponiblesCount++;
            }
            selectHora.appendChild(opt);
        });

        if (disponiblesCount === 0) {
            ayudaHora.textContent = "⚠️ Todos los horarios están ocupados para esta fecha.";
            ayudaHora.style.color = "#dc2626";
        } else {
            ayudaHora.textContent = `✅ ${disponiblesCount} horarios disponibles con la Dra. Elena Pérez.`;
            ayudaHora.style.color = "#16a34a";
        }

    } catch (err) {
        console.error("Error al obtener horas ocupadas:", err);
        selectHora.innerHTML = '<option value="">-- Selecciona horario --</option>';
        HORARIOS_CONSULTA.forEach(hora => {
            const opt = document.createElement('option');
            opt.value = hora;
            opt.textContent = `${hora} hrs`;
            selectHora.appendChild(opt);
        });
    }
}

// Confirmar y guardar la cita médica (DEF-01, DEF-02, CT-03, CT-04, CT-05, CT-06)
async function guardarCita(event) {
    event.preventDefault();

    const expediente = document.getElementById('cita-expediente').value.trim();
    const idMedico = parseInt(document.getElementById('cita-medico-id').value, 10) || 2;
    const fecha = document.getElementById('cita-fecha').value;
    const hora = document.getElementById('cita-hora').value;
    const motivo = document.getElementById('cita-motivo').value.trim() || 'Consulta médica general';

    // CT-06: Guardar cita sin seleccionar paciente -> Rechazar
    if (!expediente) {
        document.getElementById('error-paciente-requerido').style.display = 'block';
        document.getElementById('cita-busqueda-paciente').focus();
        mostrarToast("Debe seleccionar un paciente para agendar la cita.", "error");
        return;
    }

    // DEF-02 (CT-05): Agendar cita con fecha pasada -> Rechazar
    const hoy = new Date().toISOString().split('T')[0];
    if (!fecha || fecha < hoy) {
        mostrarToast("No es posible agendar una cita con una fecha anterior a la actual.", "error");
        document.getElementById('cita-fecha').focus();
        return;
    }

    // DEF-01 (CT-02, CT-03): Hora requerida
    if (!hora) {
        mostrarToast("Debe seleccionar un horario disponible para la cita.", "error");
        document.getElementById('cita-hora').focus();
        return;
    }

    const payload = {
        expedientePaciente: expediente,
        idMedico: idMedico,
        fecha: fecha,
        hora: hora,
        motivo: motivo,
        estado: 'Programada'
    };

    const btnSubmit = document.getElementById('btn-guardar-cita');
    btnSubmit.disabled = true;
    btnSubmit.textContent = 'Guardando...';

    try {
        const res = await fetch(`${API_URL}/citas`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            // CT-03: Éxito con Toast nativo del sistema
            mostrarToast(`Cita agendada con éxito para el ${formatearFecha(fecha)} a las ${hora} hrs.`, "success");
            
            // Limpiar formulario y paciente seleccionado
            document.getElementById('form-agendar-cita').reset();
            limpiarPacienteSeleccionado();

            // Actualizar lista de citas y cambiar a la vista de citas programadas
            await cargarCitas();
            switchModulo('citas');
        } else {
            // DEF-01 (CT-04): Horario ocupado u error del backend mostrado en Toast de error
            const errorText = await res.text();
            mostrarToast(errorText || "Error al agendar la cita médica.", "error");
            await cargarHorariosDisponibles();
        }
    } catch (err) {
        console.error("Error al registrar cita:", err);
        mostrarToast("Error de conexión al intentar agendar la cita.", "error");
    } finally {
        btnSubmit.disabled = false;
        btnSubmit.textContent = 'Confirmar Cita';
    }
}

// =================================================================
// CANCELACIÓN DE CITAS MÉDICAS CON MOTIVO (HU3)
// =================================================================

function solicitarCancelarCita(id) {
    idCitaACancelar = id;
    const inputMotivo = document.getElementById('motivo-cancelacion-input');
    if (inputMotivo) {
        inputMotivo.value = '';
    }
    const modal = document.getElementById('modal-confirmar-cancelar');
    if (modal) {
        modal.style.display = 'flex';
        if (inputMotivo) inputMotivo.focus();
    }
}

function cerrarModalConfirmarCancelar() {
    idCitaACancelar = null;
    const modal = document.getElementById('modal-confirmar-cancelar');
    if (modal) {
        modal.style.display = 'none';
    }
}

async function ejecutarCancelacionCita() {
    if (!idCitaACancelar) return;
    const id = idCitaACancelar;

    const inputMotivo = document.getElementById('motivo-cancelacion-input');
    const motivoCancelacion = inputMotivo ? inputMotivo.value.trim() : '';

    if (!motivoCancelacion) {
        mostrarToast("Por favor especifica el motivo de la cancelación.", "warning");
        if (inputMotivo) inputMotivo.focus();
        return;
    }

    cerrarModalConfirmarCancelar();

    try {
        const res = await fetch(`${API_URL}/citas/${id}/cancelar`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ motivoCancelacion: motivoCancelacion })
        });

        if (res.ok) {
            mostrarToast("Cita médica cancelada correctamente. El horario ha quedado disponible.", "warning");
            await cargarCitas();
            await cargarHorariosDisponibles();
        } else {
            const err = await res.text();
            mostrarToast(err || "No se pudo cancelar la cita.", "error");
        }
    } catch (err) {
        console.error("Error al cancelar cita:", err);
        mostrarToast("Error de comunicación con el servidor.", "error");
    }
}

// =================================================================
// REPROGRAMACIÓN / MODIFICACIÓN DE CITAS MÉDICAS (HU3)
// =================================================================

function solicitarReprogramarCita(id) {
    const cita = citasCache.find(c => c.id === id);
    if (!cita) return;

    if (cita.estado !== 'Programada') {
        mostrarToast("Solo es posible modificar citas en estado 'Programada'.", "warning");
        return;
    }

    document.getElementById('reprogramar-cita-id').value = cita.id;
    document.getElementById('reprogramar-paciente-nombre').textContent = cita.nombrePaciente || 'Paciente';
    document.getElementById('reprogramar-paciente-exp').textContent = cita.expedientePaciente;
    document.getElementById('reprogramar-cita-actual').textContent = `${formatearFecha(cita.fecha)} a las ${cita.hora} hrs`;

    const inputFecha = document.getElementById('reprogramar-fecha');
    const hoy = new Date().toISOString().split('T')[0];
    inputFecha.min = hoy;
    inputFecha.value = cita.fecha >= hoy ? cita.fecha : hoy;

    document.getElementById('reprogramar-motivo').value = cita.motivo || '';

    const modal = document.getElementById('modal-reprogramar-cita');
    if (modal) {
        modal.style.display = 'flex';
    }

    cargarHorariosDisponiblesReprogramar(cita.hora);
}

function cerrarModalReprogramar() {
    const modal = document.getElementById('modal-reprogramar-cita');
    if (modal) {
        modal.style.display = 'none';
    }
}

async function cargarHorariosDisponiblesReprogramar(horaSeleccionadaPrevia = null) {
    const inputFecha = document.getElementById('reprogramar-fecha');
    const selectHora = document.getElementById('reprogramar-hora');
    const fecha = inputFecha.value;

    if (!fecha) {
        selectHora.innerHTML = '<option value="">Selecciona fecha primero...</option>';
        return;
    }

    selectHora.innerHTML = '<option value="">Consultando disponibilidad...</option>';

    try {
        const res = await fetch(`${API_URL}/citas/ocupadas?fecha=${encodeURIComponent(fecha)}&idMedico=2`);
        let horasOcupadas = [];
        if (res.ok) {
            horasOcupadas = await res.json();
        }

        selectHora.innerHTML = '<option value="">-- Selecciona nuevo horario --</option>';

        HORARIOS_CONSULTA.forEach(hora => {
            const ocupada = horasOcupadas.includes(hora) && hora !== horaSeleccionadaPrevia;
            const opt = document.createElement('option');
            opt.value = hora;
            if (ocupada) {
                opt.textContent = `${hora} hrs (Ocupado)`;
                opt.disabled = true;
                opt.style.color = '#94a3b8';
            } else {
                opt.textContent = `${hora} hrs (Disponible)`;
            }
            if (hora === horaSeleccionadaPrevia) {
                opt.selected = true;
            }
            selectHora.appendChild(opt);
        });
    } catch (err) {
        console.error("Error al obtener disponibilidad:", err);
    }
}

async function guardarReprogramacion(event) {
    event.preventDefault();

    const id = parseInt(document.getElementById('reprogramar-cita-id').value, 10);
    const fecha = document.getElementById('reprogramar-fecha').value;
    const hora = document.getElementById('reprogramar-hora').value;
    const motivo = document.getElementById('reprogramar-motivo').value.trim();

    const hoy = new Date().toISOString().split('T')[0];
    if (fecha < hoy) {
        mostrarToast("No es posible programar una cita en una fecha pasada.", "error");
        return;
    }

    if (!hora) {
        mostrarToast("Por favor selecciona un nuevo horario disponible.", "error");
        return;
    }

    if (!motivo) {
        mostrarToast("El motivo de reprogramación es obligatorio.", "warning");
        return;
    }

    const payload = {
        fecha: fecha,
        hora: hora,
        motivo: motivo
    };

    const btnSubmit = document.getElementById('btn-guardar-reprogramacion');
    btnSubmit.disabled = true;
    btnSubmit.textContent = 'Guardando...';

    try {
        const res = await fetch(`${API_URL}/citas/${id}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            mostrarToast(`Cita reprogramada con éxito para el ${formatearFecha(fecha)} a las ${hora} hrs.`, "success");
            cerrarModalReprogramar();
            await cargarCitas();
        } else {
            const err = await res.text();
            mostrarToast(err || "No se pudo reprogramar la cita.", "error");
            await cargarHorariosDisponiblesReprogramar();
        }
    } catch (err) {
        console.error("Error al reprogramar:", err);
        mostrarToast("Error de comunicación con el servidor.", "error");
    } finally {
        btnSubmit.disabled = false;
        btnSubmit.textContent = 'Guardar Cambios';
    }
}

// =================================================================
// ELIMINACIÓN DE PACIENTES
// =================================================================
let expedienteAEliminar = null;

function solicitarEliminarPaciente(expediente) {
    const paciente = pacientesCache.find(p => p.expediente === expediente);
    if (!paciente) return;

    expedienteAEliminar = expediente;
    document.getElementById('eliminar-paciente-nombre').textContent = `${paciente.nombres} ${paciente.apellidos}`;
    document.getElementById('eliminar-paciente-exp').textContent = paciente.expediente;

    const modal = document.getElementById('modal-confirmar-eliminar-paciente');
    if (modal) {
        modal.style.display = 'flex';
    }
}

function cerrarModalEliminarPaciente() {
    expedienteAEliminar = null;
    const modal = document.getElementById('modal-confirmar-eliminar-paciente');
    if (modal) {
        modal.style.display = 'none';
    }
}

async function ejecutarEliminacionPaciente() {
    if (!expedienteAEliminar) return;
    const expediente = expedienteAEliminar;
    cerrarModalEliminarPaciente();

    try {
        const res = await fetch(`${API_URL}/pacientes/${encodeURIComponent(expediente)}`, {
            method: 'DELETE'
        });

        if (res.ok) {
            mostrarToast(`Paciente ${expediente} eliminado correctamente.`, "success");
            await cargarPacientes();
            await cargarCitas();
        } else {
            const err = await res.text();
            mostrarToast(err || "No se pudo eliminar al paciente.", "error");
        }
    } catch (err) {
        console.error("Error al eliminar paciente:", err);
        mostrarToast("Error de comunicación al intentar eliminar al paciente.", "error");
    }
}

// =================================================================
// UTILIDADES COMPARTIDAS (TOASTS, FORMATOS DE FECHA Y EDAD)
// =================================================================

// Sistema de Notificaciones Toast con animación y estilo nativo de MediCore
function mostrarToast(mensaje, tipo = 'success') {
    const container = document.getElementById('toast-container');
    if (!container) {
        console.log(`[Toast ${tipo}] ${mensaje}`);
        return;
    }

    const toast = document.createElement('div');
    toast.className = `toast toast-${tipo}`;

    let icono = '✔️';
    if (tipo === 'error') icono = '❌';
    if (tipo === 'warning') icono = '⚠️';
    if (tipo === 'info') icono = 'ℹ️';

    toast.innerHTML = `
        <div style="display: flex; align-items: center; gap: 10px;">
            <span style="font-size: 16px;">${icono}</span>
            <span>${mensaje}</span>
        </div>
        <button type="button" style="background:none; border:none; color:inherit; font-size:16px; cursor:pointer; opacity:0.6;" onclick="this.parentElement.remove()">&times;</button>
    `;

    container.appendChild(toast);

    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateX(30px)';
        setTimeout(() => toast.remove(), 300);
    }, 4000);
}

// Formatear fecha YYYY-MM-DD a DD/MM/YYYY
function formatearFecha(fechaStr) {
    if (!fechaStr) return '-';
    const partes = String(fechaStr).split('-');
    if (partes.length === 3) {
        return `${partes[2]}/${partes[1]}/${partes[0]}`;
    }
    return fechaStr;
}

// Formatear fecha para inputs type="date"
function formatearFechaParaInput(fechaStr) {
    if (!fechaStr) return '';
    if (typeof fechaStr === 'string' && fechaStr.includes('-')) {
        return fechaStr.split('T')[0];
    }
    return '';
}

// Calcular edad en base a fecha de nacimiento
function calcularEdad(fechaStr) {
    if (!fechaStr) return null;
    const nacimiento = new Date(fechaStr);
    if (isNaN(nacimiento)) return null;

    const hoy = new Date();
    let edad = hoy.getFullYear() - nacimiento.getFullYear();
    const m = hoy.getMonth() - nacimiento.getMonth();
    if (m < 0 || (m === 0 && hoy.getDate() < nacimiento.getDate())) {
        edad--;
    }
    return edad >= 0 ? edad : null;
}

// Cerrar sesión
function cerrarSesion() {
    localStorage.removeItem('usuarioSesion');
    window.location.href = 'index.html';
}
