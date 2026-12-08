const API_URL = "http://localhost:7070/api";

// Estados en memoria
let pacientesCache = [];
let inventarioCache = [];
let pacienteActual = null;
let consultaIdActual = null;
let recetaItems = [];

// =================================================================
// INICIALIZACIÓN Y SEGURIDAD (HU6, HU12)
// =================================================================
document.addEventListener('DOMContentLoaded', async () => {
    // Criterio HU6 & HU12: Solo el personal clínico autorizado puede consultar su contenido
    const usuarioSesion = JSON.parse(localStorage.getItem('usuarioSesion'));
    if (!usuarioSesion || (usuarioSesion.rol !== 'Médico' && usuarioSesion.rol !== 'Administrador')) {
        alert("Acceso denegado: Solo el personal médico o administrativo autorizado puede acceder a este módulo.");
        window.location.href = 'index.html';
        return;
    }

    // Actualizar nombre del médico en la cabecera
    const headerEl = document.getElementById('nombre-medico-header');
    if (headerEl) {
        headerEl.textContent = `${usuarioSesion.nombre} · ${usuarioSesion.rol}`;
    }

    // Cargar pacientes e inventario de medicamentos
    await cargarPacientes();
    await cargarInventarioMedicamentos();
});

// Manejo de pestañas
function switchTab(tabName) {
    document.getElementById('tab-consulta').style.display = tabName === 'consulta' ? 'block' : 'none';
    document.getElementById('tab-receta').style.display = tabName === 'receta' ? 'block' : 'none';
    document.getElementById('tab-historial').style.display = tabName === 'historial' ? 'block' : 'none';

    document.querySelectorAll('.sidebar nav button').forEach(btn => btn.classList.remove('active'));
    const btnActivo = document.getElementById(`nav-${tabName}`);
    if (btnActivo) btnActivo.classList.add('active');

    if (tabName === 'historial') {
        cargarHistorial();
    }
}

// =================================================================
// SELECTOR DINÁMICO DE PACIENTES (HU6, HU7, HU12)
// =================================================================

// Cargar catálogo de pacientes desde el backend
async function cargarPacientes() {
    try {
        const res = await fetch(`${API_URL}/pacientes`);
        if (res.ok) {
            pacientesCache = await res.json();
            poblarSelectorPacientes(pacientesCache);
        } else {
            mostrarToast("No fue posible cargar el directorio de pacientes.", "error");
        }
    } catch (err) {
        console.error("Error al cargar pacientes:", err);
        mostrarToast("Error de conexión al cargar pacientes.", "error");
    }
}

// Poblar el dropdown de pacientes
function poblarSelectorPacientes(pacientes) {
    const select = document.getElementById('select-paciente');
    if (!select) return;

    select.innerHTML = '<option value="">-- Seleccionar paciente registrado --</option>';

    pacientes.forEach(p => {
        const opt = document.createElement('option');
        opt.value = p.expediente;
        opt.textContent = `${p.nombres} ${p.apellidos} (${p.expediente}) - Seguro: ${p.seguroMedico || 'Particular'}`;
        select.appendChild(opt);
    });

    // Si hay pacientes, seleccionar el primero por conveniencia
    if (pacientes.length > 0) {
        select.value = pacientes[0].expediente;
        seleccionarPaciente(pacientes[0].expediente);
    }
}

// Cambiar el paciente activo en la consulta médica
function seleccionarPaciente(expediente) {
    if (!expediente) {
        pacienteActual = null;
        document.getElementById('ficha-paciente-activo').style.display = 'none';
        document.getElementById('texto-paciente-receta').textContent = '-';
        return;
    }

    const paciente = pacientesCache.find(p => p.expediente === expediente);
    if (!paciente) return;

    pacienteActual = paciente;
    consultaIdActual = null; // Reiniciar consulta activa al cambiar de paciente

    // Actualizar ficha visual del paciente
    document.getElementById('info-paciente-nombre').textContent = `${paciente.nombres} ${paciente.apellidos}`;
    document.getElementById('info-paciente-exp').textContent = paciente.expediente;
    const edad = calcularEdad(paciente.fechaNacimiento);
    document.getElementById('info-paciente-edad').textContent = edad !== null ? `${edad} años` : '-';
    document.getElementById('info-paciente-seguro').textContent = paciente.seguroMedico || 'Particular';
    document.getElementById('ficha-paciente-activo').style.display = 'block';

    // Actualizar banner en receta
    document.getElementById('texto-paciente-receta').textContent = `${paciente.nombres} ${paciente.apellidos} (${paciente.expediente})`;
    document.getElementById('texto-id-consulta').textContent = 'Pendiente de guardar consulta';

    // Limpiar formulario de consulta para nueva atención
    document.getElementById('form-consulta').reset();
    recetaItems = [];
    renderTablaReceta();

    // Si estamos en la pestaña historial, refrescar inmediatamente
    if (document.getElementById('tab-historial').style.display === 'block') {
        cargarHistorial();
    }
}

// =================================================================
// REGISTRO DE CONSULTA MÉDICA (HU6)
// =================================================================

// Guardar consulta médica
async function guardarConsulta(e) {
    if (e && e.preventDefault) e.preventDefault();

    if (!pacienteActual) {
        mostrarToast("Debe seleccionar un paciente registrado para la consulta.", "error");
        document.getElementById('select-paciente').focus();
        return false;
    }

    const tempVal = parseFloat(document.getElementById('temp').value);
    const presionVal = document.getElementById('presion').value.trim();
    const pesoVal = parseFloat(document.getElementById('peso').value);
    const pulsoVal = parseInt(document.getElementById('pulso').value, 10);
    const diagnosticoVal = document.getElementById('diagnostico').value.trim();
    const tratamientoVal = document.getElementById('tratamiento').value.trim();

    // Criterio HU6: Validar valores numéricos de signos vitales
    if (isNaN(tempVal) || tempVal < 34.0 || tempVal > 43.0) {
        mostrarToast("La temperatura debe estar en un rango válido entre 34.0 °C y 43.0 °C.", "error");
        document.getElementById('temp').focus();
        return false;
    }

    if (!presionVal || !/^\d{2,3}\/\d{2,3}$/.test(presionVal)) {
        mostrarToast("La presión arterial debe tener el formato numérico sistólica/diastólica (ej. 120/80).", "error");
        document.getElementById('presion').focus();
        return false;
    }

    if (isNaN(pesoVal) || pesoVal < 1.0 || pesoVal > 350.0) {
        mostrarToast("El peso debe estar en un rango válido entre 1.0 kg y 350.0 kg.", "error");
        document.getElementById('peso').focus();
        return false;
    }

    if (isNaN(pulsoVal) || pulsoVal < 30 || pulsoVal > 220) {
        mostrarToast("El pulso cardíaco debe ser un número entero entre 30 y 220 lpm.", "error");
        document.getElementById('pulso').focus();
        return false;
    }

    // Criterio HU6: El diagnóstico es obligatorio
    if (!diagnosticoVal) {
        mostrarToast("El diagnóstico clínico es obligatorio para registrar la nota médica.", "error");
        document.getElementById('diagnostico').focus();
        return false;
    }

    const usuarioSesion = JSON.parse(localStorage.getItem('usuarioSesion')) || {};
    const idMedico = usuarioSesion.id || 2;

    const payload = {
        expedientePaciente: pacienteActual.expediente,
        idMedico: idMedico,
        temperatura: tempVal,
        presion: presionVal,
        peso: pesoVal,
        pulso: pulsoVal,
        diagnostico: diagnosticoVal,
        tratamiento: tratamientoVal,
        estado: 'Atendida'
    };

    try {
        const res = await fetch(`${API_URL}/consultas`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            const data = await res.json();
            consultaIdActual = data.id || 1;

            mostrarToast(`Consulta médica guardada con éxito (Folio #${consultaIdActual}).`, "success");
            document.getElementById('texto-id-consulta').textContent = `Consulta #${consultaIdActual}`;
            return true;
        } else {
            const err = await res.text();
            mostrarToast(err || "Error al registrar la consulta médica.", "error");
            return false;
        }
    } catch (err) {
        console.error("Error al guardar consulta:", err);
        mostrarToast("Error de conexión al guardar la consulta.", "error");
        return false;
    }
}

// Guardar consulta y pasar automáticamente a la pestaña de emitir receta
async function guardarYEmitirReceta(e) {
    e.preventDefault();
    const guardado = await guardarConsulta(e);
    if (guardado) {
        switchTab('receta');
    }
}

// =================================================================
// EMISIÓN DE RECETA ELECTRÓNICA (HU7)
// =================================================================

// Cargar catálogo de medicamentos desde el inventario central
async function cargarInventarioMedicamentos() {
    try {
        const res = await fetch(`${API_URL}/inventario`);
        if (res.ok) {
            inventarioCache = await res.json();
            poblarSelectorMedicamentos(inventarioCache);
        } else {
            console.warn("No se pudo obtener el inventario de medicamentos.");
        }
    } catch (err) {
        console.error("Error al cargar inventario:", err);
    }
}

// Poblar selector de medicamentos en receta
function poblarSelectorMedicamentos(medicamentos) {
    const select = document.getElementById('select-medicamento');
    if (!select) return;

    select.innerHTML = '<option value="">-- Seleccionar medicamento del catálogo --</option>';

    medicamentos.forEach(m => {
        const opt = document.createElement('option');
        opt.value = m.id;
        const presentacion = m.presentacion ? ` (${m.presentacion})` : '';
        const stockTexto = m.existencia > 0 ? `· Stock: ${m.existencia}` : `· [Agotado]`;
        opt.textContent = `${m.nombre}${presentacion} ${stockTexto}`;
        if (m.existencia <= 0) {
            opt.style.color = '#dc2626';
        }
        select.appendChild(opt);
    });
}

// Agregar medicamento a la tabla temporal de recetas
function agregarMedicamentoFila() {
    const select = document.getElementById('select-medicamento');
    const idMed = parseInt(select.value, 10);
    if (!idMed) return;

    const med = inventarioCache.find(m => m.id === idMed);
    const nombreMed = med ? `${med.nombre} ${med.presentacion || ''}`.trim() : select.options[select.selectedIndex].text;

    // Verificar si ya fue agregado
    const yaExiste = recetaItems.some(i => i.idMedicamento === idMed);
    if (yaExiste) {
        mostrarToast("Este medicamento ya fue agregado a la receta.", "warning");
        select.value = "";
        return;
    }

    recetaItems.push({
        idMedicamento: idMed,
        nombre: nombreMed,
        dosis: "1 tableta cada 8 horas",
        dias: 5,
        cantidadSolicitada: 1
    });

    renderTablaReceta();
    select.value = "";
}

// Renderizar la tabla de prescripciones en receta
function renderTablaReceta() {
    const tbody = document.getElementById('tabla-receta-body');
    if (!tbody) return;

    if (recetaItems.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="5" style="text-align: center; padding: 24px; color: var(--text-muted);">
                    No hay medicamentos prescritos aún. Selecciona uno del catálogo superior.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = recetaItems.map((item, index) => `
        <tr>
            <td style="font-weight: 600; color: var(--text-primary);">${item.nombre}</td>
            <td>
                <input type="text" class="form-control" value="${item.dosis}" style="font-size: 13px;" onchange="recetaItems[${index}].dosis = this.value" placeholder="Ej. 1 cada 8 hrs">
            </td>
            <td>
                <input type="number" min="1" max="90" class="form-control" value="${item.dias}" style="width: 90px; font-size: 13px;" onchange="recetaItems[${index}].dias = parseInt(this.value, 10)">
            </td>
            <td>
                <input type="number" min="1" max="50" class="form-control" value="${item.cantidadSolicitada}" style="width: 90px; font-size: 13px;" onchange="recetaItems[${index}].cantidadSolicitada = parseInt(this.value, 10)">
            </td>
            <td style="text-align: right;">
                <button type="button" class="btn btn-secondary" style="padding: 4px 8px; font-size: 12px; color: #dc2626;" onclick="eliminarItemReceta(${index})">
                    Eliminar
                </button>
            </td>
        </tr>
    `).join('');
}

function eliminarItemReceta(index) {
    recetaItems.splice(index, 1);
    renderTablaReceta();
}

// Emitir Receta al Backend vía POST (HU7)
async function emitirRecetaFinal() {
    if (!pacienteActual) {
        mostrarToast("Debe seleccionar un paciente registrado.", "error");
        return;
    }

    if (!consultaIdActual) {
        mostrarToast("Debe guardar la consulta médica primero para poder vincular la receta electrónica.", "warning");
        switchTab('consulta');
        return;
    }

    if (recetaItems.length === 0) {
        mostrarToast("Agregue al menos un medicamento del catálogo a la receta.", "warning");
        return;
    }

    // Criterio HU7: Vincular receta con consulta y paciente, y registrar con estado 'Pendiente'
    const payload = {
        idConsulta: consultaIdActual,
        detalles: recetaItems
    };

    try {
        const res = await fetch(`${API_URL}/recetas`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (res.ok) {
            mostrarToast("Receta electrónica emitida con éxito. Ha sido enviada a Farmacia con estado 'Pendiente'.", "success");
            recetaItems = [];
            renderTablaReceta();
            consultaIdActual = null;
            document.getElementById('texto-id-consulta').textContent = 'Pendiente de guardar consulta';

            // Redirigir al historial para ver la consulta y receta recién emitidas
            switchTab('historial');
        } else {
            const err = await res.text();
            mostrarToast(err || "Error al emitir la receta electrónica.", "error");
        }
    } catch (err) {
        console.error("Error al emitir receta:", err);
        mostrarToast("Error de conexión al emitir la receta.", "error");
    }
}

// =================================================================
// CONSULTAR HISTORIAL CLÍNICO (HU12)
// =================================================================

// Cargar y mostrar historial clínico cronológico del paciente (HU12)
async function cargarHistorial() {
    const container = document.getElementById('historial-container');
    if (!container) return;

    if (!pacienteActual) {
        container.innerHTML = `
            <div class="card" style="text-align: center; padding: 40px; color: var(--text-muted);">
                <h3>Selecciona un paciente en el selector superior para consultar su historial clínico.</h3>
            </div>
        `;
        return;
    }

    container.innerHTML = `
        <div class="card" style="text-align: center; padding: 32px; color: var(--text-muted);">
            Consultando historial clínico de <strong>${pacienteActual.nombres} ${pacienteActual.apellidos}</strong>...
        </div>
    `;

    try {
        // Criterio HU12: Consultar consultas de la más reciente a la más antigua
        const res = await fetch(`${API_URL}/consultas/historial/${encodeURIComponent(pacienteActual.expediente)}`);

        if (res.ok) {
            const consultas = await res.json();
            renderHistorialClinico(consultas);
        } else {
            container.innerHTML = `
                <div class="card" style="text-align: center; padding: 32px; color: #dc2626;">
                    Error al obtener el historial clínico del paciente.
                </div>
            `;
        }
    } catch (err) {
        console.error("Error al cargar historial:", err);
        container.innerHTML = `
            <div class="card" style="text-align: center; padding: 32px; color: #dc2626;">
                Error de conexión con el servidor.
            </div>
        `;
    }
}

// Renderizar tarjetas del historial clínico (HU12)
function renderHistorialClinico(consultas) {
    const container = document.getElementById('historial-container');
    if (!container) return;

    if (!consultas || consultas.length === 0) {
        container.innerHTML = `
            <div class="card" style="text-align: center; padding: 48px; color: var(--text-muted);">
                <div style="font-size: 36px; margin-bottom: 12px;">📂</div>
                <h3>Sin historial clínico previo</h3>
                <p style="margin-top: 6px; font-size: 14px;">El paciente <strong>${pacienteActual.nombres} ${pacienteActual.apellidos}</strong> (${pacienteActual.expediente}) no tiene consultas médicas registradas aún.</p>
            </div>
        `;
        return;
    }

    container.innerHTML = consultas.map(c => {
        // Render de recetas emitidas en esa consulta
        let recetasHtml = '';
        if (c.recetas && c.recetas.length > 0) {
            recetasHtml = `
                <div style="margin-top: 16px; border-top: 1px dashed var(--border-color); padding-top: 14px;">
                    <div style="font-weight: 700; font-size: 13px; color: #1e40af; margin-bottom: 8px;">
                        💊 Receta Médica Emitida:
                    </div>
                    ${c.recetas.map(r => {
                        const estadoBadge = r.estado === 'Surtida'
                            ? '<span class="badge badge-success">Surtida en Farmacia</span>'
                            : '<span class="badge badge-caducar">Pendiente en Farmacia</span>';

                        const detallesTexto = (r.detalles || []).map(d =>
                            `<li style="margin-bottom: 4px;"><strong>${d.nombreMedicamento}</strong>: ${d.dosis} por ${d.dias} días (Cantidad: ${d.cantidadSolicitada})</li>`
                        ).join('');

                        return `
                            <div style="background: #f8fafc; border: 1px solid var(--border-color); border-radius: 8px; padding: 10px 14px; margin-bottom: 8px;">
                                <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px;">
                                    <span style="font-size: 12px; font-weight: 600;">Folio Receta #${r.id}</span>
                                    ${estadoBadge}
                                </div>
                                <ul style="font-size: 13px; color: var(--text-primary); margin-left: 18px;">
                                    ${detallesTexto || '<li>Sin detalle de medicamentos</li>'}
                                </ul>
                            </div>
                        `;
                    }).join('')}
                </div>
            `;
        }

        return `
            <div class="card" style="margin-bottom: 20px; border-left: 4px solid var(--accent); padding: 20px 24px;">
                <!-- Encabezado de la Consulta -->
                <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; flex-wrap: wrap; gap: 8px;">
                    <div>
                        <span style="font-weight: 700; font-size: 16px; color: var(--text-primary);">
                            Consulta Médica #${String(c.id).padStart(4, '0')}
                        </span>
                        <div style="font-size: 12px; color: var(--text-muted); margin-top: 2px;">
                            Atendido por: <strong>${c.nombreMedico || 'Dra. Elena Pérez'}</strong>
                        </div>
                    </div>
                    <div style="font-size: 13px; font-weight: 600; color: var(--accent);">
                        📅 ${formatearFechaHora(c.fecha)}
                    </div>
                </div>

                <!-- Signos Vitales Históricos -->
                <div style="display: flex; gap: 12px; flex-wrap: wrap; margin-bottom: 14px;">
                    <div style="background: #f1f5f9; padding: 6px 12px; border-radius: 6px; font-size: 12px;">
                        🌡️ Temp: <strong>${c.temperatura} °C</strong>
                    </div>
                    <div style="background: #f1f5f9; padding: 6px 12px; border-radius: 6px; font-size: 12px;">
                        💓 Presión: <strong>${c.presion} mmHg</strong>
                    </div>
                    <div style="background: #f1f5f9; padding: 6px 12px; border-radius: 6px; font-size: 12px;">
                        ⚖️ Peso: <strong>${c.peso} kg</strong>
                    </div>
                    <div style="background: #f1f5f9; padding: 6px 12px; border-radius: 6px; font-size: 12px;">
                        🫀 Pulso: <strong>${c.pulso} lpm</strong>
                    </div>
                </div>

                <!-- Diagnóstico y Tratamiento -->
                <div style="margin-bottom: 8px;">
                    <span style="font-size: 13px; color: var(--text-muted); font-weight: 600;">Diagnóstico:</span>
                    <div style="font-size: 15px; font-weight: 600; color: #166534; margin-top: 2px;">
                        ${c.diagnostico}
                    </div>
                </div>

                ${c.tratamiento ? `
                    <div style="margin-bottom: 8px;">
                        <span style="font-size: 13px; color: var(--text-muted); font-weight: 600;">Indicaciones / Tratamiento:</span>
                        <div style="font-size: 14px; color: var(--text-primary); margin-top: 2px;">
                            ${c.tratamiento}
                        </div>
                    </div>
                ` : ''}

                <!-- Recetas asociadas -->
                ${recetasHtml}
            </div>
        `;
    }).join('');
}

// =================================================================
// UTILIDADES COMPARTIDAS
// =================================================================

// Sistema de Notificaciones Toast con animación
function mostrarToast(mensaje, tipo = 'success') {
    const container = document.getElementById('toast-container');
    if (!container) return;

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

// Formatear fecha y hora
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

// Calcular edad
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
