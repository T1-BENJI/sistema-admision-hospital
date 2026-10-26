package com.hospital.dao;

import com.hospital.modelo.Especialidad;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object para Especialidades Médicas.
 * Mapea a la tabla 'especialidades' (id, nombre, descripcion) en Supabase.
 */
public class EspecialidadDAO {

    /**
     * Lista todas las especialidades registradas en el hospital.
     */
    public List<Especialidad> listar(Connection conn) throws SQLException {
        List<Especialidad> lista = new ArrayList<>();
        String sql = "SELECT id, nombre, descripcion FROM especialidades ORDER BY nombre ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Especialidad esp = new Especialidad();
                esp.setId(rs.getInt("id"));
                esp.setIdEspecialidad(rs.getInt("id"));
                esp.setNombre(rs.getString("nombre"));
                esp.setDescripcion(rs.getString("descripcion"));
                esp.setActivo(true);
                lista.add(esp);
            }
        }
        return lista;
    }

    /**
     * Busca una especialidad por su ID.
     */
    public Especialidad buscarPorId(Connection conn, int idEspecialidad) throws SQLException {
        String sql = "SELECT id, nombre, descripcion FROM especialidades WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEspecialidad);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Especialidad esp = new Especialidad();
                    esp.setId(rs.getInt("id"));
                    esp.setIdEspecialidad(rs.getInt("id"));
                    esp.setNombre(rs.getString("nombre"));
                    esp.setDescripcion(rs.getString("descripcion"));
                    esp.setActivo(true);
                    return esp;
                }
            }
        }
        return null;
    }
}
