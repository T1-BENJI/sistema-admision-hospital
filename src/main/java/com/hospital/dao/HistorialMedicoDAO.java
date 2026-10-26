package com.hospital.dao;

import com.hospital.modelo.HistorialMedico;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Data Access Object para la entidad HistorialMedico.
 * Opera mediante JDBC puro contra la tabla 'historial_medico' en Supabase.
 */
public class HistorialMedicoDAO {

    private static final String SELECT_BASE =
        "SELECT h.id, h.paciente_id, h.medico_id, h.cita_id, h.fecha_atencion, " +
        "       h.motivo_consulta, h.diagnostico, h.tratamiento, h.receta_indicaciones, " +
        "       h.requiere_derivacion, h.especialidad_derivada, " +
        "       p.dni AS paciente_dni, (up.nombre || ' ' || up.apellidos) AS paciente_nombre, " +
        "       p.historial_medico_base AS antecedentes_base, " +
        "       (um.nombre || ' ' || um.apellidos) AS medico_nombre, " +
        "       e.nombre AS especialidad_nombre " +
        "FROM historial_medico h " +
        "JOIN pacientes p ON h.paciente_id = p.usuario_id " +
        "JOIN usuarios up ON p.usuario_id = up.id " +
        "LEFT JOIN medicos m ON h.medico_id = m.usuario_id " +
        "LEFT JOIN usuarios um ON m.usuario_id = um.id " +
        "LEFT JOIN especialidades e ON m.especialidad_id = e.id ";

    /**
     * Inserta un nuevo registro de atención en la tabla 'historial_medico'.
     * Retorna el identificador autogenerado y actualiza la entidad.
     */
    public int insertar(Connection cn, HistorialMedico hm) throws SQLException {
        String sql = "INSERT INTO historial_medico " +
                     "(paciente_id, medico_id, cita_id, fecha_atencion, motivo_consulta, diagnostico, tratamiento, receta_indicaciones, requiere_derivacion, especialidad_derivada) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id, fecha_atencion";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setObject(1, hm.getPacienteId());
            ps.setObject(2, hm.getMedicoId());

            if (hm.getCitaId() != null && hm.getCitaId() > 0) {
                ps.setInt(3, hm.getCitaId());
            } else {
                ps.setNull(3, Types.INTEGER);
            }

            LocalDateTime fa = hm.getFechaAtencion() != null ? hm.getFechaAtencion() : LocalDateTime.now();
            ps.setTimestamp(4, Timestamp.valueOf(fa));
            ps.setString(5, hm.getMotivoConsulta() != null ? hm.getMotivoConsulta() : "Consulta Externa");
            ps.setString(6, hm.getDiagnostico() != null ? hm.getDiagnostico() : "Sin diagnóstico específico");
            ps.setString(7, hm.getTratamiento() != null ? hm.getTratamiento() : "Sin tratamiento asignado");
            ps.setString(8, hm.getRecetaIndicaciones());
            ps.setBoolean(9, hm.isRequiereDerivacion());
            ps.setString(10, hm.getEspecialidadDerivada());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int idGenerado = rs.getInt("id");
                    hm.setId(idGenerado);
                    Timestamp ts = rs.getTimestamp("fecha_atencion");
                    if (ts != null) {
                        hm.setFechaAtencion(ts.toLocalDateTime());
                    }
                    return idGenerado;
                }
            }
        }
        throw new SQLException("Error al insertar en historial_medico: No se retornó el ID generado.");
    }

    /**
     * Lista el historial clínico de un paciente ordenado cronológicamente (más reciente primero).
     */
    public List<HistorialMedico> listarPorPaciente(Connection cn, UUID pacienteId) throws SQLException {
        List<HistorialMedico> lista = new ArrayList<>();
        String sql = SELECT_BASE + "WHERE h.paciente_id = ? ORDER BY h.fecha_atencion DESC";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setObject(1, pacienteId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearHistorial(rs));
                }
            }
        }
        return lista;
    }

    /**
     * Une 'pacientes' con 'historial_medico' para consultar antecedentes por DNI.
     */
    public List<HistorialMedico> listarPorDni(Connection cn, String dni) throws SQLException {
        List<HistorialMedico> lista = new ArrayList<>();
        if (dni == null || dni.trim().isEmpty()) {
            return lista;
        }

        String sql = SELECT_BASE + "WHERE p.dni = ? ORDER BY h.fecha_atencion DESC";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearHistorial(rs));
                }
            }
        }
        return lista;
    }

    /**
     * Busca una ficha médica por su ID identificador.
     */
    public HistorialMedico buscarPorId(Connection cn, int id) throws SQLException {
        String sql = SELECT_BASE + "WHERE h.id = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearHistorial(rs);
                }
            }
        }
        return null;
    }

    private HistorialMedico mapearHistorial(ResultSet rs) throws SQLException {
        HistorialMedico hm = new HistorialMedico();
        hm.setId(rs.getInt("id"));

        String pacIdStr = rs.getString("paciente_id");
        if (pacIdStr != null) {
            hm.setPacienteId(UUID.fromString(pacIdStr));
        }

        String medIdStr = rs.getString("medico_id");
        if (medIdStr != null) {
            hm.setMedicoId(UUID.fromString(medIdStr));
        }

        int cId = rs.getInt("cita_id");
        if (!rs.wasNull()) {
            hm.setCitaId(cId);
        }

        Timestamp ts = rs.getTimestamp("fecha_atencion");
        if (ts != null) {
            hm.setFechaAtencion(ts.toLocalDateTime());
        }

        hm.setMotivoConsulta(rs.getString("motivo_consulta"));
        hm.setDiagnostico(rs.getString("diagnostico"));
        hm.setTratamiento(rs.getString("tratamiento"));
        hm.setRecetaIndicaciones(rs.getString("receta_indicaciones"));
        hm.setRequiereDerivacion(rs.getBoolean("requiere_derivacion"));
        hm.setEspecialidadDerivada(rs.getString("especialidad_derivada"));

        // Campos enriquecidos
        hm.setPacienteDni(rs.getString("paciente_dni"));
        hm.setPacienteNombre(rs.getString("paciente_nombre"));
        hm.setAntecedentesBase(rs.getString("antecedentes_base"));
        hm.setMedicoNombre(rs.getString("medico_nombre"));
        hm.setEspecialidadNombre(rs.getString("especialidad_nombre"));

        return hm;
    }
}
