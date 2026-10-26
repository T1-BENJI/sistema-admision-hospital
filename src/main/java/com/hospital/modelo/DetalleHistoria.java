package com.hospital.modelo;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad POJO que representa el Detalle de Atención Médica en la Historia Clínica.
 * Mapea a la tabla 'detalle_historial_clinico' en Supabase.
 */
public class DetalleHistoria {

    private int id;
    private int historiaId;
    private Integer citaId;
    private UUID medicoId;
    private LocalDateTime fechaAtencion;
    private String motivoConsulta;
    private String sintomas;
    private String diagnostico;
    private String tratamiento;
    private String recetaIndicaciones;
    private boolean requiereDerivacion;
    private String especialidadDerivada;
    private String estadoAtencion; // 'En atención', 'Finalizada', 'Atendida'

    // Campos enriquecidos para reportes y visualización clínica
    private String medicoNombre;
    private String especialidadNombre;
    private String cmp;
    private String consultorio;
    private String numeroHistoria;
    private String pacienteNombre;
    private String pacienteDni;

    public DetalleHistoria() {
        this.fechaAtencion = LocalDateTime.now();
        this.requiereDerivacion = false;
        this.estadoAtencion = "Finalizada";
    }

    public DetalleHistoria(int historiaId, Integer citaId, UUID medicoId, String motivoConsulta,
                           String sintomas, String diagnostico, String tratamiento,
                           String recetaIndicaciones, boolean requiereDerivacion,
                           String especialidadDerivada, String estadoAtencion) {
        this.historiaId = historiaId;
        this.citaId = citaId;
        this.medicoId = medicoId;
        this.fechaAtencion = LocalDateTime.now();
        this.motivoConsulta = motivoConsulta;
        this.sintomas = sintomas;
        this.diagnostico = diagnostico;
        this.tratamiento = tratamiento;
        this.recetaIndicaciones = recetaIndicaciones;
        this.requiereDerivacion = requiereDerivacion;
        this.especialidadDerivada = especialidadDerivada;
        this.estadoAtencion = estadoAtencion != null ? estadoAtencion : "Finalizada";
    }

    public DetalleHistoria(int id, int historiaId, Integer citaId, UUID medicoId,
                           LocalDateTime fechaAtencion, String motivoConsulta, String sintomas,
                           String diagnostico, String tratamiento, String recetaIndicaciones,
                           boolean requiereDerivacion, String especialidadDerivada,
                           String estadoAtencion) {
        this.id = id;
        this.historiaId = historiaId;
        this.citaId = citaId;
        this.medicoId = medicoId;
        this.fechaAtencion = fechaAtencion;
        this.motivoConsulta = motivoConsulta;
        this.sintomas = sintomas;
        this.diagnostico = diagnostico;
        this.tratamiento = tratamiento;
        this.recetaIndicaciones = recetaIndicaciones;
        this.requiereDerivacion = requiereDerivacion;
        this.especialidadDerivada = especialidadDerivada;
        this.estadoAtencion = estadoAtencion;
    }

    // Getters y Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getHistoriaId() {
        return historiaId;
    }

    public void setHistoriaId(int historiaId) {
        this.historiaId = historiaId;
    }

    public Integer getCitaId() {
        return citaId;
    }

    public void setCitaId(Integer citaId) {
        this.citaId = citaId;
    }

    public UUID getMedicoId() {
        return medicoId;
    }

    public void setMedicoId(UUID medicoId) {
        this.medicoId = medicoId;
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

    public String getSintomas() {
        return sintomas;
    }

    public void setSintomas(String sintomas) {
        this.sintomas = sintomas;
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

    public String getEstadoAtencion() {
        return estadoAtencion;
    }

    public void setEstadoAtencion(String estadoAtencion) {
        this.estadoAtencion = estadoAtencion;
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

    public String getCmp() {
        return cmp;
    }

    public void setCmp(String cmp) {
        this.cmp = cmp;
    }

    public String getConsultorio() {
        return consultorio;
    }

    public void setConsultorio(String consultorio) {
        this.consultorio = consultorio;
    }

    public String getNumeroHistoria() {
        return numeroHistoria;
    }

    public void setNumeroHistoria(String numeroHistoria) {
        this.numeroHistoria = numeroHistoria;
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

    @Override
    public String toString() {
        return "DetalleHistoria{" +
                "id=" + id +
                ", historiaId=" + historiaId +
                ", citaId=" + citaId +
                ", medicoId=" + medicoId +
                ", fechaAtencion=" + fechaAtencion +
                ", diagnostico='" + diagnostico + '\'' +
                ", estadoAtencion='" + estadoAtencion + '\'' +
                ", requiereDerivacion=" + requiereDerivacion +
                '}';
    }
}
