package com.hospital.dao;

import com.hospital.modelo.Medico;
import com.hospital.modelo.Usuario;
import com.hospital.util.Conexion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Data Access Object para la gestión y alta de personal médico.
 * Implementa persistencia y control transaccional (commit/rollback)
 * sobre las tablas 'usuarios' (rol Médico) y 'medicos' en Supabase / PostgreSQL.
 */
public class MedicoDAO {

    private static final String SELECT_BASE =
        "SELECT m.usuario_id, m.especialidad_id, m.numero_colegiatura, u.fecha_registro, " +
        "       u.nombre, u.apellidos, u.correo, u.telefono, u.estado_activo, " +
        "       e.nombre AS especialidad_nombre " +
        "FROM medicos m " +
        "JOIN usuarios u ON m.usuario_id = u.id " +
        "LEFT JOIN especialidades e ON m.especialidad_id = e.id ";

    public MedicoDAO() {
    }

    /**
     * Registra un nuevo médico dentro de una transacción JDBC con commit/rollback:
     * 1. Inserta en la tabla 'usuarios' con rol 2 (Médico).
     * 2. Inserta en la tabla 'medicos' enlazado por 'usuario_id' y con su CMP y especialidad.
     *
     * @param conn Conexión JDBC activa
     * @param usuario Datos del usuario institucional
     * @param medico Datos profesionales del médico (CMP, Especialidad)
     * @return UUID generado y asignado al médico
     * @throws SQLException Si ocurre algún error en la transacción (aplica rollback automático)
     */
    public UUID registrarMedico(Connection conn, Usuario usuario, Medico medico) throws SQLException {
        if (usuario == null || medico == null) {
            throw new IllegalArgumentException("Usuario y Medico no pueden ser nulos para el registro.");
        }

        UUID usuarioId = usuario.getId() != null ? usuario.getId() :
                         (medico.getUsuarioId() != null ? medico.getUsuarioId() : UUID.randomUUID());
        usuario.setId(usuarioId);
        medico.setUsuarioId(usuarioId);

        // Desglosar nombres y apellidos si vienen unificados
        String completo = (usuario.getNombreCompleto() != null && !usuario.getNombreCompleto().trim().isEmpty())
                ? usuario.getNombreCompleto().trim()
                : (medico.getNombreCompleto() != null ? medico.getNombreCompleto().trim() : "Dr. Médico Especialista");

        String[] partes = completo.split(" ", 2);
        String nombre = partes.length > 0 && !partes[0].isEmpty() ? partes[0] : "Médico";
        String apellidos = partes.length > 1 && !partes[1].isEmpty() ? partes[1] : "Colegiado";

        String correo = usuario.getCorreo() != null && !usuario.getCorreo().trim().isEmpty()
                ? usuario.getCorreo().trim().toLowerCase()
                : (medico.getCorreo() != null ? medico.getCorreo().trim().toLowerCase() : ("medico_" + usuarioId.toString().substring(0, 8) + "@essalud.gob.pe"));

        String pass = usuario.getPasswordHash() != null && !usuario.getPasswordHash().trim().isEmpty()
                ? usuario.getPasswordHash().trim()
                : "Medico2026!";

        String telefono = usuario.getTelefono() != null ? usuario.getTelefono().trim()
                        : (medico.getTelefono() != null ? medico.getTelefono().trim() : "979000000");

        int rolId = usuario.getIdRol() > 0 ? usuario.getIdRol() : 2; // 2 = Rol Médico

        String cmp = medico.getCmp() != null && !medico.getCmp().trim().isEmpty()
                ? medico.getCmp().trim()
                : (medico.getNumeroColegiatura() != null ? medico.getNumeroColegiatura().trim() : ("CMP-" + (int)(Math.random() * 89999 + 10000)));

        int especialidadId = medico.getIdEspecialidad() > 0 ? medico.getIdEspecialidad() : 1;

        boolean originalAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);

            // 1. Inserción en tabla 'usuarios'
            String sqlUsuario = "INSERT INTO usuarios (id, rol_id, nombre, apellidos, correo, password_hash, telefono, estado_activo) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement psU = conn.prepareStatement(sqlUsuario)) {
                psU.setObject(1, usuarioId);
                psU.setInt(2, rolId);
                psU.setString(3, nombre);
                psU.setString(4, apellidos);
                psU.setString(5, correo);
                psU.setString(6, pass);
                psU.setString(7, telefono);
                psU.setBoolean(8, usuario.isActivo());
                psU.executeUpdate();
            }

            // 2. Inserción en tabla 'medicos' referenciando usuario_id
            String sqlMedico = "INSERT INTO medicos (usuario_id, especialidad_id, numero_colegiatura) " +
                               "VALUES (?, ?, ?)";
            try (PreparedStatement psM = conn.prepareStatement(sqlMedico)) {
                psM.setObject(1, usuarioId);
                psM.setInt(2, especialidadId);
                psM.setString(3, cmp);
                psM.executeUpdate();
            }

            // 3. Automatización de Agenda: Generar bloques iniciales de 4h (08:00 - 12:00) para los siguientes 7 días hábiles
            try {
                generarAgendasIniciales(conn, usuarioId, 1);
            } catch (SQLException eAg) {
                // Registro de advertencia sin interrumpir si la tabla ya cuenta con restricciones adicionales
                System.err.println("Nota al generar agendas iniciales: " + eAg.getMessage());
            }

            // Confirmar transacción atómica
            conn.commit();
            return usuarioId;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    /**
     * Genera automáticamente bloques de disponibilidad iniciales ('Disponible') de 4 horas (08:00 - 12:00)
     * para los siguientes 7 días hábiles en el hospital principal (centro_id: 1),
     * garantizando que el médico aparezca de inmediato en la oferta web.
     *
     * @param conn Conexión JDBC activa
     * @param medicoId UUID del médico
     * @param centroId ID del centro asistencial principal
     * @return Cantidad de agendas generadas
     * @throws SQLException Si ocurre un error al persistir los bloques
     */
    public int generarAgendasIniciales(Connection conn, UUID medicoId, int centroId) throws SQLException {
        String sql = "INSERT INTO agendas_medicas (medico_id, centro_id, fecha, hora_inicio, hora_fin, estado_disponibilidad, cupo_maximo, pacientes_atendidos) " +
                     "VALUES (?, ?, ?, '08:00:00', '12:00:00', 'Disponible', 16, 0)";
        int insertados = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            java.time.LocalDate fecha = java.time.LocalDate.now().plusDays(1);
            int diasHabiles = 0;
            while (diasHabiles < 7) {
                if (fecha.getDayOfWeek() != java.time.DayOfWeek.SUNDAY) {
                    ps.setObject(1, medicoId);
                    ps.setInt(2, centroId > 0 ? centroId : 1);
                    ps.setDate(3, java.sql.Date.valueOf(fecha));
                    ps.addBatch();
                    diasHabiles++;
                }
                fecha = fecha.plusDays(1);
            }
            int[] res = ps.executeBatch();
            insertados = res.length;
        }
        return insertados;
    }

    /**
     * Sobrecarga de conveniencia que obtiene la conexión gestionada y ejecuta el registro transaccional.
     */
    public UUID registrarMedico(Usuario usuario, Medico medico) throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return registrarMedico(conn, usuario, medico);
        }
    }

    /**
     * Lista todos los médicos registrados en el hospital ordenados por nombre.
     */
    public List<Medico> listarMedicos(Connection conn) throws SQLException {
        List<Medico> lista = new ArrayList<>();
        String sql = SELECT_BASE + "ORDER BY u.nombre ASC, u.apellidos ASC";

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearMedico(rs));
            }
        }
        return lista;
    }

    /**
     * Sobrecarga de conveniencia para listar médicos con conexión gestionada.
     */
    public List<Medico> listarMedicos() throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return listarMedicos(conn);
        }
    }

    /**
     * Busca un médico por su identificador único UUID (usuario_id).
     */
    public Medico buscarPorId(Connection conn, UUID usuarioId) throws SQLException {
        String sql = SELECT_BASE + "WHERE m.usuario_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearMedico(rs);
                }
            }
        }
        return null;
    }

    /**
     * Busca un médico por su número de colegiatura (CMP).
     */
    public Medico buscarPorCmp(Connection conn, String cmp) throws SQLException {
        if (cmp == null || cmp.trim().isEmpty()) {
            return null;
        }
        String sql = SELECT_BASE + "WHERE LOWER(m.numero_colegiatura) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cmp.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearMedico(rs);
                }
            }
        }
        return null;
    }

    /**
     * Verifica si ya existe un médico registrado con el CMP proporcionado.
     */
    public boolean existeCmp(Connection conn, String cmp) throws SQLException {
        if (cmp == null || cmp.trim().isEmpty()) {
            return false;
        }
        String sql = "SELECT 1 FROM medicos WHERE LOWER(numero_colegiatura) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cmp.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Verifica si ya existe un usuario con el correo institucional.
     */
    public boolean existeCorreo(Connection conn, String correo) throws SQLException {
        if (correo == null || correo.trim().isEmpty()) {
            return false;
        }
        String sql = "SELECT 1 FROM usuarios WHERE LOWER(correo) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, correo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Medico mapearMedico(ResultSet rs) throws SQLException {
        Medico m = new Medico();
        String idStr = rs.getString("usuario_id");
        if (idStr != null) {
            UUID id = UUID.fromString(idStr);
            m.setUsuarioId(id);
            m.setId(id);
        }
        m.setIdEspecialidad(rs.getInt("especialidad_id"));
        String cmp = rs.getString("numero_colegiatura");
        m.setCmp(cmp);
        m.setNumeroColegiatura(cmp);

        Timestamp ts = rs.getTimestamp("fecha_registro");
        if (ts != null) {
            m.setFechaRegistro(ts.toLocalDateTime());
        }

        String nom = rs.getString("nombre");
        String ape = rs.getString("apellidos");
        String nombreCompleto = ((nom != null ? nom : "") + " " + (ape != null ? ape : "")).trim();
        m.setNombreCompleto(nombreCompleto.isEmpty() ? "Dr. Médico Especialista" : ("Dr(a). " + nombreCompleto));

        m.setCorreo(rs.getString("correo"));
        m.setTelefono(rs.getString("telefono"));
        m.setEspecialidadNombre(rs.getString("especialidad_nombre") != null ? rs.getString("especialidad_nombre") : "Medicina General");
        m.setConsultorio("Consultorio General");

        return m;
    }
}
