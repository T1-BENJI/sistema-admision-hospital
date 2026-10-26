package com.hospital.modelo;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Representa un médico colegiado asignado a una especialidad.
 * Mapea a la tabla 'medicos' y a 'usuarios' en Supabase.
 */
public class Medico {
    private UUID usuarioId;
    private int idEspecialidad;
    private String cmp; // numero_colegiatura
    private String consultorio;
    private LocalDateTime fechaRegistro;

    // Campos enriquecidos para consultas y listados
    private String nombreCompleto;
    private String especialidadNombre;
    private String correo;
    private String telefono;

    public Medico() {}

    public Medico(UUID usuarioId, int idEspecialidad, String cmp, String consultorio) {
        this.usuarioId = usuarioId;
        this.idEspecialidad = idEspecialidad;
        this.cmp = cmp;
        this.consultorio = consultorio;
    }

    public UUID getId() {
        return usuarioId;
    }

    public void setId(UUID id) {
        this.usuarioId = id;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(UUID usuarioId) {
        this.usuarioId = usuarioId;
    }

    public UUID getMedicoId() {
        return usuarioId;
    }

    public void setMedicoId(UUID medicoId) {
        this.usuarioId = medicoId;
    }

    public UUID getIdMedico() {
        return usuarioId;
    }

    public void setIdMedico(UUID idMedico) {
        this.usuarioId = idMedico;
    }

    public int getIdEspecialidad() {
        return idEspecialidad;
    }

    public void setIdEspecialidad(int idEspecialidad) {
        this.idEspecialidad = idEspecialidad;
    }

    public String getCmp() {
        return cmp;
    }

    public void setCmp(String cmp) {
        this.cmp = cmp;
    }

    public String getNumeroColegiatura() {
        return cmp;
    }

    public void setNumeroColegiatura(String numeroColegiatura) {
        this.cmp = numeroColegiatura;
    }

    public String getConsultorio() {
        return consultorio;
    }

    public void setConsultorio(String consultorio) {
        this.consultorio = consultorio;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getEspecialidadNombre() {
        return especialidadNombre;
    }

    public void setEspecialidadNombre(String especialidadNombre) {
        this.especialidadNombre = especialidadNombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    @Override
    public String toString() {
        return "Medico{" +
                "usuarioId=" + usuarioId +
                ", nombreCompleto='" + nombreCompleto + '\'' +
                ", especialidadNombre='" + especialidadNombre + '\'' +
                ", cmp='" + cmp + '\'' +
                ", consultorio='" + consultorio + '\'' +
                '}';
    }
}
