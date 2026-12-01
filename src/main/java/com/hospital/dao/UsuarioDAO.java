package com.hospital.dao;

import com.hospital.modelo.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Data Access Object para la entidad Usuario, Autenticación y Seguridad Institucional.
 * Opera contra el esquema de Supabase PostgreSQL ('usuarios', 'roles').
 * Incluye mitigación contra ataques de fuerza bruta, bloqueo temporal y bitácora con Logback.
 */
public class UsuarioDAO {

    private static final Logger logger = LoggerFactory.getLogger(UsuarioDAO.class);

    public static final int LIMITE_INTENTOS_FALLIDOS = 3;
    public static final int SEGUNDOS_BLOQUEO = 60;

    /**
     * Autentica a un usuario institucional verificando su correo y contraseña.
     * Si la cuenta está temporalmente bloqueada o supera los 3 intentos fallidos, se registra
     * una advertencia de seguridad con Logback (logger.warn).
     */
    public Usuario autenticar(Connection conn, String correo, String password) throws SQLException {
        if (correo == null || password == null) {
            return null;
        }

        String correoLimpio = correo.trim().toLowerCase();

        // 1. Verificar si la cuenta se encuentra actualmente bloqueada por fuerza bruta
        if (estaBloqueado(conn, correoLimpio)) {
            logger.warn("ACCESO DENEGADO [CUENTA BLOQUEADA]: Intento de autenticación en la cuenta institucional '{}' temporalmente bloqueada por superar {} intentos fallidos.",
                    correoLimpio, LIMITE_INTENTOS_FALLIDOS);
            return null;
        }

        String sql = "SELECT u.id, u.rol_id, (u.nombre || ' ' || u.apellidos) AS nombre_completo, " +
                     "       u.correo, u.telefono, u.estado_activo, u.fecha_registro, " +
                     "       u.intentos_fallidos, u.bloqueado_hasta, " +
                     "       r.nombre AS rol_nombre " +
                     "FROM usuarios u " +
                     "JOIN roles r ON u.rol_id = r.id " +
                     "WHERE LOWER(u.correo) = ? AND u.password_hash = ? AND u.estado_activo = TRUE";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, correoLimpio);
            ps.setString(2, password.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Usuario usuario = new Usuario();
                    String idStr = rs.getString("id");
                    if (idStr != null) {
                        usuario.setId(UUID.fromString(idStr));
                    }
                    usuario.setIdRol(rs.getInt("rol_id"));
                    usuario.setNombreCompleto(rs.getString("nombre_completo"));
                    usuario.setCorreo(rs.getString("correo"));
                    usuario.setTelefono(rs.getString("telefono"));
                    usuario.setActivo(rs.getBoolean("estado_activo"));
                    
                    Timestamp ts = rs.getTimestamp("fecha_registro");
                    if (ts != null) {
                        usuario.setFechaRegistro(ts.toLocalDateTime());
                    }
                    usuario.setRolNombre(rs.getString("rol_nombre"));
                    usuario.setIntentosFallidos(0);

                    // Login exitoso: Resetear contador de intentos fallidos en BD
                    resetearIntentosFallidos(conn, correoLimpio);
                    logger.info("Autenticación exitosa para el usuario '{}' con rol '{}'. Contador de intentos restablecido a 0.",
                            correoLimpio, usuario.getRolNombre());

                    return usuario;
                }
            }
        }

        // Credenciales incorrectas: Si el correo existe en la base de datos, registrar intento fallido
        if (existeCorreo(conn, correoLimpio)) {
            registrarIntentoFallido(conn, correoLimpio);
        } else {
            logger.info("Intento de acceso con correo no registrado: '{}'.", correoLimpio);
        }

        return null;
    }

    /**
     * Registra un intento fallido de autenticación.
     * Si supera los 3 intentos, bloquea la cuenta por 60 segundos y emite advertencia con Logback.
     */
    public int registrarIntentoFallido(Connection conn, String correo) throws SQLException {
        String correoLimpio = correo.trim().toLowerCase();
        int intentosActuales = obtenerIntentosFallidos(conn, correoLimpio);
        int nuevosIntentos = intentosActuales + 1;

        if (nuevosIntentos >= LIMITE_INTENTOS_FALLIDOS) {
            // Registrar advertencia en Logback ante superación del umbral de seguridad
            logger.warn("ALERTA DE SEGURIDAD - FUERZA BRUTA: La cuenta '{}' ha superado los {} intentos fallidos (Intento actual: {}). Cuenta bloqueada temporalmente por {} segundos.",
                    correoLimpio, LIMITE_INTENTOS_FALLIDOS, nuevosIntentos, SEGUNDOS_BLOQUEO);

            String sqlBloqueo = "UPDATE usuarios " +
                                "SET intentos_fallidos = ?, " +
                                "    bloqueado_hasta = CURRENT_TIMESTAMP + INTERVAL '60 seconds' " +
                                "WHERE LOWER(correo) = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlBloqueo)) {
                ps.setInt(1, nuevosIntentos);
                ps.setString(2, correoLimpio);
                ps.executeUpdate();
            }
        } else {
            logger.info("Intento fallido de autenticación para '{}' (Intento {} de {}).",
                    correoLimpio, nuevosIntentos, LIMITE_INTENTOS_FALLIDOS);

            String sqlIntento = "UPDATE usuarios SET intentos_fallidos = ? WHERE LOWER(correo) = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlIntento)) {
                ps.setInt(1, nuevosIntentos);
                ps.setString(2, correoLimpio);
                ps.executeUpdate();
            }
        }

        return nuevosIntentos;
    }

    /**
     * Restablece el contador de intentos fallidos a 0 y cancela el bloqueo temporal.
     */
    public void resetearIntentosFallidos(Connection conn, String correo) throws SQLException {
        String sql = "UPDATE usuarios SET intentos_fallidos = 0, bloqueado_hasta = NULL WHERE LOWER(correo) = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, correo.trim().toLowerCase());
            ps.executeUpdate();
        }
    }

    /**
     * Obtiene el número actual de intentos fallidos registrados para una cuenta.
     */
    public int obtenerIntentosFallidos(Connection conn, String correo) throws SQLException {
        String sql = "SELECT COALESCE(intentos_fallidos, 0) AS intentos FROM usuarios WHERE LOWER(correo) = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, correo.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("intentos");
                }
            }
        }
        return 0;
    }

    /**
     * Comprueba si una cuenta de usuario se encuentra actualmente bloqueada.
     */
    public boolean estaBloqueado(Connection conn, String correo) throws SQLException {
        String sql = "SELECT bloqueado_hasta FROM usuarios WHERE LOWER(correo) = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, correo.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp ts = rs.getTimestamp("bloqueado_hasta");
                    if (ts != null) {
                        return ts.toLocalDateTime().isAfter(LocalDateTime.now());
                    }
                }
            }
        }
        return false;
    }

    /**
     * Restablece la contraseña de un usuario en la base de datos,
     * reiniciando el contador de intentos fallidos y eliminando cualquier bloqueo.
     */
    public boolean restablecerPassword(Connection conn, String correo, String nuevoPassword) throws SQLException {
        String sql = "UPDATE usuarios " +
                     "SET password_hash = ?, intentos_fallidos = 0, bloqueado_hasta = NULL " +
                     "WHERE LOWER(correo) = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nuevoPassword.trim());
            ps.setString(2, correo.trim().toLowerCase());
            int filas = ps.executeUpdate();
            if (filas > 0) {
                logger.info("Contraseña institucional restablecida con éxito para '{}'. Bloqueo eliminado.", correo);
                return true;
            }
        }
        return false;
    }

    /**
     * Obtiene el ID numérico de un rol a partir de su nombre.
     */
    public Integer obtenerIdRol(Connection conn, String rolNombre) throws SQLException {
        String sql = "SELECT id FROM roles WHERE LOWER(nombre) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rolNombre.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        }
        return null;
    }

    /**
     * Verifica si ya existe un usuario registrado con el correo proporcionado.
     */
    public boolean existeCorreo(Connection conn, String correo) throws SQLException {
        String sql = "SELECT 1 FROM usuarios WHERE LOWER(correo) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, correo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Inserta un nuevo usuario en la base de datos y retorna su UUID generado.
     */
    public UUID insertar(Connection conn, Usuario usuario) throws SQLException {
        UUID id = usuario.getId() != null ? usuario.getId() : UUID.randomUUID();
        usuario.setId(id);

        String sql = "INSERT INTO usuarios (id, rol_id, nombre, apellidos, correo, password_hash, telefono, estado_activo, intentos_fallidos) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0) RETURNING id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, id);
            ps.setInt(2, usuario.getIdRol() > 0 ? usuario.getIdRol() : 1);
            
            String completo = usuario.getNombreCompleto() != null ? usuario.getNombreCompleto() : "";
            String[] partes = completo.split(" ", 2);
            ps.setString(3, partes.length > 0 ? partes[0] : "Usuario");
            ps.setString(4, partes.length > 1 ? partes[1] : "");
            ps.setString(5, usuario.getCorreo());
            ps.setString(6, usuario.getPasswordHash() != null ? usuario.getPasswordHash() : "123456");
            ps.setString(7, usuario.getTelefono());
            ps.setBoolean(8, usuario.isActivo());
            
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    UUID idGenerado = UUID.fromString(rs.getString("id"));
                    usuario.setId(idGenerado);
                    return idGenerado;
                }
            }
        }
        throw new SQLException("No se pudo obtener el ID del usuario insertado.");
    }
}
