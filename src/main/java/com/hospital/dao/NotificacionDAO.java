package com.hospital.dao;

import com.hospital.modelo.Notificacion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object para la cola de notificaciones.
 * Mapea directamente a la tabla 'notificaciones' de Supabase.
 */
public class NotificacionDAO {

    /**
     * Inserta un nuevo registro de notificación en cola.
     */
    public int insertar(Connection conn, Notificacion notif) throws SQLException {
        String sql = "INSERT INTO notificaciones (cita_id, tipo_canal, mensaje, estado_envio) " +
                     "VALUES (?, ?, ?, ?) RETURNING id, fecha_creacion";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notif.getCitaId());
            ps.setString(2, normalizarCanal(notif.getTipoCanal()));
            ps.setString(3, notif.getMensaje() != null ? notif.getMensaje() : "Notificación de Cita");
            ps.setString(4, normalizarEstadoEnvio(notif.getEstadoEnvio()));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int idGenerado = rs.getInt("id");
                    notif.setId(idGenerado);
                    Timestamp ts = rs.getTimestamp("fecha_creacion");
                    if (ts != null) {
                        notif.setFechaCreacion(ts.toLocalDateTime());
                    }
                    return idGenerado;
                }
            }
        }
        throw new SQLException("Error al insertar la notificación: No se obtuvo el ID generado.");
    }

    /**
     * Lista todas las notificaciones pendientes de despacho.
     */
    public List<Notificacion> listarPendientes(Connection conn) throws SQLException {
        List<Notificacion> lista = new ArrayList<>();
        String sql = "SELECT n.id, n.cita_id, n.tipo_canal, n.mensaje, n.estado_envio, n.fecha_creacion, " +
                     "       (u_pac.nombre || ' ' || u_pac.apellidos) AS paciente_nombre, " +
                     "       u_pac.correo AS destinatario_contacto, " +
                     "       ('CIT-' || LPAD(c.id::text, 6, '0')) AS codigo_cita " +
                     "FROM notificaciones n " +
                     "JOIN citas c ON n.cita_id = c.id " +
                     "JOIN pacientes p ON c.paciente_id = p.usuario_id " +
                     "JOIN usuarios u_pac ON p.usuario_id = u_pac.id " +
                     "WHERE LOWER(n.estado_envio) = 'pendiente' " +
                     "ORDER BY n.fecha_creacion ASC";

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Notificacion n = new Notificacion();
                n.setId(rs.getInt("id"));
                n.setCitaId(rs.getInt("cita_id"));
                n.setTipoCanal(rs.getString("tipo_canal"));
                n.setMensaje(rs.getString("mensaje"));
                n.setEstadoEnvio(rs.getString("estado_envio"));

                Timestamp tc = rs.getTimestamp("fecha_creacion");
                if (tc != null) {
                    n.setFechaCreacion(tc.toLocalDateTime());
                }

                n.setPacienteNombre(rs.getString("paciente_nombre"));
                n.setDestinatarioContacto(rs.getString("destinatario_contacto"));
                n.setCodigoCita(rs.getString("codigo_cita"));
                lista.add(n);
            }
        }
        return lista;
    }

    /**
     * Marca una notificación como enviada.
     */
    public boolean marcarEnviada(Connection conn, int id) throws SQLException {
        String sql = "UPDATE notificaciones SET estado_envio = 'Enviado' WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private String normalizarCanal(String canal) {
        if (canal == null) return "Correo";
        if (canal.toUpperCase().contains("SMS") || canal.toUpperCase().contains("TEL")) {
            return "SMS";
        }
        return "Correo";
    }

    private String normalizarEstadoEnvio(String estado) {
        if (estado == null) return "Pendiente";
        String lower = estado.toLowerCase();
        if (lower.contains("enviad")) return "Enviado";
        if (lower.contains("fall")) return "Fallido";
        return "Pendiente";
    }
}
