package com.hospital.modelo;

import com.google.common.base.Preconditions;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad de dominio que representa a un Paciente en el sistema hospitalario.
 * Mapea a las tablas 'pacientes' y 'usuarios' en la base de datos PostgreSQL/Supabase.
 * <p>
 * Aplica principios de programación defensiva y consideraciones de seguridad:
 * <ul>
 *   <li>Validación estricta de invariantes de negocio mediante Google Guava ({@link Preconditions}).</li>
 *   <li>Sanitización de entradas contra inyecciones y XSS mediante Apache Commons ({@link StringUtils}, {@link StringEscapeUtils}).</li>
 *   <li>Cumplimiento del Principio de Responsabilidad Única (SRP).</li>
 * </ul>
 *
 * @author Sistema de Admisión Hospitalaria - UTP
 * @version 3.0
 */
public class Paciente {

    private UUID id;
    private String dni;
    private String nombres;
    private String apellidos;
    private LocalDate fechaNacimiento;
    private String genero;
    private String telefono;
    private String correo;
    private String direccion;
    private String historialMedicoBase;
    private LocalDateTime fechaRegistro;

    private Usuario usuario;

    /**
     * Constructor por defecto para frameworks y mapeo DAO.
     */
    public Paciente() {}

    /**
     * Constructor para registro inicial con validación y sanitización defensiva.
     *
     * @param dni DNI peruano de exactamente 8 dígitos numéricos.
     * @param nombres Nombres del paciente.
     * @param apellidos Apellidos del paciente.
     * @param fechaNacimiento Fecha de nacimiento válida.
     * @param genero Género (MASCULINO, FEMENINO, OTRO).
     * @param telefono Teléfono de contacto de 9 dígitos.
     * @param correo Correo electrónico del paciente.
     * @param direccion Dirección domiciliaria.
     */
    public Paciente(String dni, String nombres, String apellidos, LocalDate fechaNacimiento,
                    String genero, String telefono, String correo, String direccion) {
        setDni(dni);
        setNombres(nombres);
        setApellidos(apellidos);
        setFechaNacimiento(fechaNacimiento);
        setGenero(genero);
        setTelefono(telefono);
        setCorreo(correo);
        setDireccion(direccion);
    }

    /**
     * Constructor completo con identificadores persistidos y auditoría.
     */
    public Paciente(UUID id, String dni, String nombres, String apellidos, LocalDate fechaNacimiento,
                    String genero, String telefono, String correo, String direccion, LocalDateTime fechaRegistro) {
        this(dni, nombres, apellidos, fechaNacimiento, genero, telefono, correo, direccion);
        this.id = id;
        this.fechaRegistro = fechaRegistro;
    }

    public UUID getId() {
        return id != null ? id : (usuario != null ? usuario.getId() : null);
    }

    public void setId(UUID id) {
        this.id = id;
        if (this.usuario != null) {
            this.usuario.setId(id);
        }
    }

    public UUID getUsuarioId() {
        return getId();
    }

    public void setUsuarioId(UUID usuarioId) {
        setId(usuarioId);
    }

    public UUID getIdPaciente() {
        return getId();
    }

    public void setIdPaciente(UUID idPaciente) {
        setId(idPaciente);
    }

    public Usuario getUsuario() {
        if (usuario == null && (id != null || nombres != null || correo != null)) {
            usuario = new Usuario();
            usuario.setId(id);
            usuario.setNombreCompleto(getNombreCompleto());
            usuario.setCorreo(correo);
            usuario.setTelefono(telefono);
        }
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
        if (usuario != null && usuario.getId() != null) {
            this.id = usuario.getId();
        }
    }

    public String getDni() {
        return dni;
    }

    /**
     * Establece y valida el Documento Nacional de Identidad (DNI).
     * Aplica precondiciones defensivas con Google Guava y saneamiento de cadenas.
     *
     * @param dni Cadena con el DNI a validar.
     * @throws IllegalArgumentException si el DNI es nulo, vacío, no tiene 8 caracteres o contiene caracteres no numéricos.
     */
    public void setDni(String dni) {
        Preconditions.checkArgument(StringUtils.isNotBlank(dni), "El DNI no puede ser nulo ni estar vacío.");
        String dniLimpio = StringUtils.strip(dni);
        Preconditions.checkArgument(dniLimpio.matches("\\d{8}"),
                "El DNI debe contener exactamente 8 dígitos numéricos (se recibieron '%s', longitud: %s).",
                dniLimpio, dniLimpio.length());
        this.dni = dniLimpio;
    }

    public String getNombres() {
        return nombres;
    }

    /**
     * Establece y sanea los nombres del paciente contra amenazas de Cross-Site Scripting (XSS).
     *
     * @param nombres Nombres de pila del paciente.
     * @throws IllegalArgumentException si los nombres son nulos o están en blanco.
     */
    public void setNombres(String nombres) {
        Preconditions.checkArgument(StringUtils.isNotBlank(nombres), "Los nombres del paciente son obligatorios y no pueden estar vacíos.");
        this.nombres = StringEscapeUtils.escapeHtml4(StringUtils.strip(nombres));
    }

    public String getApellidos() {
        return apellidos;
    }

    /**
     * Establece y sanea los apellidos del paciente contra amenazas de Cross-Site Scripting (XSS).
     *
     * @param apellidos Apellidos del paciente.
     * @throws IllegalArgumentException si los apellidos son nulos o están en blanco.
     */
    public void setApellidos(String apellidos) {
        Preconditions.checkArgument(StringUtils.isNotBlank(apellidos), "Los apellidos del paciente son obligatorios y no pueden estar vacíos.");
        this.apellidos = StringEscapeUtils.escapeHtml4(StringUtils.strip(apellidos));
    }

    public String getNombreCompleto() {
        return ((nombres != null ? nombres : "") + " " + (apellidos != null ? apellidos : "")).trim();
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero != null ? StringUtils.strip(genero).toUpperCase() : null;
    }

    public String getTelefono() {
        return telefono;
    }

    /**
     * Establece y sanea el número telefónico reteniendo únicamente caracteres numéricos.
     */
    public void setTelefono(String telefono) {
        if (StringUtils.isNotBlank(telefono)) {
            this.telefono = telefono.replaceAll("[^0-9]", "");
        } else {
            this.telefono = null;
        }
    }

    public String getCorreo() {
        return correo;
    }

    /**
     * Establece y sanea la dirección de correo electrónico institucional o personal.
     */
    public void setCorreo(String correo) {
        if (StringUtils.isNotBlank(correo)) {
            this.correo = StringEscapeUtils.escapeHtml4(StringUtils.strip(correo).toLowerCase());
        } else {
            this.correo = null;
        }
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = StringUtils.isNotBlank(direccion)
                ? StringEscapeUtils.escapeHtml4(StringUtils.strip(direccion))
                : null;
    }

    public String getHistorialMedicoBase() {
        return historialMedicoBase;
    }

    public void setHistorialMedicoBase(String historialMedicoBase) {
        this.historialMedicoBase = StringUtils.isNotBlank(historialMedicoBase)
                ? StringEscapeUtils.escapeHtml4(StringUtils.strip(historialMedicoBase))
                : null;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    @Override
    public String toString() {
        return "Paciente{" +
                "id=" + getId() +
                ", dni='" + dni + '\'' +
                ", nombreCompleto='" + getNombreCompleto() + '\'' +
                ", telefono='" + telefono + '\'' +
                ", correo='" + correo + '\'' +
                '}';
    }
}
