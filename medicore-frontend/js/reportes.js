const API_URL = "http://localhost:7070/api";
let reporteActual = null;
let chartIngresos = null;
let chartCitas = null;
let chartTendencia = null;

document.addEventListener('DOMContentLoaded', () => {
    const usuarioSesion = JSON.parse(localStorage.getItem('usuarioSesion'));
    if (usuarioSesion && usuarioSesion.nombre) {
        const headerEl = document.getElementById('nombre-reporte-header');
        if (headerEl) headerEl.textContent = `${usuarioSesion.nombre} · ${usuarioSesion.rol}`;

        const btnAdmin = document.getElementById('nav-link-admin-rep');
        if (btnAdmin && window.MediCoreRBAC && window.MediCoreRBAC.normalizarRol(usuarioSesion.rol) === 'administrador') {
            btnAdmin.style.display = 'block';
        }
    } else {
        window.location.href = 'index.html';
        return;
    }

    establecerMesActual();
});

function establecerMesActual() {
    const hoy = new Date();
    const inicioMes = new Date(hoy.getFullYear(), hoy.getMonth(), 1);
    document.getElementById('rep-fecha-inicio').value = inicioMes.toISOString().split('T')[0];
    document.getElementById('rep-fecha-fin').value = hoy.toISOString().split('T')[0];
    generarReporteIngresos();
}

async function generarReporteIngresos(event) {
    if (event) event.preventDefault();

    const fechaInicio = document.getElementById('rep-fecha-inicio').value;
    const fechaFin = document.getElementById('rep-fecha-fin').value;

    // CA-14.1: Validar rango válido fechaInicio <= fechaFin
    if (!fechaInicio || !fechaFin) {
        mostrarToast("Selecciona fechaInicio y fechaFin válidas.", "error");
        return;
    }
    if (fechaInicio > fechaFin) {
        mostrarToast("La fecha de inicio no puede ser mayor a la fecha de fin.", "error");
        return;
    }

    const btn = document.getElementById('btn-consultar-reporte');
    if (btn) {
        btn.disabled = true;
        btn.textContent = 'Consultando...';
    }

    try {
        const res = await fetch(`${API_URL}/reportes/ingresos?fechaInicio=${encodeURIComponent(fechaInicio)}&fechaFin=${encodeURIComponent(fechaFin)}`);
        const text = await res.text();
        if (res.ok) {
            reporteActual = JSON.parse(text);
            renderReporte(reporteActual);
        } else {
            mostrarToast(text || "No fue posible generar el reporte.", "error");
        }
    } catch (err) {
        mostrarToast("Error de conexión al generar el reporte.", "error");
    } finally {
        if (btn) {
            btn.disabled = false;
            btn.textContent = 'Consultar Periodo';
        }
    }
}

function renderReporte(rep) {
    document.getElementById('kpi-citas-atendidas').textContent = rep.citasAtendidas || 0;
    document.getElementById('kpi-citas-canceladas').textContent = rep.citasCanceladas || 0;
    document.getElementById('kpi-citas-programadas').textContent = rep.citasProgramadas || 0;
    document.getElementById('kpi-total-consultas').textContent = rep.totalConsultas || 0;

    document.getElementById('kpi-ingresos-consultas').textContent = formatearMoneda(rep.ingresosConsultas || 0);
    document.getElementById('kpi-ingresos-medicamentos').textContent = formatearMoneda(rep.ingresosMedicamentos || 0);
    document.getElementById('kpi-total-ingresos').textContent = formatearMoneda(rep.totalIngresos || 0);
    document.getElementById('kpi-facturado-saldo').textContent =
        `${formatearMoneda(rep.totalFacturado || 0)} / ${formatearMoneda(rep.saldoPorCobrar || 0)}`;

    renderGraficasReporte(rep);

    const tbodyIng = document.getElementById('tabla-reporte-ingresos-body');
    const ingresos = rep.detalleIngresos || [];
    if (ingresos.length === 0) {
        tbodyIng.innerHTML = `<tr><td colspan="8" style="text-align: center; padding: 24px; color: var(--text-muted);">No hay cobros ni ventas registrados en este rango de fechas.</td></tr>`;
    } else {
        tbodyIng.innerHTML = ingresos.map(i => `
            <tr>
                <td style="font-weight: bold; color: var(--accent);">${i.referencia || '-'}</td>
                <td>${formatearFechaHora(i.fecha)}</td>
                <td>${i.paciente || '-'}</td>
                <td>${i.origen || '-'}</td>
                <td><span class="user-pill" style="font-size: 11px;">${i.metodo || '-'}</span></td>
                <td>${formatearMoneda(i.montoConsulta || 0)}</td>
                <td>${formatearMoneda(i.montoMedicamentos || 0)}</td>
                <td style="text-align: right; font-weight: bold; color: #059669;">${formatearMoneda(i.montoTotal || 0)}</td>
            </tr>
        `).join('');
    }

    const tbodyCit = document.getElementById('tabla-reporte-citas-body');
    const citas = rep.detalleCitas || [];
    if (citas.length === 0) {
        tbodyCit.innerHTML = `<tr><td colspan="7" style="text-align: center; padding: 24px; color: var(--text-muted);">No hay citas registradas en el rango seleccionado.</td></tr>`;
    } else {
        tbodyCit.innerHTML = citas.map(c => {
            let badge = '<span class="badge badge-parcial">Programada</span>';
            if (c.estado === 'Atendida') badge = '<span class="badge badge-normal">Atendida</span>';
            else if (c.estado === 'Cancelada') badge = '<span class="badge badge-danger">Cancelada</span>';

            return `
                <tr>
                    <td><strong>#${String(c.id).padStart(4, '0')}</strong></td>
                    <td>${c.fecha || '-'}</td>
                    <td>${c.hora || '-'}</td>
                    <td>${c.paciente || c.expediente || '-'}</td>
                    <td>${c.medico || '-'}</td>
                    <td>${c.motivo || '-'}</td>
                    <td>${badge}</td>
                </tr>
            `;
        }).join('');
    }
}

function renderGraficasReporte(rep) {
    if (typeof Chart === 'undefined') return;

    const ctxIng = document.getElementById('chart-ingresos-origen');
    if (ctxIng) {
        if (chartIngresos) chartIngresos.destroy();
        chartIngresos = new Chart(ctxIng, {
            type: 'doughnut',
            data: {
                labels: ['Consultas Médicas', 'Medicamentos'],
                datasets: [{
                    data: [Number(rep.ingresosConsultas || 0), Number(rep.ingresosMedicamentos || 0)],
                    backgroundColor: ['#0284c7', '#d97706'],
                    borderWidth: 2,
                    borderColor: '#ffffff'
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                cutout: '62%',
                plugins: { legend: { position: 'bottom' } }
            }
        });
    }

    const ctxCit = document.getElementById('chart-estado-citas');
    if (ctxCit) {
        if (chartCitas) chartCitas.destroy();
        chartCitas = new Chart(ctxCit, {
            type: 'bar',
            data: {
                labels: ['Atendidas', 'Programadas', 'Canceladas'],
                datasets: [{
                    label: 'Citas',
                    data: [rep.citasAtendidas || 0, rep.citasProgramadas || 0, rep.citasCanceladas || 0],
                    backgroundColor: ['#10b981', '#3b82f6', '#ef4444'],
                    borderRadius: 6
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { display: false } },
                scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
            }
        });
    }

    const porDia = {};
    (rep.detalleIngresos || []).forEach(item => {
        const dia = String(item.fecha || '').split(' ')[0] || 'Sin fecha';
        porDia[dia] = (porDia[dia] || 0) + Number(item.montoTotal || 0);
    });
    const labelsDias = Object.keys(porDia).sort();
    const valoresDias = labelsDias.map(d => porDia[d]);

    const ctxTen = document.getElementById('chart-tendencia-ingresos');
    if (ctxTen) {
        if (chartTendencia) chartTendencia.destroy();
        chartTendencia = new Chart(ctxTen, {
            type: 'line',
            data: {
                labels: labelsDias.length ? labelsDias : ['Sin datos'],
                datasets: [{
                    label: 'Ingresos ($)',
                    data: valoresDias.length ? valoresDias : [0],
                    borderColor: '#198777',
                    backgroundColor: 'rgba(25, 135, 119, 0.15)',
                    fill: true,
                    tension: 0.3
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { display: false } },
                scales: { y: { beginAtZero: true } }
            }
        });
    }
}

function exportarReporteCSV() {
    if (!reporteActual) {
        mostrarToast("Genera primero un reporte para exportar.", "warning");
        return;
    }

    const lineas = [
        ['Reporte MediCore', `${reporteActual.fechaInicio} a ${reporteActual.fechaFin}`],
        [],
        ['Indicador', 'Valor'],
        ['Citas Atendidas', reporteActual.citasAtendidas],
        ['Citas Canceladas', reporteActual.citasCanceladas],
        ['Citas Programadas', reporteActual.citasProgramadas],
        ['Consultas Realizadas', reporteActual.totalConsultas],
        ['Ingresos Consultas', Number(reporteActual.ingresosConsultas || 0).toFixed(2)],
        ['Ingresos Medicamentos', Number(reporteActual.ingresosMedicamentos || 0).toFixed(2)],
        ['Total Ingresos Cobrados', Number(reporteActual.totalIngresos || 0).toFixed(2)],
        [],
        ['Referencia', 'Fecha', 'Paciente', 'Origen', 'Metodo', 'Consultas', 'Medicamentos', 'Total']
    ];

    (reporteActual.detalleIngresos || []).forEach(i => {
        lineas.push([
            i.referencia || '',
            i.fecha || '',
            `"${(i.paciente || '').replace(/"/g, '""')}"`,
            `"${(i.origen || '').replace(/"/g, '""')}"`,
            i.metodo || '',
            Number(i.montoConsulta || 0).toFixed(2),
            Number(i.montoMedicamentos || 0).toFixed(2),
            Number(i.montoTotal || 0).toFixed(2)
        ]);
    });

    const csvContent = lineas.map(r => r.join(',')).join('\n');
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `reporte_medicore_${reporteActual.fechaInicio}_${reporteActual.fechaFin}.csv`;
    link.click();
    URL.revokeObjectURL(url);
    mostrarToast("Reporte exportado a CSV correctamente.", "success");
}

function formatearMoneda(monto) {
    return `$${Number(monto || 0).toLocaleString('es-MX', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

function formatearFechaHora(fechaStr) {
    if (!fechaStr) return '-';
    const partes = String(fechaStr).split(' ');
    if (partes.length >= 1) {
        const d = partes[0].split('-');
        const hora = partes.length > 1 ? partes[1].substring(0, 5) : '';
        if (d.length === 3) return `${d[2]}/${d[1]}/${d[0]} ${hora}`.trim();
    }
    return fechaStr;
}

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
    }, 4500);
}
window.mostrarToast = mostrarToast;

function cerrarSesion() {
    localStorage.removeItem('usuarioSesion');
    window.location.href = 'index.html';
}