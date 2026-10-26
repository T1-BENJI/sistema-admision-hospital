package com.hospital.modelo;

import com.google.common.base.Preconditions;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Entidad de dominio que representa un bloque horario o turno programado en la agenda de un médico.
 * Mapea a la tabla 'agendas_medicas' en PostgreSQL/Supabase.
 * <p>
 * Reglas de negocio y consideraciones de integridad:
 * <ul>
 *   <li>La hora de fin del turno médico debe ser estrictamente posterior a la hora de inicio (validado con Google Guava).</li>
 *   <li>Control de aforo y cupo de atención hospitalaria (Requerimiento 4).</li>
 *   <li>Validación del rango reglamentario mínimo de 4 horas (240 minutos) según normativa del sector salud.</li>
 * </ul>
 *
 * @author Sistema de Admisión Hospitalaria - UTP
 * @version 3.0
 */
public class AgendaMedica {

    private int id;
    private UUID medicoId;
    private LocalDate fecha;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private String estadoDisponibilidad;
    private Integer centroId;
    private LocalDateTime fechaCreacion;

    // Control de cupos y aforo hospitalario
    private int pacientesAtendidos;
    private int cupoMaximo;

    // Campos enriquecidos para consultas y reportes
    private String medicoNombre;
    private String especialidadNombre;
    private String consultorio;

    /**
     * Constructor por defecto con configuración estándar de disponibilidad.
     */
    public AgendaMedica() {
        this.estadoDisponibilidad = "Disponible";
        this.pacientesAtendidos = 0;
        this.cupoMaximo = 15;
    }

    /**
     * Constructor con validación defensiva de rango horario.
     */
    public AgendaMedica(UUID medicoId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {
        this();
        this.medicoId = medicoId;
        this.fecha = fecha;
        setHorario(horaInicio, horaFin);
    }

    /**
     * Constructor completo para persistencia.
     */
    public AgendaMedica(int id, UUID medicoId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                        String estadoDisponibilidad, LocalDateTime fechaCreacion) {
        this.id = id;
        this.medicoId = medicoId;
        this.fecha = fecha;
        setHorario(horaInicio, horaFin);
        this.estadoDisponibilidad = estadoDisponibilidad;
        this.fechaCreacion = fechaCreacion;
        this.pacientesAtendidos = 0;
        this.cupoMaximo = 15;
    }

    /**
     * Constructor con parametrización de cupos y atención.
     */
    public AgendaMedica(int id, UUID medicoId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                        String estadoDisponibilidad, int pacientesAtendidos, int cupoMaximo) {
        this.id = id;
        this.medicoId = medicoId;
        this.fecha = fecha;
        setHorario(horaInicio, horaFin);
        this.estadoDisponibilidad = estadoDisponibilidad;
        this.pacientesAtendidos = Math.max(0, pacientesAtendidos);
        this.cupoMaximo = cupoMaximo > 0 ? cupoMaximo : 15;
        this.fechaCreacion = LocalDateTime.now();
    }

    /**
     * Establece y valida atómicamente el rango de horas de inicio y fin.
     *
     * @param horaInicio Hora de inicio de atención médica.
     * @param horaFin Hora de finalización del bloque médico.
     * @throws IllegalArgumentException si la hora de fin es menor o igual a la hora de inicio.
     */
    public final void setHorario(LocalTime horaInicio, LocalTime horaFin) {
        if (horaInicio != null && horaFin != null) {
            Preconditions.checkArgument(horaFin.isAfter(horaInicio),
                    "La hora de fin de la agenda médica (%s) debe ser estrictamente posterior a la hora de inicio (%s).",
                    horaFin, horaInicio);
        }
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    /**
     * Valida que el turno cumpla con el rango mínimo reglamentario en horas.
     *
     * @param horasMinimas Número mínimo de horas exigidas.
     * @return true si cumple o supera el rango mínimo.
     */
    public boolean tieneRangoMinimoHoras(long horasMinimas) {
        if (horaInicio == null || horaFin == null) {
            return false;
        }
        long minutos = Duration.between(horaInicio, horaFin).toMinutes();
        return minutos >= (horasMinimas * 60);
    }

    /**
     * Valida el rango reglamentario mínimo de 4 horas según normativa hospitalaria (Regla 4h: 240 min).
     */
    public boolean tieneRangoMinimoCuatroHoras() {
        return tieneRangoMinimoHoras(4);
    }

    /**
     * Valida el rango reglamentario (retrocompatibilidad).
     */
    public boolean tieneRangoMinimoDosHoras() {
        return tieneRangoMinimoCuatroHoras();
    }

    /**
     * Verifica si la agenda aún cuenta con cupos libres para registrar citas.
     */
    public boolean tieneCupoDisponible() {
        return "Disponible".equalsIgnoreCase(estadoDisponibilidad) && (pacientesAtendidos < cupoMaximo);
    }

    /**
     * Calcula los cupos libres restantes.
     */
    public int getCuposRestantes() {
        return Math.max(0, cupoMaximo - pacientesAtendidos);
    }

    /**
     * Incrementa el contador de pacientes atendidos y actualiza el estado si se colma el cupo.
     */
    public void registrarPacienteAtendido() {
        this.pacientesAtendidos++;
        if (this.pacientesAtendidos >= this.cupoMaximo) {
            this.estadoDisponibilidad = "Ocupado";
        }
    }

    /**
     * Calcula la duración total del bloque médico en minutos.
     */
    public long getDuracionEnMinutos() {
        Preconditions.checkState(horaInicio != null && horaFin != null, "Las horas de inicio y fin deben estar definidas.");
        Preconditions.checkArgument(horaFin.isAfter(horaInicio), "La hora de fin debe ser posterior a la hora de inicio.");
        return Duration.between(horaInicio, horaFin).toMinutes();
    }

    // Getters y Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getIdAgenda() {
        return id;
    }

    public void setIdAgenda(int idAgenda) {
        this.id = idAgenda;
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

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        if (horaInicio != null && this.horaFin != null) {
            Preconditions.checkArgument(this.horaFin.isAfter(horaInicio),
                    "La hora de inicio (%s) debe ser anterior a la hora de fin (%s).", horaInicio, this.horaFin);
        }
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        if (this.horaInicio != null && horaFin != null) {
            Preconditions.checkArgument(horaFin.isAfter(this.horaInicio),
                    "La hora de fin de la agenda médica (%s) debe ser estrictamente posterior a la hora de inicio (%s).",
                    horaFin, this.horaInicio);
        }
        this.horaFin = horaFin;
    }

    public String getEstadoDisponibilidad() {
        return estadoDisponibilidad;
    }

    public void setEstadoDisponibilidad(String estadoDisponibilidad) {
        this.estadoDisponibilidad = estadoDisponibilidad;
    }

    public String getEstado() {
        return estadoDisponibilidad;
    }

    public void setEstado(String estado) {
        this.estadoDisponibilidad = estado;
    }

    public Integer getCentroId() {
        return centroId;
    }

    public void setCentroId(Integer centroId) {
        this.centroId = centroId;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public int getPacientesAtendidos() {
        return pacientesAtendidos;
    }

    public void setPacientesAtendidos(int pacientesAtendidos) {
        this.pacientesAtendidos = pacientesAtendidos;
    }

    public int getCupoMaximo() {
        return cupoMaximo;
    }

    public void setCupoMaximo(int cupoMaximo) {
        this.cupoMaximo = cupoMaximo;
    }

    public String getMedicoNombre() {
        return medicoNombre;
    }

    public void setMedicoNombre(String medicoNombre) {
        this.medicoNombre = medicoNombre;
    }

    public String getEspecialidadNombre() {
        return especialidadNombre;
    }

    public void setEspecialidadNombre(String especialidadNombre) {
        this.especialidadNombre = especialidadNombre;
    }

    public String getConsultorio() {
        return consultorio;
    }

    public void setConsultorio(String consultorio) {
        this.consultorio = consultorio;
    }

    @Override
    public String toString() {
        return "AgendaMedica{" +
                "id=" + id +
                ", medicoId=" + medicoId +
                ", fecha=" + fecha +
                ", horario=" + horaInicio + " - " + horaFin +
                ", atendidos=" + pacientesAtendidos + "/" + cupoMaximo +
                ", estado='" + estadoDisponibilidad + '\'' +
                '}';
    }
}
