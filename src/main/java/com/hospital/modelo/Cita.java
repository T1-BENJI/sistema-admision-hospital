package com.hospital.modelo;

import com.google.common.base.Preconditions;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

/**
 * Entidad de dominio que modela una Cita Médica programada en el sistema hospitalario.
 * Mapea a la tabla 'citas' en PostgreSQL/Supabase y se asocia a un paciente y bloque de agenda médica.
 * <p>
 * Incluye consideraciones de seguridad:
 * <ul>
 *   <li>Validación con Google Guava ({@link Preconditions}) de estados admisibles e identificadores obligatorios.</li>
 *   <li>Sanitización de campos abiertos (motivo de consulta, códigos) con Apache Commons para prevenir inyecciones.</li>
 *   <li>Cumplimiento estricto del Principio de Responsabilidad Única (SRP).</li>
 * </ul>
 *
 * @author Sistema de Admisión Hospitalaria - UTP
 * @version 3.0
 */
public class Cita {

    private static final Set<String> ESTADOS_PERMITIDOS = Set.of(
            "PENDIENTE", "CONFIRMADA", "ATENDIDA", "FINALIZADA", "CANCELADA"
    );

    private int id;
    private UUID pacienteId;
    private int agendaId;
    private LocalDateTime fechaHoraReserva;
    private String estado;
    private String motivoConsulta;

    // Campos enriquecidos para consultas optimizadas, reportes y exportación
    private String codigoCita;
    private UUID medicoId;
    private LocalDate fechaCita;
    private LocalTime horaCita;
    private String pacienteNombre;
    private String pacienteDni;
    private String medicoNombre;
    private String especialidadNombre;
    private String consultorio;
    private LocalDateTime fechaCreacion;

    /**
     * Constructor por defecto para instancias no inicializadas o mapeo DAO.
     */
    public Cita() {
        this.estado = "Pendiente";
    }

    /**
     * Constructor para registro inicial de reserva de cita.
     *
     * @param pacienteId UUID del paciente.
     * @param agendaId Identificador del bloque de agenda médica.
     * @param motivoConsulta Motivo clínico que justifica la cita.
     */
    public Cita(UUID pacienteId, int agendaId, String motivoConsulta) {
        setPacienteId(pacienteId);
        setAgendaId(agendaId);
        setMotivoConsulta(motivoConsulta);
        this.estado = "Pendiente";
        this.fechaHoraReserva = LocalDateTime.now();
    }

    /**
     * Constructor completo para persistencia y reconstrucción desde base de datos.
     */
    public Cita(int id, UUID pacienteId, int agendaId, LocalDateTime fechaHoraReserva, String estado, String motivoConsulta) {
        this.id = id;
        setPacienteId(pacienteId);
        setAgendaId(agendaId);
        this.fechaHoraReserva = fechaHoraReserva;
        setEstado(estado);
        setMotivoConsulta(motivoConsulta);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getIdCita() {
        return id;
    }

    public void setIdCita(int idCita) {
        this.id = idCita;
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    /**
     * Establece el UUID del paciente validando que no sea nulo.
     */
    public void setPacienteId(UUID pacienteId) {
        Preconditions.checkNotNull(pacienteId, "El ID del paciente no puede ser nulo.");
        this.pacienteId = pacienteId;
    }

    public UUID getIdPaciente() {
        return pacienteId;
    }

    public void setIdPaciente(UUID idPaciente) {
        setPacienteId(idPaciente);
    }

    public int getAgendaId() {
        return agendaId;
    }

    /**
     * Establece el ID de agenda médica validando que sea mayor a 0.
     */
    public void setAgendaId(int agendaId) {
        Preconditions.checkArgument(agendaId > 0, "El ID del bloque de agenda debe ser un entero positivo.");
        this.agendaId = agendaId;
    }

    public int getIdAgenda() {
        return agendaId;
    }

    public void setIdAgenda(int idAgenda) {
        setAgendaId(idAgenda);
    }

    public LocalDateTime getFechaHoraReserva() {
        return fechaHoraReserva;
    }

    public void setFechaHoraReserva(LocalDateTime fechaHoraReserva) {
        this.fechaHoraReserva = fechaHoraReserva;
    }

    public String getEstado() {
        return estado;
    }

    /**
     * Establece y valida el estado del ciclo de vida de la cita hospitalaria.
     *
     * @param estado Estado de la cita (Pendiente, Confirmada, Atendida, Finalizada, Cancelada).
     * @throws IllegalArgumentException si el estado es nulo, vacío o no pertenece al catálogo válido.
     */
    public void setEstado(String estado) {
        Preconditions.checkArgument(StringUtils.isNotBlank(estado), "El estado de la cita no puede ser nulo ni vacío.");
        String estadoLimpio = StringUtils.strip(estado);
        Preconditions.checkArgument(ESTADOS_PERMITIDOS.contains(estadoLimpio.toUpperCase()),
                "Estado de cita inválido: '%s'. Estados admitidos: %s", estadoLimpio, ESTADOS_PERMITIDOS);
        this.estado = estadoLimpio;
    }

    public String getMotivoConsulta() {
        return motivoConsulta;
    }

    /**
     * Establece y sanea el motivo de consulta contra inyecciones y etiquetas HTML no deseadas.
     *
     * @param motivoConsulta Detalle ingresado por el paciente o personal de admisión.
     * @throws IllegalArgumentException si el motivo de consulta está vacío.
     */
    public void setMotivoConsulta(String motivoConsulta) {
        Preconditions.checkArgument(StringUtils.isNotBlank(motivoConsulta), "El motivo de consulta no puede estar vacío.");
        this.motivoConsulta = StringEscapeUtils.escapeHtml4(StringUtils.strip(motivoConsulta));
    }

    public String getCodigoCita() {
        if (StringUtils.isNotBlank(codigoCita)) {
            return codigoCita;
        }
        return "CIT-" + String.format("%06d", id);
    }

    public void setCodigoCita(String codigoCita) {
        this.codigoCita = StringUtils.isNotBlank(codigoCita) ? StringUtils.strip(codigoCita) : null;
    }

    public UUID getMedicoId() {
        return medicoId;
    }

    public void setMedicoId(UUID medicoId) {
        this.medicoId = medicoId;
    }

    public UUID getIdMedico() {
        return medicoId;
    }

    public void setIdMedico(UUID idMedico) {
        this.medicoId = idMedico;
    }

    public LocalDate getFechaCita() {
        return fechaCita != null ? fechaCita : (fechaHoraReserva != null ? fechaHoraReserva.toLocalDate() : null);
    }

    public void setFechaCita(LocalDate fechaCita) {
        this.fechaCita = fechaCita;
    }

    public LocalTime getHoraCita() {
        return horaCita != null ? horaCita : (fechaHoraReserva != null ? fechaHoraReserva.toLocalTime() : null);
    }

    public void setHoraCita(LocalTime horaCita) {
        this.horaCita = horaCita;
    }

    public String getPacienteNombre() {
        return pacienteNombre;
    }

    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = StringUtils.isNotBlank(pacienteNombre)
                ? StringEscapeUtils.escapeHtml4(StringUtils.strip(pacienteNombre))
                : null;
    }

    public String getPacienteDni() {
        return pacienteDni;
    }

    public void setPacienteDni(String pacienteDni) {
        if (StringUtils.isNotBlank(pacienteDni)) {
            String limpio = StringUtils.strip(pacienteDni);
            Preconditions.checkArgument(limpio.matches("\\d{8}"),
                    "El DNI del paciente debe contener 8 dígitos numéricos.");
            this.pacienteDni = limpio;
        } else {
            this.pacienteDni = null;
        }
    }

    public String getMedicoNombre() {
        return medicoNombre;
    }

    public void setMedicoNombre(String medicoNombre) {
        this.medicoNombre = StringUtils.isNotBlank(medicoNombre)
                ? StringEscapeUtils.escapeHtml4(StringUtils.strip(medicoNombre))
                : null;
    }

    public String getEspecialidadNombre() {
        return especialidadNombre;
    }

    public void setEspecialidadNombre(String especialidadNombre) {
        this.especialidadNombre = StringUtils.isNotBlank(especialidadNombre)
                ? StringEscapeUtils.escapeHtml4(StringUtils.strip(especialidadNombre))
                : null;
    }

    public String getConsultorio() {
        return consultorio;
    }

    public void setConsultorio(String consultorio) {
        this.consultorio = StringUtils.isNotBlank(consultorio)
                ? StringEscapeUtils.escapeHtml4(StringUtils.strip(consultorio))
                : null;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion != null ? fechaCreacion : fechaHoraReserva;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    @Override
    public String toString() {
        return "Cita{" +
                "id=" + id +
                ", codigoCita='" + getCodigoCita() + '\'' +
                ", pacienteId=" + pacienteId +
                ", paciente='" + pacienteNombre + '\'' +
                ", medico='" + medicoNombre + '\'' +
                ", especialidad='" + especialidadNombre + '\'' +
                ", estado='" + estado + '\'' +
                '}';
    }
}
