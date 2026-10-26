package com.hospital.dao;

import com.hospital.modelo.Usuario;
import com.hospital.util.Conexion;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Data Access Object especializado en autenticación y gestión de sesiones
 * del personal asistencial y administrativo de EsSalud Chiclayo.
 */
public class AuthDAO {

    private final UsuarioDAO usuarioDAO;

    public AuthDAO() {
        this.usuarioDAO = new UsuarioDAO();
    }

    /**
     * Valida el acceso de un usuario al panel administrativo.
     * @param correo Correo electrónico institucional (@essalud.gob.pe).
     * @param password Contraseña de acceso.
     * @return Usuario autenticado o null si las credenciales son incorrectas.
     */
    public Usuario iniciarSesion(String correo, String password) throws SQLException {
        if (correo == null || password == null || correo.trim().isEmpty() || password.trim().isEmpty()) {
            return null;
        }

        try (Connection conn = Conexion.obtener()) {
            return usuarioDAO.autenticar(conn, correo, password);
        }
    }
}
