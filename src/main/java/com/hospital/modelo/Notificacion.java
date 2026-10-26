package com.hospital.modelo;

import java.time.LocalDateTime;

/**
 * Representa un mensaje o notificación en cola generado para el paciente.
 * Mapea a la tabla 'notificaciones' en Supabase.
 */
public class Notificacion {
    private int id;
    private int citaId;
    private String tipoCanal; // Correo, SMS
    private String mensaje;
    private String estadoEnvio; // Pendiente, Enviado, Fallido
    private LocalDateTime fechaCreacion;

    // Campos enriquecidos para consultas y visualización
    private String pacienteNombre;
    private String destinatarioContacto;
    private String codigoCita;

    public Notificacion() {
        this.tipoCanal = "Correo";
        this.estadoEnvio = "Pendiente";
    }

    public Notificacion(int citaId, String tipoCanal, String mensaje) {
        this.citaId = citaId;
        this.tipoCanal = tipoCanal != null ? tipoCanal : "Correo";
        this.mensaje = mensaje;
        this.estadoEnvio = "Pendiente";
        this.fechaCreacion = LocalDateTime.now();
    }

    public Notificacion(int id, int citaId, String tipoCanal, String mensaje, String estadoEnvio, LocalDateTime fechaCreacion) {
        this.id = id;
        this.citaId = citaId;
        this.tipoCanal = tipoCanal;
        this.mensaje = mensaje;
        this.estadoEnvio = estadoEnvio;
        this.fechaCreacion = fechaCreacion;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getIdNotificacion() {
        return id;
    }

    public void setIdNotificacion(int idNotificacion) {
        this.id = idNotificacion;
    }

    public int getCitaId() {
        return citaId;
    }

    public void setCitaId(int citaId) {
        this.citaId = citaId;
    }

    public Integer getIdCita() {
        return citaId;
    }

    public void setIdCita(Integer idCita) {
        this.citaId = idCita != null ? idCita : 0;
    }

    public String getTipoCanal() {
        return tipoCanal;
    }

    public void setTipoCanal(String tipoCanal) {
        this.tipoCanal = tipoCanal;
    }

    public String getTipo() {
        return tipoCanal;
    }

    public void setTipo(String tipo) {
        this.tipoCanal = tipo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getEstadoEnvio() {
        return estadoEnvio;
    }

    public void setEstadoEnvio(String estadoEnvio) {
        this.estadoEnvio = estadoEnvio;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getPacienteNombre() {
        return pacienteNombre;
    }

    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = pacienteNombre;
    }

    public String getDestinatarioContacto() {
        return destinatarioContacto;
    }

    public void setDestinatarioContacto(String destinatarioContacto) {
        this.destinatarioContacto = destinatarioContacto;
    }

    public String getCodigoCita() {
        return codigoCita;
    }

    public void setCodigoCita(String codigoCita) {
        this.codigoCita = codigoCita;
    }

    @Override
    public String toString() {
        return "Notificacion{" +
                "id=" + id +
                ", citaId=" + citaId +
                ", tipoCanal='" + tipoCanal + '\'' +
                ", destinatario='" + destinatarioContacto + '\'' +
                ", estadoEnvio='" + estadoEnvio + '\'' +
                ", mensaje='" + mensaje + '\'' +
                '}';
    }
}
