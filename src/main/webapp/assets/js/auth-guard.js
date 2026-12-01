/**
 * ============================================================================
 * SISTEMA DE SEGURIDAD INSTITUCIONAL - ESSALUD RED LAMBAYEQUE
 * auth-guard.js — Guardián de Rutas y Control de Roles (Anti-Bypass por URL)
 * ============================================================================
 * 
 * Reglas de Acceso Estricto:
 * 1. Control de Autenticación: Si no existe sesión activa en sessionStorage,
 *    se expulsa y redirige inmediatamente al login.html.
 * 2. Control de Roles (RBAC):
 *    - Administrativo / ADMIN: Acceso total e irrestricto a todas las rutas.
 *    - Médico: Exclusivo para 'consulta-medica.html'. Bloqueado de 'admision.html',
 *      'agendas.html', 'dashboard.html' y 'medicos.html'.
 *    - Admisión: Permitido 'admision.html', 'dashboard.html', 'agendas.html'.
 *      Bloqueado estrictamente de 'consulta-medica.html'.
 */

(function () {
    'use strict';

    const SESSION_KEY = 'essalud_session';
    const GUARD_ALERT_KEY = 'essalud_guard_alert';

    function normalizarRol(rol) {
        if (!rol) return '';
        const r = String(rol).toUpperCase().trim();
        if (r.includes('ADMIN')) return 'ADMIN';
        if (r.includes('MEDIC') || r.includes('MÉDIC')) return 'MEDICO';
        if (r.includes('ADMIS') || r.includes('ADMISIÓN')) return 'ADMISION';
        return r;
    }

    function obtenerPaginaActual() {
        const path = (window.location.pathname || '').toLowerCase();
        if (path.includes('login')) return 'login.html';
        if (path.includes('consulta-medica')) return 'consulta-medica.html';
        if (path.includes('admision')) return 'admision.html';
        if (path.includes('agendas')) return 'agendas.html';
        if (path.includes('medicos')) return 'medicos.html';
        if (path.includes('dashboard')) return 'dashboard.html';
        const nombreArchivo = path.substring(path.lastIndexOf('/') + 1);
        return nombreArchivo || 'dashboard.html';
    }

    function obtenerSesionActiva() {
        try {
            // Requisito 3: Validación estricta sobre sessionStorage
            const raw = sessionStorage.getItem(SESSION_KEY);
            if (!raw) return null;
            const sesion = JSON.parse(raw);
            // Comprobar expiración (8 horas)
            if (Date.now() - (sesion.timestamp || 0) > 8 * 60 * 60 * 1000) {
                sessionStorage.removeItem(SESSION_KEY);
                return null;
            }
            return sesion;
        } catch (e) {
            sessionStorage.removeItem(SESSION_KEY);
            return null;
        }
    }

    function ejecutarGuardia() {
        const pagina = obtenerPaginaActual();

        // No aplicar guardia en el propio login para evitar bucles
        if (pagina === 'login.html') {
            return;
        }

        const sesion = obtenerSesionActiva();

        // 1. Si no existe sesión activa en sessionStorage, redirigir automáticamente a login.html
        if (!sesion || !sesion.rol) {
            console.warn('🛡️ [AuthGuard] Acceso no autenticado interceptado en:', pagina);
            try {
                sessionStorage.removeItem(SESSION_KEY);
                localStorage.removeItem(SESSION_KEY);
            } catch (e) {}
            window.location.replace('login.html');
            return;
        }

        const rolNormalizado = normalizarRol(sesion.rol);
        let rutaPermitida = true;
        let destinoRedireccion = '';
        let motivoBloqueo = '';

        // 2. Validar permisos por rol (Anti-Bypass por URL)
        if (rolNormalizado === 'ADMIN') {
            // Solo Administrativo / Admin tiene acceso libre a todas las rutas
            rutaPermitida = true;
        } else if (rolNormalizado === 'MEDICO') {
            // Impedir que rol Médico entre por URL directa a admision.html o agendas.html (o dashboard)
            if (pagina === 'admision.html' || pagina === 'agendas.html' || pagina === 'dashboard.html' || pagina === 'medicos.html') {
                rutaPermitida = false;
                destinoRedireccion = 'consulta-medica.html';
                motivoBloqueo = `Acceso Denegado por Política RBAC: El rol Médico no tiene permisos para acceder a '${pagina}'. Se ha redirigido a la Estación de Consulta Médica.`;
            }
        } else if (rolNormalizado === 'ADMISION') {
            // Impedir que rol Admisión entre por URL directa a consulta-medica.html
            if (pagina === 'consulta-medica.html') {
                rutaPermitida = false;
                destinoRedireccion = 'admision.html';
                motivoBloqueo = `Acceso Denegado por Política RBAC: El rol Admisión no tiene permisos para ingresar a Consulta Médica. Se ha redirigido a Admisión.`;
            }
        } else {
            // Rol desconocido: redirigir a login
            rutaPermitida = false;
            destinoRedireccion = 'login.html';
            motivoBloqueo = 'Rol no reconocido o sin privilegios asignados.';
        }

        // Si se detectó bypass no autorizado, interceptar y redirigir (evitando auto-redirección recursiva)
        if (!rutaPermitida && destinoRedireccion && destinoRedireccion !== pagina) {
            console.warn(`🛡️ [AuthGuard - Anti-Bypass] Acceso denegado para rol '${rolNormalizado}' a la ruta '${pagina}'. Redirigiendo a '${destinoRedireccion}'...`);
            sessionStorage.setItem(GUARD_ALERT_KEY, JSON.stringify({
                titulo: 'Acceso Restringido (Anti-Bypass)',
                mensaje: motivoBloqueo
            }));
            window.location.replace(destinoRedireccion);
        }
    }

    // Ejecutar guardia de inmediato (previene destellos de UI o bypass antes de render)
    ejecutarGuardia();

    // Mostrar alerta SweetAlert2 si la página fue cargada tras un desvío de guardia
    document.addEventListener('DOMContentLoaded', function () {
        try {
            const rawAlert = sessionStorage.getItem(GUARD_ALERT_KEY);
            if (rawAlert) {
                sessionStorage.removeItem(GUARD_ALERT_KEY);
                const alertData = JSON.parse(rawAlert);
                if (typeof Swal !== 'undefined') {
                    Swal.fire({
                        icon: 'warning',
                        title: alertData.titulo || 'Acceso Denegado',
                        text: alertData.mensaje,
                        confirmButtonColor: '#005BAA',
                        confirmButtonText: 'Entendido'
                    });
                } else {
                    alert(alertData.mensaje);
                }
            }
        } catch (e) {}
    });

    // Exponer API global
    window.AuthGuard = {
        obtenerSesion: obtenerSesionActiva,
        obtenerPaginaActual,
        normalizarRol,
        ejecutarGuardia
    };

})();
