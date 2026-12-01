/**
 * ============================================================================
 * SISTEMA DE AUTENTICACIÓN Y RBAC - EsSalud Red Asistencial Chiclayo
 * auth.js — Control de Sesiones, Roles, Permisos y Seguridad Anti-Fuerza Bruta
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
            verAgendas: true,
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

const LOCKOUT_CONFIG = {
    MAX_INTENTOS: 3,
    BLOQUEO_SEGUNDOS: 60,
    STORAGE_PREFIX: 'essalud_lockout_'
};

// ====================== CONTROL DE FUERZA BRUTA Y BLOQUEO ======================

/**
 * Consulta el estado actual de bloqueo e intentos fallidos de una cuenta.
 * Verifica la tabla usuarios en Supabase y el respaldo en localStorage.
 */
async function consultarEstadoBloqueo(correo) {
    const correoLimpio = (correo || '').trim().toLowerCase();
    if (!correoLimpio) return { intentos: 0, bloqueadoHasta: 0, estaBloqueado: false, segundosRestantes: 0 };

    let localState = null;
    try {
        const raw = localStorage.getItem(LOCKOUT_CONFIG.STORAGE_PREFIX + correoLimpio);
        if (raw) localState = JSON.parse(raw);
    } catch (e) {}

    let supaIntentos = 0;
    let supaBloqueadoHasta = 0;

    if (typeof supabaseClient !== 'undefined' && supabaseClient) {
        try {
            const { data, error } = await supabaseClient
                .from('usuarios')
                .select('id, intentos_fallidos, bloqueado_hasta')
                .eq('correo', correoLimpio)
                .maybeSingle();

            if (!error && data) {
                supaIntentos = data.intentos_fallidos || 0;
                if (data.bloqueado_hasta) {
                    let supaStr = String(data.bloqueado_hasta).trim();
                    // Si viene en formato ISO sin 'Z' ni offset, interpretarlo como UTC para evitar desfase de 5 horas (UTC-5 Perú)
                    if (!supaStr.endsWith('Z') && !supaStr.includes('+') && !supaStr.includes('-')) {
                        supaStr += 'Z';
                    }
                    supaBloqueadoHasta = new Date(supaStr).getTime();
                }
            }
        } catch (e) {
            console.warn('Consulta estado bloqueo Supabase:', e);
        }
    }

    const localBloqueadoHasta = (localState && localState.bloqueadoHasta) || 0;
    const localIntentos = (localState && localState.intentos) || 0;

    const maxBloqueado = Math.max(supaBloqueadoHasta, localBloqueadoHasta);
    const maxIntentos = Math.max(supaIntentos, localIntentos);
    const ahora = Date.now();
    const estaBloqueado = maxBloqueado > ahora;
    let segundosRestantes = estaBloqueado ? Math.ceil((maxBloqueado - ahora) / 1000) : 0;

    // Regla estricta: La ventana de demostración es exactamente de 60 segundos.
    // Si por desfase horario o zona horaria supera los 60s, acotar al límite máximo de 60s.
    if (segundosRestantes > LOCKOUT_CONFIG.BLOQUEO_SEGUNDOS) {
        segundosRestantes = LOCKOUT_CONFIG.BLOQUEO_SEGUNDOS;
    }

    // Si el tiempo de bloqueo ya expiró, resetear el estado automáticamente
    if (!estaBloqueado && (maxBloqueado > 0 || (maxIntentos >= LOCKOUT_CONFIG.MAX_INTENTOS))) {
        resetearIntentosFallidos(correoLimpio);
        return { intentos: 0, bloqueadoHasta: 0, estaBloqueado: false, segundosRestantes: 0 };
    }

    return {
        intentos: estaBloqueado ? LOCKOUT_CONFIG.MAX_INTENTOS : maxIntentos,
        bloqueadoHasta: maxBloqueado,
        estaBloqueado,
        segundosRestantes
    };
}

/**
 * Registra un intento fallido de autenticación.
 * Al 3er intento fallido bloquea la cuenta por 60 segundos.
 */
async function registrarIntentoFallido(correo) {
    const correoLimpio = (correo || '').trim().toLowerCase();
    const estadoActual = await consultarEstadoBloqueo(correoLimpio);
    const nuevosIntentos = (estadoActual.intentos || 0) + 1;
    const ahora = Date.now();
    let bloqueadoHasta = 0;
    let bloqueado = false;

    if (nuevosIntentos >= LOCKOUT_CONFIG.MAX_INTENTOS) {
        bloqueado = true;
        bloqueadoHasta = ahora + LOCKOUT_CONFIG.BLOQUEO_SEGUNDOS * 1000;
    }

    // 1. Respaldo en localStorage
    try {
        localStorage.setItem(LOCKOUT_CONFIG.STORAGE_PREFIX + correoLimpio, JSON.stringify({
            intentos: nuevosIntentos,
            bloqueadoHasta: bloqueadoHasta
        }));
    } catch (e) {}

    // 2. Persistencia en Supabase
    if (typeof supabaseClient !== 'undefined' && supabaseClient) {
        try {
            await supabaseClient
                .from('usuarios')
                .update({
                    intentos_fallidos: nuevosIntentos,
                    bloqueado_hasta: bloqueadoHasta ? new Date(bloqueadoHasta).toISOString() : null
                })
                .eq('correo', correoLimpio);
        } catch (e) {
            console.warn('Error registrando intento fallido en Supabase:', e);
        }
    }

    return {
        intentos: nuevosIntentos,
        bloqueado,
        bloqueadoHasta,
        segundosRestantes: bloqueado ? LOCKOUT_CONFIG.BLOQUEO_SEGUNDOS : 0
    };
}

/**
 * Resetea el contador de intentos fallidos a 0 y elimina cualquier bloqueo.
 */
async function resetearIntentosFallidos(correo) {
    const correoLimpio = (correo || '').trim().toLowerCase();
    try {
        localStorage.removeItem(LOCKOUT_CONFIG.STORAGE_PREFIX + correoLimpio);
    } catch (e) {}

    if (typeof supabaseClient !== 'undefined' && supabaseClient) {
        try {
            await supabaseClient
                .from('usuarios')
                .update({
                    intentos_fallidos: 0,
                    bloqueado_hasta: null
                })
                .eq('correo', correoLimpio);
        } catch (e) {
            console.warn('Error reseteando intentos en Supabase:', e);
        }
    }
}

/**
 * Restablece la contraseña de una cuenta institucional (@essalud.gob.pe)
 * y elimina de inmediato cualquier bloqueo activo e intentos fallidos.
 */
async function restablecerPasswordYDesbloquear(correo, nuevaPassword) {
    const correoLimpio = (correo || '').trim().toLowerCase();
    const passLimpio = (nuevaPassword || '').trim();

    if (!correoLimpio.endsWith('@essalud.gob.pe')) {
        return {
            exito: false,
            mensaje: 'El correo debe ser institucional y terminar en @essalud.gob.pe.'
        };
    }

    if (!passLimpio || passLimpio.length < 6) {
        return {
            exito: false,
            mensaje: 'La nueva contraseña debe tener al menos 6 caracteres.'
        };
    }

    let encontradoEnSupabase = false;

    // 1. Verificar y actualizar en Supabase
    if (typeof supabaseClient !== 'undefined' && supabaseClient) {
        try {
            const { data, error } = await supabaseClient
                .from('usuarios')
                .select('id, correo, nombre')
                .eq('correo', correoLimpio)
                .maybeSingle();

            if (!error && data) {
                encontradoEnSupabase = true;
                const { error: updateError } = await supabaseClient
                    .from('usuarios')
                    .update({
                        password_hash: passLimpio,
                        intentos_fallidos: 0,
                        bloqueado_hasta: null
                    })
                    .eq('correo', correoLimpio);

                if (updateError) {
                    console.error('Error al actualizar en Supabase:', updateError);
                    return { exito: false, mensaje: 'Error al actualizar la contraseña en Supabase: ' + updateError.message };
                }
            }
        } catch (err) {
            console.warn('Fallo al consultar Supabase en recuperación:', err);
        }
    }

    // 2. Actualizar también en memoria para cuentas demo
    const demoUser = AUTH_CONFIG.USUARIOS.find(u => u.correo === correoLimpio);
    if (demoUser) {
        demoUser.password = passLimpio;
    }

    // 3. Limpiar cualquier bloqueo en localStorage
    try {
        localStorage.removeItem(LOCKOUT_CONFIG.STORAGE_PREFIX + correoLimpio);
    } catch (e) {}

    if (encontradoEnSupabase || demoUser) {
        return {
            exito: true,
            mensaje: 'Contraseña restablecida exitosamente y bloqueo de seguridad eliminado.'
        };
    }

    return {
        exito: false,
        mensaje: 'No se encontró ninguna cuenta registrada con el correo institucional ingresado.'
    };
}

// ====================== AUTENTICACIÓN ======================

/**
 * Autentica al usuario contra Supabase y/o usuarios demo.
 * Aplica control de fuerza bruta y conteo de intentos fallidos.
 */
async function autenticarUsuario(correo, password, rolSeleccionado) {
    const correoLimpio = (correo || '').trim().toLowerCase();
    const passLimpio = (password || '').trim();

    // 1. Validar si la cuenta está actualmente bloqueada
    const estadoBloqueo = await consultarEstadoBloqueo(correoLimpio);
    if (estadoBloqueo.estaBloqueado) {
        return {
            exito: false,
            bloqueado: true,
            intentos: LOCKOUT_CONFIG.MAX_INTENTOS,
            segundosRestantes: estadoBloqueo.segundosRestantes,
            mensaje: 'Cuenta bloqueada temporalmente por seguridad.'
        };
    }

    let usuarioEncontrado = null;

    // 2. Intentar autenticar contra Supabase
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
                const rolMap = { 1: 'ADMISION', 2: 'MEDICO', 3: 'ADMIN', 20: 'ADMISION' };
                const rol = rolMap[data.rol_id] || rolSeleccionado || 'ADMISION';
                usuarioEncontrado = { ...data, rol };
            }
        } catch (err) {
            console.warn('Supabase auth fallback a demo:', err);
        }
    }

    // 3. Fallback a usuarios demo
    if (!usuarioEncontrado) {
        const userDemo = AUTH_CONFIG.USUARIOS.find(u =>
            u.correo === correoLimpio && u.password === passLimpio
        );
        if (userDemo) {
            usuarioEncontrado = { ...userDemo };
        }
    }

    // 4. Si el login es exitoso -> resetear contador de intentos a 0
    if (usuarioEncontrado) {
        await resetearIntentosFallidos(correoLimpio);
        return { exito: true, usuario: usuarioEncontrado };
    }

    // 5. Si el login falló -> registrar intento fallido
    const resIntento = await registrarIntentoFallido(correoLimpio);

    if (resIntento.bloqueado) {
        return {
            exito: false,
            bloqueado: true,
            intentos: resIntento.intentos,
            segundosRestantes: resIntento.segundosRestantes,
            mensaje: 'Cuenta bloqueada temporalmente por seguridad.'
        };
    }

    return {
        exito: false,
        bloqueado: false,
        intentos: resIntento.intentos,
        mensaje: `Credenciales incorrectas (Intento ${resIntento.intentos} de 3)`
    };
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
        const raw = sessionStorage.getItem(AUTH_CONFIG.SESSION_KEY);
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
    aplicarRestriccionesSidebar,
    consultarEstadoBloqueo,
    registrarIntentoFallido,
    resetearIntentosFallidos,
    restablecerPasswordYDesbloquear,
    LOCKOUT_CONFIG
};

window.cerrarSesion = cerrarSesion;
window.obtenerSesion = obtenerSesion;
window.tienePermiso = tienePermiso;
