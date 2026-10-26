package com.hospital.dao;

import com.hospital.modelo.AgendaMedica;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Data Access Object para la gestión de agendas médicas y disponibilidad de cupos.
 * Controla aforos (pacientes_atendidos vs cupo_maximo), generación dinámica de cupos
 * y validación de turnos reglamentarios mínimos de 4 horas (240 minutos).
 */
public class AgendaDAO {

    /**
     * Valida que el turno tenga como mínimo 4 horas de duración (Regla 4h: 240 minutos).
     */
    public boolean validarRangoMinimoCuatroHoras(LocalTime inicio, LocalTime fin) {
        if (inicio == null || fin == null) return false;
        return Duration.between(inicio, fin).toMinutes() >= 240;
    }

    /**
     * Retrocompatibilidad: Valida que el turno cumpla el rango reglamentario.
     */
    public boolean validarRangoMinimoDosHoras(LocalTime inicio, LocalTime fin) {
        return validarRangoMinimoCuatroHoras(inicio, fin);
    }

    /**
     * Asegura la generación de cupos para una fecha específica si no existen registros.
     */
    public void asegurarCuposDinamicosParaFecha(Connection conn, LocalDate fecha) {
        if (fecha == null) return;
        // Omitir domingos
        if (fecha.getDayOfWeek() == java.time.DayOfWeek.SUNDAY) return;

        String checkSql = "SELECT COUNT(*) FROM agendas_medicas WHERE fecha = ? AND LOWER(estado_disponibilidad) = 'disponible'";
        try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
            psCheck.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = psCheck.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return; // Ya existen cupos disponibles para esta fecha
                }
            }
        } catch (SQLException e) {
            // Continuar con intento de inserción si la consulta falla
        }

        // Médicos base activos para sembrar agendas (Dra. Ana Quispe, Dr. Luis Ramos, Dra. Rosa García)
        String[][] medicosBase = {
            {"457432b4-e6b1-4953-a9d4-7858dde46af2", "1", "08:00:00", "12:00:00"}, // Dra. Ana Quispe - Medicina General
            {"457432b4-e6b1-4953-a9d4-7858dde46af2", "2", "14:00:00", "18:00:00"}, // Policlínico Naylamp Tarde
            {"57dc7b82-7515-4bdb-a361-b267ded5d20e", "1", "08:30:00", "12:30:00"}, // Dr. Luis Ramos - Pediatría
            {"57dc7b82-7515-4bdb-a361-b267ded5d20e", "2", "14:00:00", "18:00:00"}, // Pediatría Tarde
            {"ae3dd310-622e-4ca6-95a5-89974ad3072f", "1", "08:00:00", "12:00:00"}, // Dra. Rosa García - Cardiología
            {"ae3dd310-622e-4ca6-95a5-89974ad3072f", "1", "14:00:00", "18:00:00"}  // Cardiología Tarde
        };

        String insertSql = "INSERT INTO agendas_medicas " +
                           "(medico_id, centro_id, fecha, hora_inicio, hora_fin, estado_disponibilidad, cupo_maximo, pacientes_atendidos) " +
                           "VALUES (?::uuid, ?, ?, ?::time, ?::time, 'Disponible', 16, 0) " +
                           "ON CONFLICT DO NOTHING";

        for (String[] med : medicosBase) {
            try (PreparedStatement psInsert = conn.prepareStatement(insertSql)) {
                psInsert.setString(1, med[0]);
                psInsert.setInt(2, Integer.parseInt(med[1]));
                psInsert.setDate(3, Date.valueOf(fecha));
                psInsert.setString(4, med[2]);
                psInsert.setString(5, med[3]);
                psInsert.executeUpdate();
            } catch (SQLException ex) {
                // Silencioso si la clave o constraint ya existe
            }
        }
    }

    /**
     * Lista bloques horarios disponibles filtrados opcionalmente por especialidad y/o fecha.
     * Considera estado 'Disponible' y cupos disponibles.
     */
    public List<AgendaMedica> listarDisponibles(Connection conn, Integer idEspecialidad, LocalDate fecha) throws SQLException {
        if (fecha != null) {
            asegurarCuposDinamicosParaFecha(conn, fecha);
        } else {
            // Asegurar cupos para hoy y mañana
            asegurarCuposDinamicosParaFecha(conn, LocalDate.now());
            asegurarCuposDinamicosParaFecha(conn, LocalDate.now().plusDays(1));
        }

        List<AgendaMedica> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT a.id, a.medico_id, a.fecha, a.hora_inicio, a.hora_fin, a.estado_disponibilidad, " +
            "       COALESCE(a.pacientes_atendidos, 0) AS pacientes_atendidos, " +
            "       COALESCE(a.cupo_maximo, 15) AS cupo_maximo, " +
            "       u.nombre AS medico_nombre, u.apellidos AS medico_apellidos, " +
            "       e.nombre AS especialidad_nombre, ca.nombre AS centro_nombre " +
            "FROM agendas_medicas a " +
            "JOIN medicos m ON a.medico_id = m.usuario_id " +
            "JOIN usuarios u ON m.usuario_id = u.id " +
            "JOIN especialidades e ON m.especialidad_id = e.id " +
            "LEFT JOIN centros_asistenciales ca ON a.centro_id = ca.id " +
            "WHERE LOWER(a.estado_disponibilidad) = 'disponible' "
        );

        if (idEspecialidad != null && idEspecialidad > 0) {
            sql.append(" AND m.especialidad_id = ? ");
        }
        if (fecha != null) {
            sql.append(" AND a.fecha = ? ");
        }

        sql.append(" ORDER BY a.fecha ASC, a.hora_inicio ASC ");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int paramIdx = 1;
            if (idEspecialidad != null && idEspecialidad > 0) {
                ps.setInt(paramIdx++, idEspecialidad);
            }
            if (fecha != null) {
                ps.setDate(paramIdx++, Date.valueOf(fecha));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AgendaMedica agenda = mapearAgenda(rs);
                    if (agenda.getPacientesAtendidos() < agenda.getCupoMaximo()) {
                        lista.add(agenda);
                    }
                }
            }
        }
        return lista;
    }

    /**
     * Reserva atómicamente un bloque de agenda si se encuentra 'Disponible'.
     */
    public boolean ocupar(Connection conn, int id) throws SQLException {
        String sql = "UPDATE agendas_medicas SET estado_disponibilidad = 'Ocupado' " +
                     "WHERE id = ? AND LOWER(estado_disponibilidad) = 'disponible'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Incrementa el contador de pacientes atendidos y actualiza a 'Ocupado' si alcanza el cupo máximo.
     */
    public boolean registrarAtencion(Connection conn, int id) throws SQLException {
        String sql = "UPDATE agendas_medicas SET " +
                     "  pacientes_atendidos = COALESCE(pacientes_atendidos, 0) + 1, " +
                     "  estado_disponibilidad = CASE " +
                     "      WHEN (COALESCE(pacientes_atendidos, 0) + 1) >= COALESCE(cupo_maximo, 15) THEN 'Ocupado' " +
                     "      ELSE estado_disponibilidad " +
                     "  END " +
                     "WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Incrementa el contador de pacientes atendidos directamente a partir del ID de la cita.
     */
    public boolean incrementarAtendidosPorCitaId(Connection conn, int citaId) throws SQLException {
        String sql = "UPDATE agendas_medicas SET pacientes_atendidos = COALESCE(pacientes_atendidos, 0) + 1 " +
                     "WHERE id = (SELECT agenda_id FROM citas WHERE id = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, citaId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Libera un bloque de agenda cambiándolo de nuevo a 'Disponible'.
     */
    public boolean liberar(Connection conn, int id) throws SQLException {
        String sql = "UPDATE agendas_medicas SET estado_disponibilidad = 'Disponible' WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Bloquea un bloque de agenda cambiándolo a 'Bloqueado'.
     */
    public boolean bloquear(Connection conn, int id) throws SQLException {
        String sql = "UPDATE agendas_medicas SET estado_disponibilidad = 'Bloqueado' WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Habilita un nuevo cupo de consulta externa validando la regla obligatoria de 4 horas (240 min).
     */
    public AgendaMedica habilitarCupo(Connection conn, UUID medicoId, int centroId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, int cupoMaximo) throws SQLException {
        if (!validarRangoMinimoCuatroHoras(horaInicio, horaFin)) {
            throw new IllegalArgumentException("La jornada médica debe ser de al menos 4 horas (240 minutos) reglamentarias.");
        }
        String sql = "INSERT INTO agendas_medicas " +
                     "(medico_id, centro_id, fecha, hora_inicio, hora_fin, estado_disponibilidad, cupo_maximo, pacientes_atendidos) " +
                     "VALUES (?::uuid, ?, ?, ?::time, ?::time, 'Disponible', ?, 0) RETURNING id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, medicoId.toString());
            ps.setInt(2, centroId);
            ps.setDate(3, Date.valueOf(fecha));
            ps.setString(4, horaInicio.toString());
            ps.setString(5, horaFin.toString());
            ps.setInt(6, cupoMaximo > 0 ? cupoMaximo : 16);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return buscarPorId(conn, rs.getInt(1));
                }
            }
        }
        return null;
    }

    /**
     * Lista todas las agendas médicas (disponibles, ocupadas, bloqueadas) para el panel administrativo.
     */
    public List<AgendaMedica> listarTodas(Connection conn, Integer centroId, Integer idEspecialidad, LocalDate fecha) throws SQLException {
        List<AgendaMedica> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT a.id, a.medico_id, a.fecha, a.hora_inicio, a.hora_fin, a.estado_disponibilidad, " +
            "       COALESCE(a.pacientes_atendidos, 0) AS pacientes_atendidos, " +
            "       COALESCE(a.cupo_maximo, 15) AS cupo_maximo, " +
            "       u.nombre AS medico_nombre, u.apellidos AS medico_apellidos, " +
            "       e.nombre AS especialidad_nombre, ca.nombre AS centro_nombre " +
            "FROM agendas_medicas a " +
            "JOIN medicos m ON a.medico_id = m.usuario_id " +
            "JOIN usuarios u ON m.usuario_id = u.id " +
            "JOIN especialidades e ON m.especialidad_id = e.id " +
            "LEFT JOIN centros_asistenciales ca ON a.centro_id = ca.id " +
            "WHERE 1=1 "
        );

        if (centroId != null && centroId > 0) {
            sql.append(" AND a.centro_id = ? ");
        }
        if (idEspecialidad != null && idEspecialidad > 0) {
            sql.append(" AND m.especialidad_id = ? ");
        }
        if (fecha != null) {
            sql.append(" AND a.fecha = ? ");
        }

        sql.append(" ORDER BY a.fecha DESC, a.hora_inicio ASC ");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int paramIdx = 1;
            if (centroId != null && centroId > 0) {
                ps.setInt(paramIdx++, centroId);
            }
            if (idEspecialidad != null && idEspecialidad > 0) {
                ps.setInt(paramIdx++, idEspecialidad);
            }
            if (fecha != null) {
                ps.setDate(paramIdx++, Date.valueOf(fecha));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearAgenda(rs));
                }
            }
        }
        return lista;
    }

    /**
     * Busca un bloque de agenda por su ID identificador.
     */
    public AgendaMedica buscarPorId(Connection conn, int id) throws SQLException {
        String sql = "SELECT a.id, a.medico_id, a.fecha, a.hora_inicio, a.hora_fin, a.estado_disponibilidad, " +
                     "       COALESCE(a.pacientes_atendidos, 0) AS pacientes_atendidos, " +
                     "       COALESCE(a.cupo_maximo, 15) AS cupo_maximo, " +
                     "       u.nombre AS medico_nombre, u.apellidos AS medico_apellidos, " +
                     "       e.nombre AS especialidad_nombre, ca.nombre AS centro_nombre " +
                     "FROM agendas_medicas a " +
                     "JOIN medicos m ON a.medico_id = m.usuario_id " +
                     "JOIN usuarios u ON m.usuario_id = u.id " +
                     "JOIN especialidades e ON m.especialidad_id = e.id " +
                     "LEFT JOIN centros_asistenciales ca ON a.centro_id = ca.id " +
                     "WHERE a.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearAgenda(rs);
                }
            }
        }
        return null;
    }

    /**
     * Cuenta la cantidad de médicos distintos con turnos programados para el día de hoy.
     */
    public int contarMedicosEnTurnoHoy(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(DISTINCT medico_id) FROM agendas_medicas WHERE fecha = CURRENT_DATE";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    private AgendaMedica mapearAgenda(ResultSet rs) throws SQLException {
        AgendaMedica a = new AgendaMedica();
        a.setId(rs.getInt("id"));

        String medicoIdStr = rs.getString("medico_id");
        if (medicoIdStr != null) {
            a.setMedicoId(UUID.fromString(medicoIdStr));
        }

        Date f = rs.getDate("fecha");
        if (f != null) {
            a.setFecha(f.toLocalDate());
        }
        Time hi = rs.getTime("hora_inicio");
        if (hi != null) {
            a.setHoraInicio(hi.toLocalTime());
        }
        Time hf = rs.getTime("hora_fin");
        if (hf != null) {
            a.setHoraFin(hf.toLocalTime());
        }

        a.setEstadoDisponibilidad(rs.getString("estado_disponibilidad"));
        a.setPacientesAtendidos(rs.getInt("pacientes_atendidos"));
        a.setCupoMaximo(rs.getInt("cupo_maximo") > 0 ? rs.getInt("cupo_maximo") : 15);

        String nombre = rs.getString("medico_nombre");
        String apellidos = rs.getString("medico_apellidos");
        a.setMedicoNombre(((nombre != null ? nombre : "") + " " + (apellidos != null ? apellidos : "")).trim());
        a.setEspecialidadNombre(rs.getString("especialidad_nombre"));

        String centro = rs.getString("centro_nombre");
        a.setConsultorio(centro != null ? centro : "Consultorio General");

        return a;
    }
}
