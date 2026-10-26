/**
 * ============================================================================
 * SISTEMA DE AUTENTICACIÓN Y RBAC - EsSalud Red Asistencial Chiclayo
 * auth.js — Control de Sesiones, Roles y Permisos
 * ============================================================================
 */

const AUTH_CONFIG = {
    SESSION_KEY: 'essalud_session',
    ROLES: {
        ADMIN: 'ADMIN',
        ADMISION: 'ADMISION',
        MEDICO: 'MEDICO'
    },
    USUARIOS: [
        {
            correo: 'admin@essalud.gob.pe',
            password: 'admin123',
            rol: 'ADMIN',
            nombre: 'Administrador General',
            apellidos: 'EsSalud',
            id: 'admin-001'
        },
        {
            correo: 'admision@essalud.gob.pe',
            password: 'admision123',
            rol: 'ADMISION',
            nombre: 'Personal de Admisión',
            apellidos: 'Ventanilla',
            id: 'admision-001'
        },
        {
            correo: 'medico@essalud.gob.pe',
            password: 'medico123',
            rol: 'MEDICO',
            nombre: 'Dr. Médico Especialista',
            apellidos: 'Consultorio',
            id: 'medico-001'
        }
    ],
    PERMISOS: {
        ADMIN: {
            verDashboard: true,
            verAdmision: true,
            verAgendas: true,
            verConsulta: true,
            verMedicos: true,
            exportar: true,
            eliminar: true,
            configurar: true
        },
        ADMISION: {
            verDashboard: true,
            verAdmision: true,
            verAgendas: false,
            verConsulta: false,
            verMedicos: false,
            exportar: true,
            eliminar: false,
            configurar: false
        },
        MEDICO: {
            verDashboard: false,
            verAdmision: false,
            verAgendas: false,
            verConsulta: true,
            verMedicos: false,
            exportar: true,
            eliminar: false,
            configurar: false
        }
    }
};

// ====================== AUTENTICACIÓN ======================

/**
 * Autentica al usuario contra los usuarios demo y (si hay Supabase) contra la BD.
 */
async function autenticarUsuario(correo, password, rolSeleccionado) {
    const correoLimpio = (correo || '').trim().toLowerCase();
    const passLimpio = (password || '').trim();

    // 1. Intentar contra Supabase primero
    if (typeof supabaseClient !== 'undefined' && supabaseClient) {
        try {
            const { data, error } = await supabaseClient
                .from('usuarios')
                .select('id, nombre, apellidos, correo, rol_id, estado_activo')
                .eq('correo', correoLimpio)
                .eq('password_hash', passLimpio)
                .eq('estado_activo', true)
                .maybeSingle();

            if (!error && data) {
                const rolMap = { 1: 'ADMISION', 2: 'MEDICO', 3: 'ADMIN' };
                const rol = rolMap[data.rol_id] || rolSeleccionado || 'ADMISION';
                return { exito: true, usuario: { ...data, rol } };
            }
        } catch (err) {
            console.warn('Supabase auth fallback a demo:', err);
        }
    }

    // 2. Fallback a usuarios demo
    const userDemo = AUTH_CONFIG.USUARIOS.find(u =>
        u.correo === correoLimpio && u.password === passLimpio
    );

    if (userDemo) {
        return { exito: true, usuario: { ...userDemo } };
    }

    return { exito: false, mensaje: 'Credenciales incorrectas. Verifique su correo y contraseña.' };
}

/**
 * Guarda la sesión en sessionStorage y localStorage.
 */
function guardarSesion(usuario) {
    const sesion = {
        id: usuario.id,
        nombre: usuario.nombre,
        apellidos: usuario.apellidos,
        correo: usuario.correo,
        rol: usuario.rol,
        timestamp: Date.now()
    };
    try {
        sessionStorage.setItem(AUTH_CONFIG.SESSION_KEY, JSON.stringify(sesion));
        localStorage.setItem(AUTH_CONFIG.SESSION_KEY, JSON.stringify(sesion));
    } catch (e) {
        console.warn('Error guardando sesión:', e);
    }
    return sesion;
}

/**
 * Obtiene la sesión activa del storage.
 */
function obtenerSesion() {
    try {
        const raw = sessionStorage.getItem(AUTH_CONFIG.SESSION_KEY) ||
                    localStorage.getItem(AUTH_CONFIG.SESSION_KEY);
        if (!raw) return null;
        const sesion = JSON.parse(raw);
        // Sesión válida por 8 horas
        if (Date.now() - sesion.timestamp > 8 * 60 * 60 * 1000) {
            cerrarSesion();
            return null;
        }
        return sesion;
    } catch (e) {
        return null;
    }
}

/**
 * Cierra la sesión y redirige al login.
 */
function cerrarSesion() {
    try {
        sessionStorage.removeItem(AUTH_CONFIG.SESSION_KEY);
        localStorage.removeItem(AUTH_CONFIG.SESSION_KEY);
    } catch (e) {}
    // Calcular ruta de login según ubicación actual
    const path = window.location.pathname;
    if (path.includes('/views/admin/')) {
        window.location.href = 'login.html';
    } else if (path.includes('/views/')) {
        window.location.href = '../admin/login.html';
    } else {
        window.location.href = 'views/admin/login.html';
    }
}

/**
 * Verifica si el usuario tiene permiso para la acción indicada.
 */
function tienePermiso(accion) {
    const sesion = obtenerSesion();
    if (!sesion) return false;
    const permisos = AUTH_CONFIG.PERMISOS[sesion.rol] || {};
    return permisos[accion] === true;
}

// ====================== PROTECCIÓN DE VISTAS ======================

/**
 * Protege una vista de admin. Si no hay sesión activa, redirige al login.
 * Si el usuario no tiene permiso, redirige a su vista principal.
 */
function protegerVista(permisoRequerido) {
    const sesion = obtenerSesion();
    if (!sesion) {
        cerrarSesion();
        return null;
    }
    if (permisoRequerido && !tienePermiso(permisoRequerido)) {
        redirigirSegunRol(sesion.rol);
        return null;
    }
    return sesion;
}

/**
 * Redirige al usuario a su pantalla principal según su rol.
 */
function redirigirSegunRol(rol) {
    switch (rol) {
        case 'ADMIN':
            window.location.href = 'dashboard.html';
            break;
        case 'ADMISION':
            window.location.href = 'admision.html';
            break;
        case 'MEDICO':
            window.location.href = 'consulta-medica.html';
            break;
        default:
            window.location.href = 'login.html';
    }
}

// ====================== NAVBAR DE USUARIO ======================

/**
 * Renderiza el badge de usuario y rol en el navbar de vistas admin.
 * Llama a esta función en el DOMContentLoaded de cada vista admin.
 */
function renderizarNavbarUsuario() {
    const sesion = obtenerSesion();
    if (!sesion) return;

    const rolesDisplay = {
        ADMIN: { label: 'Administrador', color: '#005BAA', icon: 'fa-user-shield' },
        ADMISION: { label: 'Admisión', color: '#008CD2', icon: 'fa-id-card-alt' },
        MEDICO: { label: 'Médico', color: '#10b981', icon: 'fa-stethoscope' }
    };
    const rd = rolesDisplay[sesion.rol] || rolesDisplay.ADMIN;

    // Crear el HTML del navbar de usuario
    const html = `
        <li class="nav-item d-flex align-items-center mr-2" id="navbar-usuario-info">
            <span class="badge px-3 py-2 font-weight-bold mr-2" style="background-color:${rd.color}; font-size:0.82rem;">
                <i class="fas ${rd.icon} mr-1"></i>${rd.label}
            </span>
            <span class="text-dark font-weight-bold small" style="max-width:160px; overflow:hidden; white-space:nowrap; text-overflow:ellipsis;">
                ${sesion.nombre || 'Usuario'}
            </span>
        </li>
        <li class="nav-item mr-2" id="navbar-cerrar-sesion">
            <button onclick="cerrarSesion()" class="btn btn-xs btn-outline-danger px-3 py-1 font-weight-bold">
                <i class="fas fa-sign-out-alt mr-1"></i>Cerrar Sesión
            </button>
        </li>
    `;

    // Inyectar antes del último li del navbar derecho
    const navbarRight = document.querySelector('.navbar-nav.ml-auto');
    if (navbarRight) {
        // Eliminar botón "Salir" existente si lo hay
        const salirBtn = navbarRight.querySelector('a[href="login.html"], a[href*="login"]');
        if (salirBtn) {
            const salirLi = salirBtn.closest('li');
            if (salirLi) salirLi.remove();
        }
        navbarRight.insertAdjacentHTML('afterbegin', html);
    }

    // Actualizar panel de usuario del sidebar
    const userPanelNombre = document.querySelector('.user-panel .info a');
    const userPanelBadge = document.querySelector('.user-panel .info span.badge');
    if (userPanelNombre) userPanelNombre.textContent = sesion.nombre || 'Usuario';
    if (userPanelBadge) {
        userPanelBadge.textContent = rd.label;
        userPanelBadge.style.backgroundColor = rd.color;
    }

    // Aplicar restricciones de sidebar según rol
    aplicarRestriccionesSidebar(sesion.rol);
}

/**
 * Aplica restricciones al sidebar según el rol del usuario.
 */
function aplicarRestriccionesSidebar(rol) {
    const permisos = AUTH_CONFIG.PERMISOS[rol] || {};

    // Mapa de enlaces de sidebar a permisos
    const restricciones = [
        { href: 'agendas.html', permiso: 'verAgendas' },
        { href: 'admision.html', permiso: 'verAdmision' },
        { href: 'consulta-medica.html', permiso: 'verConsulta' },
        { href: 'dashboard.html', permiso: 'verDashboard' },
        { href: 'medicos.html', permiso: 'verMedicos' }
    ];

    restricciones.forEach(({ href, permiso }) => {
        if (!permisos[permiso]) {
            const link = document.querySelector(`.nav-sidebar a[href="${href}"]`);
            if (link) {
                const li = link.closest('li');
                if (li) li.style.display = 'none';
            }
        }
    });

    // Ocultar botones de eliminar si no tiene permiso
    if (!permisos.eliminar) {
        document.querySelectorAll('.btn-eliminar, [data-accion="eliminar"]').forEach(btn => {
            btn.style.display = 'none';
        });
    }
}

// ====================== EXPORTAR GLOBALMENTE ======================
window.Auth = {
    autenticarUsuario,
    guardarSesion,
    obtenerSesion,
    cerrarSesion,
    tienePermiso,
    protegerVista,
    redirigirSegunRol,
    renderizarNavbarUsuario,
    aplicarRestriccionesSidebar
};

window.cerrarSesion = cerrarSesion;
window.obtenerSesion = obtenerSesion;
window.tienePermiso = tienePermiso;
