package com.hospital.dao;

import com.hospital.modelo.Cita;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Data Access Object para la entidad Cita.
 * Mapea directamente a la tabla 'citas' de Supabase bajo contexto transaccional
 * con consultas preparadas (PreparedStatement) y manejo limpio de excepciones JDBC.
 */
public class CitaDAO {

    private static final String SELECT_BASE =
        "SELECT c.id, c.paciente_id, c.agenda_id, c.fecha_hora_reserva, c.estado, c.motivo_consulta, " +
        "       p.dni AS paciente_dni, (u_pac.nombre || ' ' || u_pac.apellidos) AS paciente_nombre, " +
        "       a.fecha AS fecha_cita, a.hora_inicio AS hora_cita, " +
        "       a.medico_id, (u_med.nombre || ' ' || u_med.apellidos) AS medico_nombre, " +
        "       e.nombre AS especialidad_nombre, ca.nombre AS consultorio " +
        "FROM citas c " +
        "JOIN pacientes p ON c.paciente_id = p.usuario_id " +
        "JOIN usuarios u_pac ON p.usuario_id = u_pac.id " +
        "JOIN agendas_medicas a ON c.agenda_id = a.id " +
        "JOIN medicos m ON a.medico_id = m.usuario_id " +
        "JOIN usuarios u_med ON m.usuario_id = u_med.id " +
        "JOIN especialidades e ON m.especialidad_id = e.id " +
        "LEFT JOIN centros_asistenciales ca ON a.centro_id = ca.id";

    /**
     * Inserta una nueva cita médica dentro de la transacción activa.
     */
    public int insertar(Connection conn, Cita cita) throws SQLException {
        String sql = "INSERT INTO citas (paciente_id, agenda_id, fecha_hora_reserva, estado, motivo_consulta) " +
                     "VALUES (?, ?, ?, ?, ?) RETURNING id, fecha_hora_reserva";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, cita.getPacienteId());
            ps.setInt(2, cita.getAgendaId());

            LocalDateTime fhr = cita.getFechaHoraReserva() != null ? cita.getFechaHoraReserva() : LocalDateTime.now();
            ps.setTimestamp(3, Timestamp.valueOf(fhr));

            String estado = normalizarEstado(cita.getEstado());
            ps.setString(4, estado);
            ps.setString(5, cita.getMotivoConsulta() != null ? cita.getMotivoConsulta() : "Consulta General");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int idGenerado = rs.getInt("id");
                    cita.setId(idGenerado);
                    Timestamp ts = rs.getTimestamp("fecha_hora_reserva");
                    if (ts != null) {
                        cita.setFechaHoraReserva(ts.toLocalDateTime());
                        cita.setFechaCreacion(ts.toLocalDateTime());
                    }
                    return idGenerado;
                }
            }
        }
        throw new SQLException("Error al registrar la cita: No se pudo obtener el ID autogenerado.");
    }

    /**
     * Lista todas las citas del hospital con datos enriquecidos.
     */
    public List<Cita> listar(Connection conn) throws SQLException {
        List<Cita> lista = new ArrayList<>();
        String sql = SELECT_BASE + " ORDER BY c.fecha_hora_reserva DESC";

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearCita(rs));
            }
        }
        return lista;
    }

    /**
     * Consulta las últimas 10 citas ordenadas cronológicamente por creación (ID descendente)
     * para el tablero en vivo del Dashboard.
     */
    public List<Cita> listarUltimas10(Connection conn) throws SQLException {
        List<Cita> lista = new ArrayList<>();
        String sql = "SELECT c.id, c.fecha_hora_reserva, c.estado, c.motivo_consulta, " +
                     "       u_pac.nombre AS pac_nombre, u_pac.apellidos AS pac_apellidos, p.dni AS pac_dni, " +
                     "       u_med.nombre AS med_nombre, u_med.apellidos AS med_apellidos, esp.nombre AS especialidad, " +
                     "       am.hora_inicio, am.hora_fin " +
                     "FROM citas c " +
                     "INNER JOIN pacientes p ON c.paciente_id = p.usuario_id " +
                     "INNER JOIN usuarios u_pac ON p.usuario_id = u_pac.id " +
                     "INNER JOIN agendas_medicas am ON c.agenda_id = am.id " +
                     "INNER JOIN medicos m ON am.medico_id = m.usuario_id " +
                     "INNER JOIN usuarios u_med ON m.usuario_id = u_med.id " +
                     "INNER JOIN especialidades esp ON m.especialidad_id = esp.id " +
                     "ORDER BY c.id DESC LIMIT 10";

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Cita c = new Cita();
                int id = rs.getInt("id");
                c.setId(id);
                c.setCodigoCita("CIT-" + String.format("%06d", id));

                Timestamp ts = rs.getTimestamp("fecha_hora_reserva");
                if (ts != null) {
                    c.setFechaHoraReserva(ts.toLocalDateTime());
                    c.setFechaCreacion(ts.toLocalDateTime());
                    c.setFechaCita(ts.toLocalDateTime().toLocalDate());
                }

                c.setEstado(rs.getString("estado"));
                c.setMotivoConsulta(rs.getString("motivo_consulta"));

                String pacNombre = rs.getString("pac_nombre");
                String pacApellidos = rs.getString("pac_apellidos");
                c.setPacienteNombre(((pacNombre != null ? pacNombre : "") + " " + (pacApellidos != null ? pacApellidos : "")).trim());
                c.setPacienteDni(rs.getString("pac_dni"));

                String medNombre = rs.getString("med_nombre");
                String medApellidos = rs.getString("med_apellidos");
                c.setMedicoNombre("Dr(a). " + ((medNombre != null ? medNombre : "") + " " + (medApellidos != null ? medApellidos : "")).trim());
                c.setEspecialidadNombre(rs.getString("especialidad"));

                Time hIni = rs.getTime("hora_inicio");
                if (hIni != null) {
                    c.setHoraCita(hIni.toLocalTime());
                }
                c.setConsultorio("Consultorio " + ((id % 5) + 101));

                lista.add(c);
            }
        }
        return lista;
    }

    /**
     * Lista las citas pertenecientes a un paciente específico por su UUID.
     */
    public List<Cita> listarPorPaciente(Connection conn, UUID pacienteId) throws SQLException {
        List<Cita> lista = new ArrayList<>();
        String sql = SELECT_BASE + " WHERE c.paciente_id = ? ORDER BY c.fecha_hora_reserva DESC";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, pacienteId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearCita(rs));
                }
            }
        }
        return lista;
    }

    /**
     * Lista las citas activas o históricas pertenecientes a un asegurado buscando por DNI.
     */
    public List<Cita> listarPorDni(Connection conn, String dni) throws SQLException {
        List<Cita> lista = new ArrayList<>();
        if (dni == null || dni.trim().isEmpty()) return lista;

        String sql = SELECT_BASE + " WHERE p.dni = ? ORDER BY c.id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearCita(rs));
                }
            }
        }
        return lista;
    }

    /**
     * Busca una cita médica por su ID identificador.
     */
    public Cita buscarPorId(Connection conn, int id) throws SQLException {
        String sql = SELECT_BASE + " WHERE c.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearCita(rs);
                }
            }
        }
        return null;
    }

    /**
     * Busca una cita médica por su código de reserva generado.
     */
    public Cita buscarPorCodigo(Connection conn, String codigoCita) throws SQLException {
        if (codigoCita == null || codigoCita.trim().isEmpty()) {
            return null;
        }
        String limpio = codigoCita.toUpperCase().replace("CIT-", "").trim();
        try {
            int id = Integer.parseInt(limpio);
            return buscarPorId(conn, id);
        } catch (NumberFormatException e) {
            List<Cita> todas = listar(conn);
            for (Cita c : todas) {
                if (codigoCita.equalsIgnoreCase(c.getCodigoCita())) {
                    return c;
                }
            }
            return null;
        }
    }

    /**
     * Actualiza el estado de la cita médica (Pendiente, Confirmada, Atendida, Finalizada, Cancelada).
     */
    public boolean actualizarEstado(Connection conn, int id, String nuevoEstado) throws SQLException {
        String sql = "UPDATE citas SET estado = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizarEstado(nuevoEstado));
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Cancela la cita médica y libera de forma atómica el bloque de agenda a 'Disponible'.
     */
    public boolean cancelarCitaYLiberarAgenda(Connection conn, int id) throws SQLException {
        Cita c = buscarPorId(conn, id);
        if (c == null) return false;

        String sqlCita = "UPDATE citas SET estado = 'Cancelada' WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlCita)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }

        if (c.getAgendaId() > 0) {
            String sqlAgenda = "UPDATE agendas_medicas SET estado_disponibilidad = 'Disponible' WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlAgenda)) {
                ps.setInt(1, c.getAgendaId());
                ps.executeUpdate();
            }
        }
        return true;
    }

    /**
     * Actualiza la agenda de una cita reprogramada.
     */
    public boolean actualizarAgenda(Connection conn, int id, int nuevaAgendaId) throws SQLException {
        String sql = "UPDATE citas SET agenda_id = ?, estado = 'Pendiente' WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nuevaAgendaId);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Cita mapearCita(ResultSet rs) throws SQLException {
        Cita c = new Cita();
        int id = rs.getInt("id");
        c.setId(id);

        String pacIdStr = rs.getString("paciente_id");
        if (pacIdStr != null) {
            c.setPacienteId(UUID.fromString(pacIdStr));
        }
        c.setAgendaId(rs.getInt("agenda_id"));

        Timestamp ts = rs.getTimestamp("fecha_hora_reserva");
        if (ts != null) {
            c.setFechaHoraReserva(ts.toLocalDateTime());
            c.setFechaCreacion(ts.toLocalDateTime());
        }

        c.setEstado(rs.getString("estado"));
        c.setMotivoConsulta(rs.getString("motivo_consulta"));

        c.setPacienteDni(rs.getString("paciente_dni"));
        c.setPacienteNombre(rs.getString("paciente_nombre"));

        Date fCita = rs.getDate("fecha_cita");
        if (fCita != null) {
            c.setFechaCita(fCita.toLocalDate());
        }
        Time hCita = rs.getTime("hora_cita");
        if (hCita != null) {
            c.setHoraCita(hCita.toLocalTime());
        }

        String medIdStr = rs.getString("medico_id");
        if (medIdStr != null) {
            c.setMedicoId(UUID.fromString(medIdStr));
        }
        c.setMedicoNombre(rs.getString("medico_nombre"));
        c.setEspecialidadNombre(rs.getString("especialidad_nombre"));
        c.setConsultorio(rs.getString("consultorio"));

        c.setCodigoCita("CIT-" + String.format("%06d", id));
        return c;
    }

    private String normalizarEstado(String estado) {
        if (estado == null) return "Pendiente";
        String lower = estado.toLowerCase().trim();
        if (lower.contains("confirm")) return "Confirmada";
        if (lower.contains("cancel")) return "Cancelada";
        if (lower.contains("finaliz") || lower.contains("atend")) return "Atendida";
        if (lower.contains("atenci")) return "En atención";
        return "Pendiente";
    }
}
