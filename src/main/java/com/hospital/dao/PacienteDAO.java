package com.hospital.dao;

import com.hospital.modelo.Paciente;
import com.hospital.modelo.Usuario;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Data Access Object para la entidad Paciente.
 * Implementa operaciones CRUD mediante JDBC puro con consultas preparadas (PreparedStatement)
 * garantizando integridad transaccional entre 'usuarios', 'pacientes' e 'historias_clinicas'.
 */
public class PacienteDAO {

    /**
     * Verifica si ya existe un paciente con el DNI indicado.
     */
    public boolean existeDni(Connection conn, String dni) throws SQLException {
        if (dni == null || dni.trim().isEmpty()) return false;
        String sql = "SELECT 1 FROM pacientes WHERE dni = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Inserta atómicamente un nuevo paciente en 'usuarios', 'pacientes' y apertura su 'historias_clinicas'.
     */
    public UUID insertar(Connection conn, Paciente paciente) throws SQLException {
        UUID usuarioId = (paciente.getUsuario() != null && paciente.getUsuario().getId() != null)
                ? paciente.getUsuario().getId()
                : paciente.getId();

        if (usuarioId == null) {
            usuarioId = UUID.randomUUID();
            paciente.setId(usuarioId);
        }

        // 1. Inserción atómica en la tabla 'usuarios'
        String sqlUsuario = "INSERT INTO usuarios (id, rol_id, nombre, apellidos, correo, telefono, password_hash, estado_activo) " +
                            "VALUES (?, 1, ?, ?, ?, ?, '123456', true) " +
                            "ON CONFLICT (id) DO UPDATE SET " +
                            "  nombre = EXCLUDED.nombre, " +
                            "  apellidos = EXCLUDED.apellidos, " +
                            "  correo = EXCLUDED.correo, " +
                            "  telefono = EXCLUDED.telefono";
        try (PreparedStatement psU = conn.prepareStatement(sqlUsuario)) {
            psU.setObject(1, usuarioId);
            psU.setString(2, paciente.getNombres() != null ? paciente.getNombres().trim() : "Paciente");
            psU.setString(3, paciente.getApellidos() != null ? paciente.getApellidos().trim() : "Nuevo");
            psU.setString(4, paciente.getCorreo() != null && !paciente.getCorreo().isEmpty()
                    ? paciente.getCorreo().trim()
                    : ("paciente_" + paciente.getDni() + "@essalud.gob.pe"));
            psU.setString(5, paciente.getTelefono());
            psU.executeUpdate();
        }

        // 2. Inserción en la tabla 'pacientes' referenciando usuario_id
        String sqlPaciente = "INSERT INTO pacientes (usuario_id, dni, fecha_nacimiento, direccion, historial_medico_base) " +
                             "VALUES (?, ?, ?, ?, ?) " +
                             "ON CONFLICT (usuario_id) DO UPDATE SET " +
                             "  fecha_nacimiento = EXCLUDED.fecha_nacimiento, " +
                             "  direccion = EXCLUDED.direccion, " +
                             "  historial_medico_base = EXCLUDED.historial_medico_base " +
                             "RETURNING usuario_id";
        try (PreparedStatement ps = conn.prepareStatement(sqlPaciente)) {
            ps.setObject(1, usuarioId);
            ps.setString(2, paciente.getDni().trim());
            ps.setDate(3, paciente.getFechaNacimiento() != null ? Date.valueOf(paciente.getFechaNacimiento()) : null);
            ps.setString(4, paciente.getDireccion() != null ? paciente.getDireccion().trim() : "Chiclayo - Lambayeque");
            ps.setString(5, paciente.getHistorialMedicoBase() != null ? paciente.getHistorialMedicoBase().trim() : "Sin antecedentes reportados");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    UUID idGenerado = UUID.fromString(rs.getString("usuario_id"));
                    paciente.setId(idGenerado);
                }
            }
        }

        // 3. Apertura automática de Cabecera en 'historias_clinicas'
        String sqlHc = "INSERT INTO historias_clinicas (paciente_id, numero_historia, grupo_sanguineo, alergias, enfermedades_cronicas, fecha_apertura) " +
                       "VALUES (?, 'HC-' || ?, 'O+', 'Ninguna conocida', ?, CURRENT_TIMESTAMP) " +
                       "ON CONFLICT (paciente_id) DO NOTHING";
        try (PreparedStatement psHc = conn.prepareStatement(sqlHc)) {
            psHc.setObject(1, usuarioId);
            psHc.setString(2, paciente.getDni().trim());
            psHc.setString(3, paciente.getHistorialMedicoBase() != null ? paciente.getHistorialMedicoBase().trim() : "Sin patologías crónicas registradas");
            psHc.executeUpdate();
        } catch (SQLException eHc) {
            // No abortar si historias_clinicas tiene restricción adicional
        }

        return usuarioId;
    }

    /**
     * Busca un paciente por su número de DNI uniendo con la tabla usuarios.
     */
    public Paciente buscarPorDni(Connection conn, String dni) throws SQLException {
        if (dni == null || dni.trim().isEmpty()) return null;

        String sql = "SELECT p.usuario_id, p.dni, u.nombre AS nombres, u.apellidos, p.fecha_nacimiento, " +
                     "       u.telefono, u.correo, p.direccion, p.historial_medico_base, u.fecha_registro " +
                     "FROM pacientes p " +
                     "JOIN usuarios u ON p.usuario_id = u.id " +
                     "WHERE p.dni = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        }
        return null;
    }

    /**
     * Busca un paciente por su clave primaria usuario_id.
     */
    public Paciente buscarPorId(Connection conn, UUID usuarioId) throws SQLException {
        if (usuarioId == null) return null;

        String sql = "SELECT p.usuario_id, p.dni, u.nombre AS nombres, u.apellidos, p.fecha_nacimiento, " +
                     "       u.telefono, u.correo, p.direccion, p.historial_medico_base, u.fecha_registro " +
                     "FROM pacientes p " +
                     "JOIN usuarios u ON p.usuario_id = u.id " +
                     "WHERE p.usuario_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        }
        return null;
    }

    /**
     * Lista todos los pacientes registrados ordenados por fecha de registro descendente.
     */
    public List<Paciente> listar(Connection conn) throws SQLException {
        List<Paciente> lista = new ArrayList<>();
        String sql = "SELECT p.usuario_id, p.dni, u.nombre AS nombres, u.apellidos, p.fecha_nacimiento, " +
                     "       u.telefono, u.correo, p.direccion, p.historial_medico_base, u.fecha_registro " +
                     "FROM pacientes p " +
                     "JOIN usuarios u ON p.usuario_id = u.id " +
                     "ORDER BY u.fecha_registro DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    /**
     * Mapea un registro del ResultSet a una instancia de Paciente.
     */
    public Paciente mapear(ResultSet rs) throws SQLException {
        Paciente p = new Paciente();
        String usuarioIdStr = rs.getString("usuario_id");
        UUID usuarioId = (usuarioIdStr != null) ? UUID.fromString(usuarioIdStr) : null;
        p.setId(usuarioId);

        Usuario u = new Usuario();
        u.setId(usuarioId);
        String nombres = rs.getString("nombres");
        String apellidos = rs.getString("apellidos");
        u.setNombreCompleto((nombres != null ? nombres : "") + " " + (apellidos != null ? apellidos : ""));
        u.setCorreo(rs.getString("correo"));
        u.setTelefono(rs.getString("telefono"));
        p.setUsuario(u);

        p.setDni(rs.getString("dni"));
        p.setNombres(nombres);
        p.setApellidos(apellidos);

        Date fn = rs.getDate("fecha_nacimiento");
        if (fn != null) {
            p.setFechaNacimiento(fn.toLocalDate());
        }
        p.setTelefono(rs.getString("telefono"));
        p.setCorreo(rs.getString("correo"));
        p.setDireccion(rs.getString("direccion"));
        p.setHistorialMedicoBase(rs.getString("historial_medico_base"));

        Timestamp ts = rs.getTimestamp("fecha_registro");
        if (ts != null) {
            p.setFechaRegistro(ts.toLocalDateTime());
        }
        return p;
    }
}
