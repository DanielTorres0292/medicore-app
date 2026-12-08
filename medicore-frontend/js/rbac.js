/**
 * Control de Acceso Basado en Roles (RBAC) - Frontend MediCore
 * Garantiza visibilidad de módulos autorizados por perfil, bloqueo de acceso
 * directo por URL (CA-10.1, CA-10.2) e inyección automática de headers de rol.
 */
(function () {
    const PERMISOS_PAGINAS = {
        'recepcion.html': ['Recepción', 'Administrador'],
        'medico.html': ['Médico', 'Administrador'],
        'farmacia.html': ['Farmacia', 'Administrador'],
        'facturacion.html': ['Facturación', 'Administrador'],
        'reportes.html': ['Facturación', 'Administrador'],
        'admin.html': ['Administrador']
    };

    const HOME_POR_ROL = {
        'recepcion': 'recepcion.html',
        'medico': 'medico.html',
        'farmacia': 'farmacia.html',
        'facturacion': 'facturacion.html',
        'administrador': 'admin.html'
    };

    function normalizarRol(rol) {
        return (rol || '')
            .toString()
            .normalize('NFD')
            .replace(/[\u0300-\u036f]/g, '')
            .toLowerCase()
            .trim();
    }

    function obtenerPaginaActual() {
        const path = window.location.pathname || '';
        const partes = path.split('/');
        return (partes[partes.length - 1] || 'index.html').toLowerCase();
    }

    function obtenerSesion() {
        try {
            return JSON.parse(localStorage.getItem('usuarioSesion'));
        } catch (e) {
            return null;
        }
    }

    function verificarAccesoPagina() {
        const pagina = obtenerPaginaActual();
        if (!pagina || pagina === 'index.html') return true;

        const sesion = obtenerSesion();
        if (!sesion || !sesion.rol) {
            window.location.href = 'index.html';
            return false;
        }

        const permitidos = PERMISOS_PAGINAS[pagina];
        if (!permitidos) return true;

        const rolActualNorm = normalizarRol(sesion.rol);
        const tieneAcceso = permitidos.some(r => normalizarRol(r) === rolActualNorm);

        if (!tieneAcceso) {
            const destino = HOME_POR_ROL[rolActualNorm] || 'index.html';
            sessionStorage.setItem('rbacMensajeDenegado',
                `Acceso denegado (403): El rol '${sesion.rol}' no tiene permisos para ingresar a '${pagina}'.`);
            window.location.href = destino;
            return false;
        }
        return true;
    }

    // Interceptar window.fetch para enviar automáticamente headers de autenticación RBAC al backend
    const fetchOriginal = window.fetch.bind(window);
    window.fetch = function (input, init) {
        const url = typeof input === 'string' ? input : (input && input.url ? input.url : '');
        const sesion = obtenerSesion();

        if (url.includes('/api/') && !url.endsWith('/api/login') && sesion && sesion.rol) {
            const opciones = init ? { ...init } : {};
            const headers = new Headers(opciones.headers || {});
            if (!headers.has('X-User-Role')) {
                headers.set('X-User-Role', encodeURIComponent(sesion.rol));
            }
            if (!headers.has('X-User-Name') && sesion.nombre) {
                headers.set('X-User-Name', encodeURIComponent(sesion.nombre));
            }
            if (!headers.has('X-User-Id') && sesion.id) {
                headers.set('X-User-Id', String(sesion.id));
            }
            opciones.headers = headers;
            return fetchOriginal(input, opciones).then(res => {
                if (res.status === 403 && typeof window.mostrarToast === 'function') {
                    window.mostrarToast('Acceso denegado (403 Forbidden): Su rol no tiene permisos para esta acción.', 'error');
                }
                return res;
            });
        }
        return fetchOriginal(input, init);
    };

    // Validar acceso inmediato antes de renderizar la vista
    verificarAccesoPagina();

    // Al cargar el DOM, mostrar cualquier alerta de redirección RBAC previa y adaptar menú si aplica
    document.addEventListener('DOMContentLoaded', () => {
        const msgDenegado = sessionStorage.getItem('rbacMensajeDenegado');
        if (msgDenegado) {
            sessionStorage.removeItem('rbacMensajeDenegado');
            if (typeof window.mostrarToast === 'function') {
                setTimeout(() => window.mostrarToast(msgDenegado, 'error'), 150);
            }
        }
    });

    window.MediCoreRBAC = {
        obtenerSesion,
        normalizarRol,
        verificarAccesoPagina,
        HOME_POR_ROL
    };
})();
