package com.hospital.dao;

import com.hospital.modelo.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.UUID;

/**
 * Data Access Object para la entidad Usuario y Autenticación.
 * Opera contra el esquema de Supabase ('usuarios', 'roles').
 */
public class UsuarioDAO {

    /**
     * Autentica a un usuario institucional verificando su correo y contraseña.
     */
    public Usuario autenticar(Connection conn, String correo, String password) throws SQLException {
        String sql = "SELECT u.id, u.rol_id, (u.nombre || ' ' || u.apellidos) AS nombre_completo, " +
                     "       u.correo, u.telefono, u.estado_activo, u.fecha_registro, " +
                     "       r.nombre AS rol_nombre " +
                     "FROM usuarios u " +
                     "JOIN roles r ON u.rol_id = r.id " +
                     "WHERE LOWER(u.correo) = LOWER(?) AND u.password_hash = ? AND u.estado_activo = TRUE";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, correo.trim());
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
                    return usuario;
                }
            }
        }
        return null;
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
            ps.setString(1, correo);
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

        String sql = "INSERT INTO usuarios (id, rol_id, nombre, apellidos, correo, password_hash, telefono, estado_activo) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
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
