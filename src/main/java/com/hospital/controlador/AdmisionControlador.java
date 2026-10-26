package com.hospital.controlador;

import com.google.common.base.Preconditions;
import com.hospital.dao.PacienteDAO;
import com.hospital.modelo.Paciente;
import com.hospital.util.Conexion;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * Controlador para la gestión y orquestación del módulo de Admisión de Pacientes.
 * <p>
 * Responsabilidades (SRP):
 * <ul>
 *   <li>Validación defensiva de reglas de negocio para admisión hospitalaria.</li>
 *   <li>Control de transacciones JDBC (commit / rollback) para asegurar atomicidad.</li>
 *   <li>Auditoría y registro de eventos del sistema mediante SLF4J y Logback.</li>
 * </ul>
 *
 * @author Sistema de Admisión Hospitalaria - UTP
 * @version 3.0
 */
public class AdmisionControlador {

    private static final Logger log = LoggerFactory.getLogger(AdmisionControlador.class);

    private final PacienteDAO pacienteDAO;

    /**
     * Constructor estándar con inyección de dependencias interna por defecto.
     */
    public AdmisionControlador() {
        this.pacienteDAO = new PacienteDAO();
    }

    /**
     * Constructor para inyección de dependencias (útil para testing o mockeo).
     *
     * @param pacienteDAO DAO de pacientes.
     */
    public AdmisionControlador(PacienteDAO pacienteDAO) {
        this.pacienteDAO = Preconditions.checkNotNull(pacienteDAO, "El DAO de paciente no puede ser nulo.");
    }

    /**
     * Registra un nuevo paciente en el sistema validando sus campos obligatorios,
     * unicidad de DNI e integridad en una única transacción atómica.
     *
     * @param paciente Objeto paciente con datos a persistir.
     * @return Paciente registrado con su identificador UUID generado.
     * @throws Exception Si no cumple validaciones de negocio o falla la persistencia.
     */
    public Paciente registrarPaciente(Paciente paciente) throws Exception {
        log.info("Iniciando solicitud de registro de paciente...");
        Preconditions.checkNotNull(paciente, "Los datos del paciente no pueden ser nulos.");

        // Validaciones defensivas de negocio
        Preconditions.checkArgument(StringUtils.isNotBlank(paciente.getDni()), "El DNI es obligatorio.");
        Preconditions.checkArgument(paciente.getDni().trim().matches("\\d{8}"),
                "El DNI debe contener exactamente 8 dígitos numéricos.");

        Preconditions.checkArgument(StringUtils.isNotBlank(paciente.getNombres()),
                "El nombre del paciente es obligatorio.");
        Preconditions.checkArgument(StringUtils.isNotBlank(paciente.getApellidos()),
                "Los apellidos del paciente son obligatorios.");
        Preconditions.checkNotNull(paciente.getFechaNacimiento(),
                "La fecha de nacimiento del paciente es obligatoria.");

        if (StringUtils.isNotBlank(paciente.getTelefono())) {
            String telLimpio = paciente.getTelefono().replaceAll("[^0-9]", "");
            Preconditions.checkArgument(telLimpio.length() == 9,
                    "El número de teléfono/celular debe contener 9 dígitos.");
        }

        if (StringUtils.isNotBlank(paciente.getCorreo())) {
            Preconditions.checkArgument(paciente.getCorreo().contains("@"),
                    "El formato del correo electrónico institucional o personal es inválido.");
        }

        try (Connection conn = Conexion.obtener()) {
            conn.setAutoCommit(false);
            try {
                // Validación de no duplicidad de DNI
                if (pacienteDAO.existeDni(conn, paciente.getDni())) {
                    log.warn("Rechazo de registro: Ya existe un paciente con el DNI {}", paciente.getDni());
                    throw new IllegalStateException("Ya existe un paciente registrado con el DNI: " + paciente.getDni());
                }

                UUID idGenerado = pacienteDAO.insertar(conn, paciente);
                conn.commit();
                paciente.setId(idGenerado);
                log.info("Paciente registrado exitosamente. ID: {}, DNI: {}, Nombre: {}",
                        idGenerado, paciente.getDni(), paciente.getNombreCompleto());
                return paciente;
            } catch (Exception e) {
                conn.rollback();
                log.error("Error en transacción al registrar paciente con DNI {}: {}", paciente.getDni(), e.getMessage());
                throw e;
            }
        }
    }

    /**
     * Busca un paciente por su DNI.
     *
     * @param dni Documento Nacional de Identidad.
     * @return Paciente encontrado o null si no existe.
     * @throws SQLException Si ocurre un error de acceso a la base de datos.
     */
    public Paciente buscarPorDni(String dni) throws SQLException {
        if (StringUtils.isBlank(dni)) {
            log.debug("Búsqueda de paciente omitida por DNI nulo o vacío.");
            return null;
        }
        log.debug("Consultando paciente por DNI: {}", dni);
        try (Connection conn = Conexion.obtener()) {
            Paciente p = pacienteDAO.buscarPorDni(conn, dni.trim());
            if (p != null) {
                log.info("Paciente localizado: {} (DNI: {})", p.getNombreCompleto(), p.getDni());
            } else {
                log.info("No se encontró paciente con DNI: {}", dni);
            }
            return p;
        }
    }

    /**
     * Busca un paciente por su clave primaria UUID.
     *
     * @param id Clave primaria UUID.
     * @return Paciente encontrado o null.
     * @throws SQLException Si ocurre un error de base de datos.
     */
    public Paciente buscarPorId(UUID id) throws SQLException {
        if (id == null) {
            return null;
        }
        log.debug("Buscando paciente por UUID: {}", id);
        try (Connection conn = Conexion.obtener()) {
            return pacienteDAO.buscarPorId(conn, id);
        }
    }

    /**
     * Lista todos los pacientes registrados en orden cronológico inverso.
     *
     * @return Lista de pacientes registrados.
     * @throws SQLException Si ocurre un error de acceso a datos.
     */
    public List<Paciente> listarPacientes() throws SQLException {
        log.debug("Solicitando listado global de pacientes registrados.");
        try (Connection conn = Conexion.obtener()) {
            List<Paciente> lista = pacienteDAO.listar(conn);
            log.info("Se recuperaron {} registros de pacientes.", lista.size());
            return lista;
        }
    }
}
