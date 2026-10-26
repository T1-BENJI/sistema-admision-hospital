package com.hospital.modelo;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad que representa la ficha médica y registro clínico de atención.
 * Mapea directamente a la tabla 'historial_medico' en Supabase.
 */
public class HistorialMedico {

    private int id;
    private UUID pacienteId;
    private UUID medicoId;
    private Integer citaId;
    private LocalDateTime fechaAtencion;
    private String motivoConsulta;
    private String diagnostico;
    private String tratamiento;
    private String recetaIndicaciones;
    private boolean requiereDerivacion;
    private String especialidadDerivada;

    // Campos enriquecidos para visualización clínica y reportes
    private String pacienteNombre;
    private String pacienteDni;
    private String antecedentesBase;
    private String medicoNombre;
    private String especialidadNombre;

    public HistorialMedico() {
        this.fechaAtencion = LocalDateTime.now();
        this.requiereDerivacion = false;
    }

    public HistorialMedico(UUID pacienteId, UUID medicoId, Integer citaId,
                           String motivoConsulta, String diagnostico, String tratamiento,
                           String recetaIndicaciones, boolean requiereDerivacion, String especialidadDerivada) {
        this.pacienteId = pacienteId;
        this.medicoId = medicoId;
        this.citaId = citaId;
        this.fechaAtencion = LocalDateTime.now();
        this.motivoConsulta = motivoConsulta;
        this.diagnostico = diagnostico;
        this.tratamiento = tratamiento;
        this.recetaIndicaciones = recetaIndicaciones;
        this.requiereDerivacion = requiereDerivacion;
        this.especialidadDerivada = especialidadDerivada;
    }

    public HistorialMedico(int id, UUID pacienteId, UUID medicoId, Integer citaId,
                           LocalDateTime fechaAtencion, String motivoConsulta, String diagnostico,
                           String tratamiento, String recetaIndicaciones, boolean requiereDerivacion,
                           String especialidadDerivada) {
        this.id = id;
        this.pacienteId = pacienteId;
        this.medicoId = medicoId;
        this.citaId = citaId;
        this.fechaAtencion = fechaAtencion;
        this.motivoConsulta = motivoConsulta;
        this.diagnostico = diagnostico;
        this.tratamiento = tratamiento;
        this.recetaIndicaciones = recetaIndicaciones;
        this.requiereDerivacion = requiereDerivacion;
        this.especialidadDerivada = especialidadDerivada;
    }

    // Getters y Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    public void setPacienteId(UUID pacienteId) {
        this.pacienteId = pacienteId;
    }

    public UUID getMedicoId() {
        return medicoId;
    }

    public void setMedicoId(UUID medicoId) {
        this.medicoId = medicoId;
    }

    public Integer getCitaId() {
        return citaId;
    }

    public void setCitaId(Integer citaId) {
        this.citaId = citaId;
    }

    public LocalDateTime getFechaAtencion() {
        return fechaAtencion;
    }

    public void setFechaAtencion(LocalDateTime fechaAtencion) {
        this.fechaAtencion = fechaAtencion;
    }

    public String getMotivoConsulta() {
        return motivoConsulta;
    }

    public void setMotivoConsulta(String motivoConsulta) {
        this.motivoConsulta = motivoConsulta;
    }

    public String getDiagnostico() {
        return diagnostico;
    }

    public void setDiagnostico(String diagnostico) {
        this.diagnostico = diagnostico;
    }

    public String getTratamiento() {
        return tratamiento;
    }

    public void setTratamiento(String tratamiento) {
        this.tratamiento = tratamiento;
    }

    public String getRecetaIndicaciones() {
        return recetaIndicaciones;
    }

    public void setRecetaIndicaciones(String recetaIndicaciones) {
        this.recetaIndicaciones = recetaIndicaciones;
    }

    public boolean isRequiereDerivacion() {
        return requiereDerivacion;
    }

    public void setRequiereDerivacion(boolean requiereDerivacion) {
        this.requiereDerivacion = requiereDerivacion;
    }

    public String getEspecialidadDerivada() {
        return especialidadDerivada;
    }

    public void setEspecialidadDerivada(String especialidadDerivada) {
        this.especialidadDerivada = especialidadDerivada;
    }

    public String getPacienteNombre() {
        return pacienteNombre;
    }

    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = pacienteNombre;
    }

    public String getPacienteDni() {
        return pacienteDni;
    }

    public void setPacienteDni(String pacienteDni) {
        this.pacienteDni = pacienteDni;
    }

    public String getAntecedentesBase() {
        return antecedentesBase;
    }

    public void setAntecedentesBase(String antecedentesBase) {
        this.antecedentesBase = antecedentesBase;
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

    @Override
    public String toString() {
        return "HistorialMedico{" +
                "id=" + id +
                ", pacienteId=" + pacienteId +
                ", paciente='" + pacienteNombre + '\'' +
                ", dni='" + pacienteDni + '\'' +
                ", medico='" + medicoNombre + '\'' +
                ", fechaAtencion=" + fechaAtencion +
                ", diagnostico='" + diagnostico + '\'' +
                ", requiereDerivacion=" + requiereDerivacion +
                ", especialidadDerivada='" + especialidadDerivada + '\'' +
                '}';
    }
}
