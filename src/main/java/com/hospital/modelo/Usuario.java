package com.hospital.modelo;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Representa una cuenta de usuario en el sistema.
 */
public class Usuario {
    private UUID id;
    private int idRol;
    private String nombreCompleto;
    private String correo;
    private String passwordHash;
    private String telefono;
    private boolean activo;
    private LocalDateTime fechaRegistro;
    
    // Control de seguridad y mitigación de fuerza bruta
    private int intentosFallidos;
    private LocalDateTime bloqueadoHasta;
    
    // Campo auxiliar para vistas y consultas unificadas
    private String rolNombre;

    public Usuario() {
        this.activo = true;
    }

    public Usuario(int idRol, String nombreCompleto, String correo, String passwordHash, String telefono) {
        this.idRol = idRol;
        this.nombreCompleto = nombreCompleto;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.telefono = telefono;
        this.activo = true;
    }

    public Usuario(UUID id, int idRol, String nombreCompleto, String correo, String passwordHash, String telefono, boolean activo, LocalDateTime fechaRegistro) {
        this.id = id;
        this.idRol = idRol;
        this.nombreCompleto = nombreCompleto;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.telefono = telefono;
        this.activo = activo;
        this.fechaRegistro = fechaRegistro;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getIdUsuario() {
        return id;
    }

    public void setIdUsuario(UUID id) {
        this.id = id;
    }

    public int getIdRol() {
        return idRol;
    }

    public void setIdRol(int idRol) {
        this.idRol = idRol;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaRegistro;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaRegistro = fechaCreacion;
    }

    public String getRolNombre() {
        return rolNombre;
    }

    public void setRolNombre(String rolNombre) {
        this.rolNombre = rolNombre;
    }

    public int getIntentosFallidos() {
        return intentosFallidos;
    }

    public void setIntentosFallidos(int intentosFallidos) {
        this.intentosFallidos = intentosFallidos;
    }

    public LocalDateTime getBloqueadoHasta() {
        return bloqueadoHasta;
    }

    public void setBloqueadoHasta(LocalDateTime bloqueadoHasta) {
        this.bloqueadoHasta = bloqueadoHasta;
    }

    public boolean isBloqueado() {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(LocalDateTime.now());
    }

    @Override
    public String toString() {
        return "Usuario{" +
                "id=" + id +
                ", nombreCompleto='" + nombreCompleto + '\'' +
                ", correo='" + correo + '\'' +
                ", rolNombre='" + rolNombre + '\'' +
                ", activo=" + activo +
                '}';
    }
}
