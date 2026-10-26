package com.hospital.modelo;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad POJO que representa la Cabecera de la Historia Clínica institucional.
 * Mapea a la tabla 'historias_clinicas' en Supabase.
 */
public class HistoriaClinica {

    private int id;
    private UUID pacienteId;
    private String numeroHistoria;
    private String grupoSanguineo;
    private String alergias;
    private String enfermedadesCronicas;
    private LocalDateTime fechaApertura;

    // Campos enriquecidos para vista y consultas de admisión
    private String pacienteNombre;
    private String pacienteDni;
    private String pacienteTelefono;
    private String pacienteCorreo;
    private String direccion;
    private String tipoSeguro;
    private String centroAdscripcion;

    public HistoriaClinica() {
        this.fechaApertura = LocalDateTime.now();
        this.grupoSanguineo = "O+";
        this.alergias = "Ninguna conocida";
        this.enfermedadesCronicas = "Sin patologías crónicas registradas";
    }

    public HistoriaClinica(UUID pacienteId, String numeroHistoria, String grupoSanguineo,
                           String alergias, String enfermedadesCronicas) {
        this.pacienteId = pacienteId;
        this.numeroHistoria = numeroHistoria;
        this.grupoSanguineo = grupoSanguineo != null ? grupoSanguineo : "O+";
        this.alergias = alergias != null ? alergias : "Ninguna conocida";
        this.enfermedadesCronicas = enfermedadesCronicas != null ? enfermedadesCronicas : "Sin patologías crónicas";
        this.fechaApertura = LocalDateTime.now();
    }

    public HistoriaClinica(int id, UUID pacienteId, String numeroHistoria, String grupoSanguineo,
                           String alergias, String enfermedadesCronicas, LocalDateTime fechaApertura) {
        this.id = id;
        this.pacienteId = pacienteId;
        this.numeroHistoria = numeroHistoria;
        this.grupoSanguineo = grupoSanguineo;
        this.alergias = alergias;
        this.enfermedadesCronicas = enfermedadesCronicas;
        this.fechaApertura = fechaApertura;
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

    public String getNumeroHistoria() {
        return numeroHistoria;
    }

    public void setNumeroHistoria(String numeroHistoria) {
        this.numeroHistoria = numeroHistoria;
    }

    public String getGrupoSanguineo() {
        return grupoSanguineo;
    }

    public void setGrupoSanguineo(String grupoSanguineo) {
        this.grupoSanguineo = grupoSanguineo;
    }

    public String getAlergias() {
        return alergias;
    }

    public void setAlergias(String alergias) {
        this.alergias = alergias;
    }

    public String getEnfermedadesCronicas() {
        return enfermedadesCronicas;
    }

    public void setEnfermedadesCronicas(String enfermedadesCronicas) {
        this.enfermedadesCronicas = enfermedadesCronicas;
    }

    public LocalDateTime getFechaApertura() {
        return fechaApertura;
    }

    public void setFechaApertura(LocalDateTime fechaApertura) {
        this.fechaApertura = fechaApertura;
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

    public String getPacienteTelefono() {
        return pacienteTelefono;
    }

    public void setPacienteTelefono(String pacienteTelefono) {
        this.pacienteTelefono = pacienteTelefono;
    }

    public String getPacienteCorreo() {
        return pacienteCorreo;
    }

    public void setPacienteCorreo(String pacienteCorreo) {
        this.pacienteCorreo = pacienteCorreo;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTipoSeguro() {
        return tipoSeguro;
    }

    public void setTipoSeguro(String tipoSeguro) {
        this.tipoSeguro = tipoSeguro;
    }

    public String getCentroAdscripcion() {
        return centroAdscripcion;
    }

    public void setCentroAdscripcion(String centroAdscripcion) {
        this.centroAdscripcion = centroAdscripcion;
    }

    @Override
    public String toString() {
        return "HistoriaClinica{" +
                "id=" + id +
                ", pacienteId=" + pacienteId +
                ", numeroHistoria='" + numeroHistoria + '\'' +
                ", grupoSanguineo='" + grupoSanguineo + '\'' +
                ", alergias='" + alergias + '\'' +
                ", enfermedadesCronicas='" + enfermedadesCronicas + '\'' +
                ", fechaApertura=" + fechaApertura +
                '}';
    }
}
