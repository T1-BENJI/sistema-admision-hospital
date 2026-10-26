package com.hospital.controlador;

import com.google.common.base.Preconditions;
import com.hospital.dao.AgendaDAO;
import com.hospital.dao.CitaDAO;
import com.hospital.dao.EspecialidadDAO;
import com.hospital.dao.HistoriaClinicaDAO;
import com.hospital.dao.HistorialMedicoDAO;
import com.hospital.dao.NotificacionDAO;
import com.hospital.dao.PacienteDAO;
import com.hospital.modelo.AgendaMedica;
import com.hospital.modelo.Cita;
import com.hospital.modelo.DetalleHistoria;
import com.hospital.modelo.Especialidad;
import com.hospital.modelo.HistoriaClinica;
import com.hospital.modelo.HistorialMedico;
import com.hospital.modelo.Notificacion;
import com.hospital.modelo.Paciente;
import com.hospital.util.Conexion;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Controlador de Gestión de Citas Médicas, Agendamiento y Atención Clínica (BPMN Carril 3).
 * <p>
 * Responsabilidades (SRP):
 * <ul>
 *   <li>Coordinar transacciones ACID en JDBC puro para agendamiento, cancelación y atención médica.</li>
 *   <li>Controlar el aforo y cupos de atención médica en agendas hospitalarias.</li>
 *   <li>Gestionar la generación y despacho de notificaciones a pacientes.</li>
 *   <li>Registrar la historia clínica (Cabecera y Detalle de atención).</li>
 *   <li>Auditar operaciones con SLF4J y Logback.</li>
 * </ul>
 *
 * @author Sistema de Admisión Hospitalaria - UTP
 * @version 3.0
 */
public class CitaControlador {

    private static final Logger log = LoggerFactory.getLogger(CitaControlador.class);

    private final EspecialidadDAO especialidadDAO;
    private final AgendaDAO agendaDAO;
    private final CitaDAO citaDAO;
    private final PacienteDAO pacienteDAO;
    private final NotificacionDAO notificacionDAO;
    private final HistorialMedicoDAO historialMedicoDAO;
    private final HistoriaClinicaDAO historiaClinicaDAO;

    public CitaControlador() {
        this.especialidadDAO = new EspecialidadDAO();
        this.agendaDAO = new AgendaDAO();
        this.citaDAO = new CitaDAO();
        this.pacienteDAO = new PacienteDAO();
        this.notificacionDAO = new NotificacionDAO();
        this.historialMedicoDAO = new HistorialMedicoDAO();
        this.historiaClinicaDAO = new HistoriaClinicaDAO();
    }

    /**
     * Lista el catálogo de especialidades médicas activas.
     */
    public List<Especialidad> listarEspecialidades() throws SQLException {
        log.debug("Consultando catálogo de especialidades médicas...");
        try (Connection conn = Conexion.obtener()) {
            List<Especialidad> lista = especialidadDAO.listar(conn);
            log.info("Especialidades activas recuperadas: {}", lista.size());
            return lista;
        }
    }

    /**
     * Lista los horarios y bloques médicos disponibles con opción de filtrado.
     */
    public List<AgendaMedica> listarHorariosDisponibles(Integer idEspecialidad, LocalDate fecha) throws SQLException {
        log.debug("Consultando horarios disponibles (Especialidad: {}, Fecha: {})", idEspecialidad, fecha);
        try (Connection conn = Conexion.obtener()) {
            List<AgendaMedica> horarios = agendaDAO.listarDisponibles(conn, idEspecialidad, fecha);
            log.info("Bloques de agenda médica disponibles encontrados: {}", horarios.size());
            return horarios;
        }
    }

    /**
     * Habilita un nuevo cupo de atención médica en la agenda (Regla 4h).
     */
    public AgendaMedica habilitarCupoAgenda(UUID medicoId, int centroId, LocalDate fecha,
                                            LocalTime horaInicio, LocalTime horaFin, int cupoMaximo) throws SQLException {
        Preconditions.checkNotNull(medicoId, "El ID del médico no puede ser nulo.");
        Preconditions.checkNotNull(fecha, "La fecha del turno es obligatoria.");
        Preconditions.checkNotNull(horaInicio, "La hora de inicio es obligatoria.");
        Preconditions.checkNotNull(horaFin, "La hora de fin es obligatoria.");
        Preconditions.checkArgument(horaFin.isAfter(horaInicio),
                "La hora de fin debe ser estrictamente posterior a la hora de inicio.");

        log.info("Habilitando nuevo cupo en agenda médica para médico UUID {} el {} de {} a {}",
                medicoId, fecha, horaInicio, horaFin);

        try (Connection conn = Conexion.obtener()) {
            return agendaDAO.habilitarCupo(conn, medicoId, centroId, fecha, horaInicio, horaFin, cupoMaximo);
        }
    }

    /**
     * Lista todas las agendas para el módulo administrativo de programación médica.
     */
    public List<AgendaMedica> listarTodasLasAgendas(Integer centroId, Integer idEspecialidad, LocalDate fecha) throws SQLException {
        log.debug("Listando todas las agendas (Centro: {}, Especialidad: {}, Fecha: {})", centroId, idEspecialidad, fecha);
        try (Connection conn = Conexion.obtener()) {
            return agendaDAO.listarTodas(conn, centroId, idEspecialidad, fecha);
        }
    }

    /**
     * Agenda una nueva cita médica de manera transaccional y atómica:
     * 1. Verifica existencia del paciente.
     * 2. Bloquea atómicamente el cupo de la agenda médica.
     * 3. Registra la cita vinculada a la agenda y al paciente.
     * 4. Encola la notificación de confirmación.
     * 5. Confirma la transacción con commit().
     *
     * @param idPaciente Identificador UUID del paciente.
     * @param idMedico Identificador UUID del médico (opcional, inferido de la agenda).
     * @param idAgenda Identificador del bloque horario en agenda médica.
     * @param motivoConsulta Motivo de atención reportado.
     * @return Cita confirmada con datos enriquecidos.
     * @throws Exception Si ocurre un fallo de validación o concurrencia.
     */
    public Cita agendarCita(UUID idPaciente, UUID idMedico, int idAgenda, String motivoConsulta) throws Exception {
        Preconditions.checkNotNull(idPaciente, "El identificador del paciente no puede ser nulo.");
        Preconditions.checkArgument(idAgenda > 0, "El ID de la agenda debe ser un entero positivo.");

        log.info("Iniciando agendamiento transaccional de cita: Paciente UUID={}, Agenda ID={}", idPaciente, idAgenda);

        try (Connection conn = Conexion.obtener()) {
            conn.setAutoCommit(false);
            try {
                // 1. Validar paciente
                Paciente paciente = pacienteDAO.buscarPorId(conn, idPaciente);
                if (paciente == null) {
                    log.error("Agendamiento fallido: Paciente con ID {} no registrado.", idPaciente);
                    throw new IllegalArgumentException("No se encontró el paciente con ID: " + idPaciente);
                }

                // 2. Validar bloque de agenda
                AgendaMedica agenda = agendaDAO.buscarPorId(conn, idAgenda);
                if (agenda == null) {
                    log.error("Agendamiento fallido: El bloque de agenda ID {} no existe.", idAgenda);
                    throw new IllegalArgumentException("El horario médico seleccionado no existe.");
                }

                // 3. Bloqueo atómico condicional
                boolean ocupado = agendaDAO.ocupar(conn, idAgenda);
                if (!ocupado) {
                    log.warn("Conflicto de cupo: La agenda ID {} ya no tiene cupos disponibles.", idAgenda);
                    throw new IllegalStateException("El horario seleccionado ya fue reservado o no está disponible.");
                }

                // 4. Crear e insertar la Cita
                Cita nuevaCita = new Cita();
                nuevaCita.setPacienteId(idPaciente);
                nuevaCita.setAgendaId(idAgenda);
                nuevaCita.setMedicoId(agenda.getMedicoId());
                nuevaCita.setFechaHoraReserva(LocalDateTime.of(agenda.getFecha(), agenda.getHoraInicio()));
                nuevaCita.setMotivoConsulta(StringUtils.isNotBlank(motivoConsulta) ? motivoConsulta : "Consulta General");
                nuevaCita.setEstado("Pendiente");

                int idCita = citaDAO.insertar(conn, nuevaCita);
                nuevaCita.setId(idCita);

                // 5. Generar Notificación en cola
                String contacto = (paciente.getCorreo() != null && !paciente.getCorreo().isEmpty())
                        ? paciente.getCorreo()
                        : paciente.getTelefono();
                if (contacto == null || contacto.isEmpty()) {
                    contacto = "admision@hospital.com";
                }

                String mensajeNotif = String.format(
                        "¡Cita confirmada! Paciente: %s. Código: %s. Especialidad: %s. Fecha: %s %s. Consultorio: %s.",
                        paciente.getNombreCompleto(),
                        nuevaCita.getCodigoCita(),
                        agenda.getEspecialidadNombre() != null ? agenda.getEspecialidadNombre() : "General",
                        agenda.getFecha(),
                        agenda.getHoraInicio(),
                        agenda.getConsultorio() != null ? agenda.getConsultorio() : "A definir"
                );

                Notificacion notif = new Notificacion(idCita, "Correo", mensajeNotif);
                notif.setDestinatarioContacto(contacto);
                notificacionDAO.insertar(conn, notif);

                // 6. Commit transaccional
                conn.commit();
                log.info("Cita agendada exitosamente. ID: {}, Código: {}", idCita, nuevaCita.getCodigoCita());

                // Poblar datos enriquecidos para la respuesta
                nuevaCita.setPacienteNombre(paciente.getNombreCompleto());
                nuevaCita.setPacienteDni(paciente.getDni());
                nuevaCita.setMedicoNombre(agenda.getMedicoNombre());
                nuevaCita.setEspecialidadNombre(agenda.getEspecialidadNombre());
                nuevaCita.setConsultorio(agenda.getConsultorio());
                nuevaCita.setFechaCita(agenda.getFecha());
                nuevaCita.setHoraCita(agenda.getHoraInicio());

                return nuevaCita;
            } catch (Exception e) {
                conn.rollback();
                log.error("Transacción abortada al agendar cita: {}", e.getMessage());
                throw e;
            }
        }
    }

    /**
     * Sobrecarga de agendarCita cuando no se proporciona explícitamente el idMedico.
     */
    public Cita agendarCita(UUID idPaciente, int idAgenda, String motivoConsulta) throws Exception {
        return agendarCita(idPaciente, null, idAgenda, motivoConsulta);
    }

    /**
     * Cancela una cita médica existente, liberando el cupo de agenda y encolando notificación.
     */
    public boolean cancelarCita(int idCita, String motivo) throws Exception {
        Preconditions.checkArgument(idCita > 0, "El ID de cita debe ser un entero positivo.");
        log.info("Solicitando cancelación de cita ID: {}, Motivo: {}", idCita, motivo);

        try (Connection conn = Conexion.obtener()) {
            conn.setAutoCommit(false);
            try {
                Cita cita = citaDAO.buscarPorId(conn, idCita);
                if (cita == null) {
                    throw new IllegalArgumentException("No se encontró la cita médica con ID: " + idCita);
                }

                if ("Cancelada".equalsIgnoreCase(cita.getEstado())) {
                    throw new IllegalStateException("La cita ya se encuentra cancelada.");
                }

                // 1. Actualizar estado de la cita
                citaDAO.actualizarEstado(conn, idCita, "Cancelada");

                // 2. Liberar bloque de agenda
                agendaDAO.liberar(conn, cita.getAgendaId());

                // 3. Notificación de cancelación
                Paciente paciente = pacienteDAO.buscarPorId(conn, cita.getPacienteId());
                String contacto = (paciente != null && paciente.getCorreo() != null) ? paciente.getCorreo() : "admision@hospital.com";

                String mensaje = "Su cita con código " + cita.getCodigoCita() + " ha sido cancelada. Motivo: " + (motivo != null ? motivo : "Cancelación a solicitud del usuario.");
                Notificacion notif = new Notificacion(idCita, "Correo", mensaje);
                notif.setDestinatarioContacto(contacto);
                notificacionDAO.insertar(conn, notif);

                conn.commit();
                log.info("Cita ID {} cancelada exitosamente y cupo de agenda liberado.", idCita);
                return true;
            } catch (Exception e) {
                conn.rollback();
                log.error("Error al cancelar la cita ID {}: {}", idCita, e.getMessage());
                throw e;
            }
        }
    }

    /**
     * Reprograma una cita a un nuevo bloque de horario disponible.
     */
    public boolean reprogramarCita(int idCita, int nuevaAgendaId) throws Exception {
        Preconditions.checkArgument(idCita > 0, "El ID de la cita debe ser positivo.");
        Preconditions.checkArgument(nuevaAgendaId > 0, "El ID de la nueva agenda debe ser positivo.");
        log.info("Reprogramando cita ID {} hacia agenda ID {}", idCita, nuevaAgendaId);

        try (Connection conn = Conexion.obtener()) {
            conn.setAutoCommit(false);
            try {
                Cita cita = citaDAO.buscarPorId(conn, idCita);
                if (cita == null) {
                    throw new IllegalArgumentException("No se encontró la cita con ID: " + idCita);
                }

                AgendaMedica nuevaAgenda = agendaDAO.buscarPorId(conn, nuevaAgendaId);
                if (nuevaAgenda == null) {
                    throw new IllegalArgumentException("El nuevo bloque de agenda no existe.");
                }

                // 1. Liberar agenda anterior
                agendaDAO.liberar(conn, cita.getAgendaId());

                // 2. Ocupar nueva agenda
                boolean ocupado = agendaDAO.ocupar(conn, nuevaAgendaId);
                if (!ocupado) {
                    throw new IllegalStateException("El nuevo horario ya no está disponible.");
                }

                // 3. Actualizar cita
                citaDAO.actualizarAgenda(conn, idCita, nuevaAgendaId);

                // 4. Encolar notificación
                Paciente paciente = pacienteDAO.buscarPorId(conn, cita.getPacienteId());
                String contacto = (paciente != null && paciente.getCorreo() != null) ? paciente.getCorreo() : "admision@hospital.com";
                String mensaje = "Su cita " + cita.getCodigoCita() + " ha sido reprogramada para el " + nuevaAgenda.getFecha() + " a las " + nuevaAgenda.getHoraInicio() + ".";
                Notificacion notif = new Notificacion(idCita, "Correo", mensaje);
                notif.setDestinatarioContacto(contacto);
                notificacionDAO.insertar(conn, notif);

                conn.commit();
                log.info("Cita ID {} reprogramada exitosamente.", idCita);
                return true;
            } catch (Exception e) {
                conn.rollback();
                log.error("Fallo al reprogramar cita ID {}: {}", idCita, e.getMessage());
                throw e;
            }
        }
    }

    /**
     * Lista todas las citas médicas del hospital.
     */
    public List<Cita> listarCitas() throws SQLException {
        log.debug("Consultando listado de citas registradas.");
        try (Connection conn = Conexion.obtener()) {
            List<Cita> citas = citaDAO.listar(conn);
            log.info("Total de citas recuperadas: {}", citas.size());
            return citas;
        }
    }

    /**
     * Lista las últimas 10 citas ordenadas cronológicamente por creación (ID descendente) para el Dashboard.
     */
    public List<Cita> listarUltimas10Citas() throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return citaDAO.listarUltimas10(conn);
        }
    }

    /**
     * Lista las citas de un paciente buscando mediante su DNI.
     */
    public List<Cita> listarCitasPorDni(String dni) throws SQLException {
        if (StringUtils.isBlank(dni)) {
            return List.of();
        }
        log.debug("Consultando citas para DNI {}", dni);
        try (Connection conn = Conexion.obtener()) {
            Paciente paciente = pacienteDAO.buscarPorDni(conn, dni.trim());
            if (paciente == null) {
                log.info("No se encontró paciente con DNI {} para listar citas.", dni);
                return List.of();
            }
            return citaDAO.listarPorPaciente(conn, paciente.getId());
        }
    }

    /**
     * Lista las notificaciones pendientes de despacho.
     */
    public List<Notificacion> listarNotificacionesPendientes() throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return notificacionDAO.listarPendientes(conn);
        }
    }

    // =========================================================================
    // REQUERIMIENTO 1 & 3: MODELO HISTORIAS CLÍNICAS (Cabecera - Detalle)
    // =========================================================================

    public HistoriaClinica obtenerHistoriaClinicaPorDni(String dni) throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return historiaClinicaDAO.obtenerCabeceraPorDni(conn, dni);
        }
    }

    public HistoriaClinica obtenerOCrearHistoriaClinica(UUID pacienteId, String dni, String grupoSanguineo,
                                                         String alergias, String enfCronicas) throws SQLException {
        Preconditions.checkNotNull(pacienteId, "El ID del paciente es obligatorio.");
        Preconditions.checkArgument(StringUtils.isNotBlank(dni), "El DNI es obligatorio.");
        log.info("Asegurando cabecera de historia clínica para paciente DNI: {}", dni);
        try (Connection conn = Conexion.obtener()) {
            return historiaClinicaDAO.obtenerOCrearCabecera(conn, pacienteId, dni, grupoSanguineo, alergias, enfCronicas);
        }
    }

    public DetalleHistoria registrarDetalleHistoria(DetalleHistoria dh, UUID pacienteId, String dni) throws Exception {
        Preconditions.checkNotNull(dh, "El detalle de consulta no puede ser nulo.");
        log.info("Registrando atención médica persistente para paciente DNI: {}", dni);

        try (Connection conn = Conexion.obtener()) {
            conn.setAutoCommit(false);
            try {
                DetalleHistoria guardado = historiaClinicaDAO.registrarAtencionPersistente(conn, pacienteId, dni, dh);
                conn.commit();
                log.info("Atención médica registrada con ID {}", guardado.getId());
                return guardado;
            } catch (Exception e) {
                conn.rollback();
                log.error("Fallo al registrar atención médica: {}", e.getMessage());
                throw e;
            }
        }
    }

    public DetalleHistoria registrarDetalleHistoria(DetalleHistoria dh) throws Exception {
        Preconditions.checkNotNull(dh, "El detalle de consulta no puede ser nulo.");

        try (Connection conn = Conexion.obtener()) {
            conn.setAutoCommit(false);
            try {
                int idDetalle = historiaClinicaDAO.insertarDetalle(conn, dh);
                dh.setId(idDetalle);

                if (dh.getCitaId() != null && dh.getCitaId() > 0) {
                    citaDAO.actualizarEstado(conn, dh.getCitaId(), "Finalizada");
                    Cita cita = citaDAO.buscarPorId(conn, dh.getCitaId());
                    if (cita != null && cita.getAgendaId() > 0) {
                        agendaDAO.registrarAtencion(conn, cita.getAgendaId());
                    }
                }

                try {
                    HistorialMedico hm = new HistorialMedico();
                    hm.setMedicoId(dh.getMedicoId());
                    hm.setCitaId(dh.getCitaId());
                    hm.setFechaAtencion(dh.getFechaAtencion());
                    hm.setMotivoConsulta(dh.getMotivoConsulta());
                    hm.setDiagnostico(dh.getDiagnostico());
                    hm.setTratamiento(dh.getTratamiento());
                    hm.setRecetaIndicaciones(dh.getRecetaIndicaciones());
                    hm.setRequiereDerivacion(dh.isRequiereDerivacion());
                    hm.setEspecialidadDerivada(dh.getEspecialidadDerivada());
                    HistoriaClinica hc = historiaClinicaDAO.obtenerCabeceraPorId(conn, dh.getHistoriaId());
                    if (hc != null) {
                        hm.setPacienteId(hc.getPacienteId());
                        historialMedicoDAO.insertar(conn, hm);
                    }
                } catch (Exception exCompat) {
                    log.debug("Aviso de sincronización retrocompatible: {}", exCompat.getMessage());
                }

                conn.commit();
                return dh;
            } catch (Exception e) {
                conn.rollback();
                log.error("Error al registrar detalle clínico: {}", e.getMessage());
                throw e;
            }
        }
    }

    public List<DetalleHistoria> listarDetallesPorDni(String dni) throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return historiaClinicaDAO.listarDetallesPorDni(conn, dni);
        }
    }

    public List<Map<String, Object>> obtenerDiagnosticosFrecuentes(String periodo) throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return historiaClinicaDAO.obtenerDiagnosticosFrecuentes(conn, periodo);
        }
    }

    public HistorialMedico registrarAtencionMedica(HistorialMedico hm) throws Exception {
        Preconditions.checkNotNull(hm, "La ficha médica de atención no puede ser nula.");
        Preconditions.checkNotNull(hm.getPacienteId(), "El ID del paciente es obligatorio para el historial médico.");

        try (Connection conn = Conexion.obtener()) {
            conn.setAutoCommit(false);
            try {
                int idHistorial = historialMedicoDAO.insertar(conn, hm);
                hm.setId(idHistorial);

                if (hm.getCitaId() != null && hm.getCitaId() > 0) {
                    citaDAO.actualizarEstado(conn, hm.getCitaId(), "Finalizada");
                    Cita c = citaDAO.buscarPorId(conn, hm.getCitaId());
                    if (c != null && c.getAgendaId() > 0) {
                        agendaDAO.registrarAtencion(conn, c.getAgendaId());
                    }
                }

                conn.commit();
                return hm;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public List<HistorialMedico> listarHistorialPorPaciente(UUID pacienteId) throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return historialMedicoDAO.listarPorPaciente(conn, pacienteId);
        }
    }

    public List<HistorialMedico> listarHistorialPorDni(String dni) throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return historialMedicoDAO.listarPorDni(conn, dni);
        }
    }
}
